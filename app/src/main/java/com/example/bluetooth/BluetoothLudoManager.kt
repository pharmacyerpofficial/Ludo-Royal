package com.example.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

enum class BluetoothRole {
  NONE,
  HOST,
  GUEST,
}

enum class BluetoothLinkStatus {
  IDLE,
  HOSTING,
  CONNECTING,
  CONNECTED,
  IN_MATCH,
  ERROR,
}

data class DiscoveredBluetoothDevice(
  val name: String,
  val address: String,
  val isPaired: Boolean,
  val isGameHost: Boolean = false,
  val deviceCategory: String = "Phone",
)

data class ConnectedGuestPeer(
  val peerId: String,
  val address: String,
  val playerName: String,
  val avatarId: Int,
  val assignedColor: PlayerColor,
  val tokenStyle: String = "token_classic",
)

data class BluetoothUiState(
  val hasHardware: Boolean = false,
  val hasPermissions: Boolean = false,
  val isAdapterEnabled: Boolean = false,
  val role: BluetoothRole = BluetoothRole.NONE,
  val linkStatus: BluetoothLinkStatus = BluetoothLinkStatus.IDLE,
  val isScanning: Boolean = false,
  val localAdapterName: String = "This Device",
  val pairedDevices: List<DiscoveredBluetoothDevice> = emptyList(),
  val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList(),
  val connectedGuests: List<ConnectedGuestPeer> = emptyList(),
  val remoteLobby: BluetoothMessage.LobbyUpdate? = null,
  val isClockSynced: Boolean = false,
  val syncRttMs: Long? = null,
  val statusText: String = "Host a room or join a nearby player over Bluetooth",
  val errorMessage: String? = null,
)

data class IncomingBluetoothEvent(
  val peerId: String,
  val message: BluetoothMessage,
)

class BluetoothLudoManager(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val bluetoothManager: BluetoothManager? =
    appContext.getSystemService(BluetoothManager::class.java)
  private val adapter: BluetoothAdapter?
    get() = bluetoothManager?.adapter

  private val _uiState = MutableStateFlow(BluetoothUiState())
  val uiState: StateFlow<BluetoothUiState> = _uiState.asStateFlow()

  private val _incomingMessages = MutableSharedFlow<IncomingBluetoothEvent>(extraBufferCapacity = 128)
  val incomingMessages: SharedFlow<IncomingBluetoothEvent> = _incomingMessages.asSharedFlow()

  private val _peerDisconnected = MutableSharedFlow<String>(extraBufferCapacity = 16)
  val peerDisconnected: SharedFlow<String> = _peerDisconnected.asSharedFlow()

  private val _clockSyncedEvent = MutableSharedFlow<Long>(extraBufferCapacity = 16)
  val clockSyncedEvent: SharedFlow<Long> = _clockSyncedEvent.asSharedFlow()

  private var serverSocket: BluetoothServerSocket? = null
  private var acceptJob: Job? = null
  private var connectJob: Job? = null
  private var clockSyncJob: Job? = null
  private var reconnectJob: Job? = null
  private val sockets = ConcurrentHashMap<String, PeerSocket>()
  private var receiverRegistered = false
  @Volatile
  private var manualDisconnectRequested = false
  @Volatile
  private var roomClosedByHost = false
  @Volatile
  private var lastHostDevice: DiscoveredBluetoothDevice? = null
  @Volatile
  private var lastHelloPayload: BluetoothMessage.Hello? = null
  private val lastPongElapsedMs = AtomicLong(0L)
  private val reconnectAttempts = AtomicInteger(0)

  private val pingSeq = AtomicInteger(0)
  private val bestRttMs = AtomicLong(Long.MAX_VALUE)
  @Volatile
  var clockOffsetMs: Long = 0L
    private set

  private class PeerSocket(
    val peerId: String,
    val socket: BluetoothSocket,
    val writer: BufferedWriter,
    val outboundQueue: Channel<String>,
    val writeJob: Job,
    val readJob: Job,
  )

  private val discoveryReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
      when (intent.action) {
        BluetoothDevice.ACTION_FOUND,
        BluetoothDevice.ACTION_NAME_CHANGED,
        -> {
          if (!hasPermissions(appContext)) return
          val device = getDeviceExtra(intent) ?: return
          val candidate = toFilteredGameDevice(device, extraUuids = null) ?: return
          upsertDiscoveredDevice(candidate)
        }

        BluetoothDevice.ACTION_UUID -> {
          if (!hasPermissions(appContext)) return
          val device = getDeviceExtra(intent) ?: return
          val parcelUuids = getUuidArrayExtra(intent)
          val candidate = toFilteredGameDevice(device, extraUuids = parcelUuids) ?: return
          upsertDiscoveredDevice(candidate)
        }

        BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
          _uiState.update { state ->
            state.copy(
              isScanning = false,
              statusText = if (state.linkStatus == BluetoothLinkStatus.IDLE) {
                if (state.discoveredDevices.isEmpty()) {
                  "Scan finished — tap a paired phone or Scan again"
                } else {
                  "Scan complete — tap a phone to connect"
                }
              } else state.statusText,
            )
          }
          probeSdpForDiscoveredDevices()
        }

        BluetoothAdapter.ACTION_STATE_CHANGED -> {
          refreshEnvironment()
        }
      }
    }
  }

  init {
    registerReceiverIfNeeded()
    refreshEnvironment()
  }

  fun refreshEnvironment() {
    val hw = hasHardware(appContext)
    val perms = hasPermissions(appContext)
    val btAdapter = adapter
    val enabled = hw && btAdapter?.isEnabled == true
    val localName = if (perms && enabled) safeAdapterName(btAdapter) else "This Device"
    val paired = if (perms && enabled) loadPairedDevices(btAdapter) else emptyList()

    _uiState.update { state ->
      state.copy(
        hasHardware = hw,
        hasPermissions = perms,
        isAdapterEnabled = enabled,
        localAdapterName = localName,
        pairedDevices = paired,
      )
    }
  }

  @SuppressLint("MissingPermission")
  fun startScan() {
    refreshEnvironment()
    val btAdapter = adapter ?: return
    if (!hasPermissions(appContext) || !btAdapter.isEnabled) return

    _uiState.update {
      it.copy(
        discoveredDevices = emptyList(),
        isScanning = true,
        errorMessage = null,
        statusText = "Scanning nearby Bluetooth devices…",
      )
    }

    try {
      if (btAdapter.isDiscovering) {
        btAdapter.cancelDiscovery()
      }
      val started = btAdapter.startDiscovery()
      if (!started) {
        _uiState.update {
          it.copy(
            isScanning = false,
            errorMessage = "Could not start Bluetooth scan. Make sure Bluetooth is turned on.",
          )
        }
      }
    } catch (e: SecurityException) {
      Log.w(TAG, "Bluetooth scan permission missing", e)
      _uiState.update { it.copy(isScanning = false, errorMessage = "Bluetooth permission required to scan.") }
    }
  }

  @SuppressLint("MissingPermission")
  fun stopScan() {
    val btAdapter = adapter ?: return
    if (!hasPermissions(appContext)) return
    try {
      if (btAdapter.isDiscovering) {
        btAdapter.cancelDiscovery()
      }
    } catch (_: SecurityException) {
      // Ignore permission race on teardown
    }
    _uiState.update { it.copy(isScanning = false) }
  }

  @SuppressLint("MissingPermission")
  fun startHosting(hostName: String, hostAvatarId: Int, currentConfig: MatchConfig) {
    refreshEnvironment()
    val btAdapter = adapter
    if (btAdapter == null || !hasHardware(appContext)) {
      _uiState.update { it.copy(errorMessage = "Bluetooth hardware is unavailable on this device.") }
      return
    }
    if (!hasPermissions(appContext)) {
      _uiState.update { it.copy(errorMessage = "Grant Bluetooth permissions to host a room.") }
      return
    }
    if (!btAdapter.isEnabled) {
      _uiState.update { it.copy(errorMessage = "Turn on Bluetooth before hosting a room.") }
      return
    }

    disconnectAll(keepError = false)
    stopScan()

    _uiState.update {
      it.copy(
        role = BluetoothRole.HOST,
        linkStatus = BluetoothLinkStatus.HOSTING,
        connectedGuests = emptyList(),
        remoteLobby = null,
        errorMessage = null,
        statusText = "Room open! Waiting for nearby players to join…",
      )
    }

    acceptJob = scope.launch {
      try {
        val srv = btAdapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
        serverSocket = srv

        while (true) {
          val clientSocket = try {
            srv.accept()
          } catch (_: IOException) {
            break
          } ?: break

          if (sockets.size >= MAX_REMOTE_GUESTS) {
            runCatching { clientSocket.close() }
            continue
          }

          val peerId = "peer_${System.currentTimeMillis()}_${sockets.size}"
          val address = clientSocket.remoteDevice?.address ?: peerId
          val fallbackName = safeDeviceName(clientSocket.remoteDevice) ?: "Player ${sockets.size + 2}"
          attachConnectedSocket(
            peerId = peerId,
            socket = clientSocket,
            initialPeerName = fallbackName,
            initialAddress = address,
            isHostSide = true,
            hostName = hostName,
            currentConfig = currentConfig,
          )
        }
      } catch (e: SecurityException) {
        _uiState.update {
          it.copy(
            linkStatus = BluetoothLinkStatus.ERROR,
            errorMessage = "Bluetooth permission denied while hosting.",
          )
        }
      } catch (e: IOException) {
        if (_uiState.value.role == BluetoothRole.HOST) {
          _uiState.update {
            it.copy(
              linkStatus = BluetoothLinkStatus.ERROR,
              errorMessage = "Could not open Bluetooth room: ${e.localizedMessage ?: "I/O error"}",
            )
          }
        }
      }
    }
  }

  @SuppressLint("MissingPermission")
  fun connectToHost(
    device: DiscoveredBluetoothDevice,
    localPlayerName: String,
    localAvatarId: Int,
    localTokenStyle: String = "token_classic",
  ) {
    refreshEnvironment()
    val btAdapter = adapter
    if (btAdapter == null || !hasPermissions(appContext) || !btAdapter.isEnabled) {
      _uiState.update { it.copy(errorMessage = "Turn on Bluetooth and grant access first.") }
      return
    }

    disconnectAll(keepError = false)
    stopScan()
    manualDisconnectRequested = false
    roomClosedByHost = false
    reconnectAttempts.set(0)
    lastHostDevice = device
    lastHelloPayload = BluetoothMessage.Hello(
      playerName = localPlayerName.trim().ifBlank { "Guest" }.take(16),
      avatarId = localAvatarId.coerceIn(0, com.example.data.LudoStats.MAX_AVATAR_ID),
      tokenStyle = localTokenStyle.trim().ifBlank { "token_classic" }.take(48),
    )

    _uiState.update {
      it.copy(
        role = BluetoothRole.GUEST,
        linkStatus = BluetoothLinkStatus.CONNECTING,
        errorMessage = null,
        statusText = "Connecting to ${device.name}…",
      )
    }

    connectJob = scope.launch {
      try {
        val wasDiscovering = runCatching { btAdapter.isDiscovering }.getOrDefault(false)
        try {
          btAdapter.cancelDiscovery()
        } catch (_: SecurityException) {
          // Ignore
        }
        if (wasDiscovering) {
          delay(180)
        }
        val remote = btAdapter.getRemoteDevice(device.address)
        val socket = remote.createRfcommSocketToServiceRecord(SERVICE_UUID)
        socket.connect()

        attachConnectedSocket(
          peerId = HOST_PEER_ID,
          socket = socket,
          initialPeerName = device.name,
          initialAddress = device.address,
          isHostSide = false,
          hostName = device.name,
          currentConfig = null,
        )

        sendToPeer(
          HOST_PEER_ID,
          BluetoothMessage.Hello(
            playerName = localPlayerName.trim().ifBlank { "Guest" }.take(16),
            avatarId = localAvatarId.coerceIn(0, com.example.data.LudoStats.MAX_AVATAR_ID),
            tokenStyle = localTokenStyle.trim().ifBlank { "token_classic" }.take(48),
          ),
        )
        startGuestClockSyncLoop()

        _uiState.update {
          it.copy(
            linkStatus = BluetoothLinkStatus.CONNECTED,
            statusText = "Connected to ${device.name}! Waiting for room info…",
          )
        }
      } catch (e: SecurityException) {
        _uiState.update {
          it.copy(
            role = BluetoothRole.NONE,
            linkStatus = BluetoothLinkStatus.ERROR,
            errorMessage = "Bluetooth permission missing while connecting.",
          )
        }
      } catch (e: IOException) {
        _uiState.update {
          it.copy(
            role = BluetoothRole.NONE,
            linkStatus = BluetoothLinkStatus.ERROR,
            errorMessage = "Connection to ${device.name} failed. Ensure Host opened the room.",
          )
        }
      }
    }
  }

  fun estimateHostElapsedMs(): Long = SystemClock.elapsedRealtime() + clockOffsetMs

  private fun startGuestClockSyncLoop() {
    clockSyncJob?.cancel()
    bestRttMs.set(Long.MAX_VALUE)
    clockOffsetMs = 0L
    lastPongElapsedMs.set(SystemClock.elapsedRealtime())
    synchronized(rttSamples) {
      rttSamples.clear()
    }
    clockSyncJob = scope.launch {
      // Fast 3-probe calibration burst immediately on connect
      repeat(3) { idx ->
        if (sockets[HOST_PEER_ID] == null) return@launch
        sendToPeer(
          HOST_PEER_ID,
          BluetoothMessage.ClockPing(
            pingId = pingSeq.incrementAndGet(),
            t1ClientMs = SystemClock.elapsedRealtime(),
          ),
        )
        delay(if (idx < 2) 160L else 4000L)
      }
      // Ongoing keepalive + stale half-open link watchdog
      while (sockets[HOST_PEER_ID] != null) {
        val lastPong = lastPongElapsedMs.get()
        if (lastPong > 0L && SystemClock.elapsedRealtime() - lastPong > PONG_TIMEOUT_MS) {
          Log.w(TAG, "Bluetooth host heartbeat timed out; triggering recovery")
          handlePeerClosed(HOST_PEER_ID)
          return@launch
        }
        sendToPeer(
          HOST_PEER_ID,
          BluetoothMessage.ClockPing(
            pingId = pingSeq.incrementAndGet(),
            t1ClientMs = SystemClock.elapsedRealtime(),
          ),
        )
        delay(4000L)
      }
    }
  }

  private fun handleClockPong(pong: BluetoothMessage.ClockPong) {
    val t4 = SystemClock.elapsedRealtime()
    lastPongElapsedMs.set(t4)
    val rtt = ((t4 - pong.t1ClientMs) - (pong.t3HostTxMs - pong.t2HostRxMs)).coerceAtLeast(1L)
    val offset = ((pong.t2HostRxMs - pong.t1ClientMs) + (pong.t3HostTxMs - t4)) / 2L
    val bestSample = synchronized(rttSamples) {
      rttSamples.addLast(rtt to offset)
      while (rttSamples.size > 6) {
        rttSamples.removeFirst()
      }
      rttSamples.minByOrNull { it.first }
    }
    if (bestSample != null) {
      bestRttMs.set(bestSample.first)
      clockOffsetMs = bestSample.second
      _uiState.update {
        it.copy(
          isClockSynced = true,
          syncRttMs = bestSample.first,
        )
      }
      _clockSyncedEvent.tryEmit(bestSample.second)
    }
  }

  private fun attachConnectedSocket(
    peerId: String,
    socket: BluetoothSocket,
    initialPeerName: String,
    initialAddress: String,
    isHostSide: Boolean,
    hostName: String,
    currentConfig: MatchConfig?,
  ) {
    val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
    val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
    val outboundQueue = Channel<String>(
      capacity = OUTBOUND_QUEUE_CAPACITY,
      onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    if (isHostSide) {
      val usedColors = _uiState.value.connectedGuests.map { it.assignedColor }.toSet()
      val hostColor = currentConfig?.seats?.firstOrNull()?.color ?: PlayerColor.RED
      val nextColor = currentConfig?.seats
        ?.drop(1)
        ?.map { it.color }
        ?.firstOrNull { it != hostColor && it !in usedColors }
        ?: PlayerColor.ALL_COLORS.first { it != hostColor && it !in usedColors }

      val guest = ConnectedGuestPeer(
        peerId = peerId,
        address = initialAddress,
        playerName = initialPeerName.take(16),
        avatarId = 1,
        assignedColor = nextColor,
      )
      _uiState.update { state ->
        val updated = state.connectedGuests.filterNot { it.peerId == peerId } + guest
        state.copy(
          linkStatus = BluetoothLinkStatus.CONNECTED,
          connectedGuests = updated,
          statusText = "${updated.size} nearby player${if (updated.size == 1) "" else "s"} connected",
        )
      }
    }

    val writeJob = scope.launch {
      try {
        for (encodedLine in outboundQueue) {
          writer.write(encodedLine)
          writer.newLine()
          writer.flush()
        }
      } catch (e: IOException) {
        Log.w(TAG, "Failed writing to peer $peerId: ${e.message}")
        handlePeerClosed(peerId)
      }
    }

    val readJob = scope.launch {
      try {
        while (true) {
          val line = readLineBounded(reader, BluetoothProtocol.MAX_PAYLOAD_LENGTH) ?: break
          val msg = BluetoothProtocol.decode(line) ?: continue
          if (isHostSide && msg is BluetoothMessage.ClockPing) {
            val t2 = SystemClock.elapsedRealtime()
            val pong = BluetoothMessage.ClockPong(
              pingId = msg.pingId,
              t1ClientMs = msg.t1ClientMs,
              t2HostRxMs = t2,
              t3HostTxMs = SystemClock.elapsedRealtime(),
            )
            outboundQueue.trySend(BluetoothProtocol.encode(pong))
            continue
          }
          if (!isHostSide && msg is BluetoothMessage.ClockPong) {
            handleClockPong(msg)
            continue
          }
          if (isHostSide && msg is BluetoothMessage.Hello) {
            _uiState.update { state ->
              val updated = state.connectedGuests.map { peer ->
                if (peer.peerId == peerId) {
                  peer.copy(
                    playerName = msg.playerName,
                    avatarId = msg.avatarId,
                    tokenStyle = msg.tokenStyle.ifBlank { "token_classic" },
                  )
                } else {
                  peer
                }
              }
              state.copy(connectedGuests = updated)
            }
          } else if (!isHostSide && msg is BluetoothMessage.LobbyUpdate) {
            _uiState.update { state ->
              state.copy(
                remoteLobby = msg,
                linkStatus = BluetoothLinkStatus.CONNECTED,
                statusText = "Joined ${msg.hostName}'s room as ${msg.assignedColor.displayName}",
              )
            }
          } else if (!isHostSide && msg is BluetoothMessage.RoomClosed) {
            roomClosedByHost = true
            _uiState.update { state ->
              state.copy(
                errorMessage = msg.reason,
                statusText = msg.reason,
              )
            }
          }
          _incomingMessages.emit(IncomingBluetoothEvent(peerId = peerId, message = msg))
        }
      } catch (_: IOException) {
        // Peer disconnected
      } finally {
        handlePeerClosed(peerId)
      }
    }

    sockets[peerId] = PeerSocket(
      peerId = peerId,
      socket = socket,
      writer = writer,
      outboundQueue = outboundQueue,
      writeJob = writeJob,
      readJob = readJob,
    )
  }

  private fun handlePeerClosed(peerId: String) {
    val removed = sockets.remove(peerId) ?: return
    removed.outboundQueue.close()
    removed.writeJob.cancel()
    runCatching { removed.socket.close() }

    val wasInMatch = _uiState.value.linkStatus == BluetoothLinkStatus.IN_MATCH
    val canAttemptReconnect =
      peerId == HOST_PEER_ID &&
        !manualDisconnectRequested &&
        !roomClosedByHost &&
        wasInMatch &&
        lastHostDevice != null &&
        lastHelloPayload != null &&
        reconnectAttempts.get() < MAX_RECONNECT_ATTEMPTS

    if (canAttemptReconnect) {
      clockSyncJob?.cancel()
      clockSyncJob = null
      scheduleGuestReconnect()
      return
    }

    _uiState.update { state ->
      when (state.role) {
        BluetoothRole.HOST -> {
          val remaining = state.connectedGuests.filterNot { it.peerId == peerId }
          val nextStatus = if (state.linkStatus == BluetoothLinkStatus.IN_MATCH) {
            state.linkStatus
          } else if (remaining.isEmpty()) {
            BluetoothLinkStatus.HOSTING
          } else {
            BluetoothLinkStatus.CONNECTED
          }
          state.copy(
            connectedGuests = remaining,
            linkStatus = nextStatus,
            isClockSynced = remaining.isNotEmpty() && state.isClockSynced,
            statusText = if (remaining.isEmpty() && nextStatus == BluetoothLinkStatus.HOSTING) {
              "Player disconnected — Waiting for players…"
            } else {
              "${remaining.size} nearby player${if (remaining.size == 1) "" else "s"} connected"
            },
          )
        }
        BluetoothRole.GUEST -> {
          clockSyncJob?.cancel()
          clockSyncJob = null
          state.copy(
            role = BluetoothRole.NONE,
            linkStatus = BluetoothLinkStatus.ERROR,
            remoteLobby = null,
            isClockSynced = false,
            syncRttMs = null,
            errorMessage = state.errorMessage ?: "Disconnected from Bluetooth host.",
            statusText = "Disconnected from host",
          )
        }
        BluetoothRole.NONE -> state
      }
    }
    _peerDisconnected.tryEmit(peerId)
  }

  @SuppressLint("MissingPermission")
  private fun scheduleGuestReconnect() {
    val host = lastHostDevice ?: return
    val hello = lastHelloPayload ?: return
    val btAdapter = adapter ?: return
    val attempt = reconnectAttempts.incrementAndGet()
    if (attempt > MAX_RECONNECT_ATTEMPTS) return

    _uiState.update {
      it.copy(
        linkStatus = BluetoothLinkStatus.CONNECTING,
        isClockSynced = false,
        statusText = "Connection lost — reconnecting ($attempt/$MAX_RECONNECT_ATTEMPTS)…",
      )
    }

    reconnectJob?.cancel()
    reconnectJob = scope.launch {
      delay(RECONNECT_BASE_DELAY_MS * attempt)
      if (manualDisconnectRequested || roomClosedByHost || !hasPermissions(appContext) || !btAdapter.isEnabled) {
        return@launch
      }
      try {
        val remote = btAdapter.getRemoteDevice(host.address)
        val socket = remote.createRfcommSocketToServiceRecord(SERVICE_UUID)
        socket.connect()
        reconnectAttempts.set(0)
        attachConnectedSocket(
          peerId = HOST_PEER_ID,
          socket = socket,
          initialPeerName = host.name,
          initialAddress = host.address,
          isHostSide = false,
          hostName = host.name,
          currentConfig = null,
        )
        sendToPeer(HOST_PEER_ID, hello)
        sendToPeer(HOST_PEER_ID, BluetoothMessage.ActionRequestSync)
        startGuestClockSyncLoop()
        _uiState.update {
          it.copy(
            linkStatus = BluetoothLinkStatus.IN_MATCH,
            errorMessage = null,
            statusText = "Reconnected to ${host.name}! Syncing board…",
          )
        }
      } catch (_: Exception) {
        if (attempt < MAX_RECONNECT_ATTEMPTS && !manualDisconnectRequested && !roomClosedByHost) {
          scheduleGuestReconnect()
        } else {
          _uiState.update {
            it.copy(
              role = BluetoothRole.NONE,
              linkStatus = BluetoothLinkStatus.ERROR,
              remoteLobby = null,
              isClockSynced = false,
              errorMessage = "Lost Bluetooth connection to ${host.name}.",
              statusText = "Disconnected from host",
            )
          }
          _peerDisconnected.tryEmit(HOST_PEER_ID)
        }
      }
    }
  }

  fun updateGuestAssignedColor(peerId: String, newColor: PlayerColor) {
    _uiState.update { state ->
      val updated = state.connectedGuests.map { peer ->
        if (peer.peerId == peerId) peer.copy(assignedColor = newColor) else peer
      }
      state.copy(connectedGuests = updated)
    }
  }

  fun markInMatch(inMatch: Boolean) {
    _uiState.update { state ->
      val next = if (inMatch) {
        BluetoothLinkStatus.IN_MATCH
      } else if (state.connectedGuests.isNotEmpty() || state.remoteLobby != null) {
        BluetoothLinkStatus.CONNECTED
      } else if (state.role == BluetoothRole.HOST) {
        BluetoothLinkStatus.HOSTING
      } else {
        BluetoothLinkStatus.IDLE
      }
      state.copy(linkStatus = next)
    }
  }

  fun sendToPeer(peerId: String, message: BluetoothMessage) {
    val peer = sockets[peerId] ?: return
    val encoded = BluetoothProtocol.encode(message)
    peer.outboundQueue.trySend(encoded)
  }

  fun broadcast(message: BluetoothMessage) {
    val encoded = BluetoothProtocol.encode(message)
    val targets = sockets.values.toList()
    if (targets.isEmpty()) return
    targets.forEach { peer ->
      peer.outboundQueue.trySend(encoded)
    }
  }

  fun sendToHost(message: BluetoothMessage) {
    sendToPeer(HOST_PEER_ID, message)
  }

  fun disconnectAll(keepError: Boolean = false) {
    manualDisconnectRequested = true
    stopScan()
    reconnectJob?.cancel()
    reconnectJob = null
    clockSyncJob?.cancel()
    clockSyncJob = null
    acceptJob?.cancel()
    acceptJob = null
    connectJob?.cancel()
    connectJob = null
    reconnectAttempts.set(0)
    lastHostDevice = null
    lastHelloPayload = null
    runCatching { serverSocket?.close() }
    serverSocket = null

    val currentPeers = sockets.values.toList()
    sockets.clear()
    currentPeers.forEach { peer ->
      peer.outboundQueue.close()
      peer.writeJob.cancel()
      peer.readJob.cancel()
      runCatching { peer.socket.close() }
    }

    bestRttMs.set(Long.MAX_VALUE)
    clockOffsetMs = 0L

    _uiState.update { state ->
      state.copy(
        role = BluetoothRole.NONE,
        linkStatus = BluetoothLinkStatus.IDLE,
        isScanning = false,
        connectedGuests = emptyList(),
        remoteLobby = null,
        isClockSynced = false,
        syncRttMs = null,
        errorMessage = if (keepError) state.errorMessage else null,
        statusText = "Host a room or join a nearby player over Bluetooth",
      )
    }
  }

  fun release() {
    disconnectAll()
    if (receiverRegistered) {
      runCatching { appContext.unregisterReceiver(discoveryReceiver) }
      receiverRegistered = false
    }
    scope.cancel()
  }

  private fun registerReceiverIfNeeded() {
    if (receiverRegistered) return
    val filter = IntentFilter().apply {
      addAction(BluetoothDevice.ACTION_FOUND)
      addAction(BluetoothDevice.ACTION_NAME_CHANGED)
      addAction(BluetoothDevice.ACTION_UUID)
      addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
      addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      appContext.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
      @Suppress("UnspecifiedRegisterReceiverFlag")
      appContext.registerReceiver(discoveryReceiver, filter)
    }
    receiverRegistered = true
  }

  @SuppressLint("MissingPermission")
  private fun loadPairedDevices(btAdapter: BluetoothAdapter?): List<DiscoveredBluetoothDevice> {
    if (btAdapter == null || !hasPermissions(appContext)) return emptyList()
    return try {
      btAdapter.bondedDevices.orEmpty().mapNotNull { dev ->
        toFilteredGameDevice(dev, extraUuids = null)
      }.sortedWith(
        compareByDescending<DiscoveredBluetoothDevice> { it.isGameHost }
          .thenBy { it.name.lowercase() },
      )
    } catch (_: SecurityException) {
      emptyList()
    }
  }

  private fun upsertDiscoveredDevice(candidate: DiscoveredBluetoothDevice) {
    _uiState.update { state ->
      val existingIdx = state.discoveredDevices.indexOfFirst { it.address == candidate.address }
      val nextList = if (existingIdx >= 0) {
        val prev = state.discoveredDevices[existingIdx]
        val merged = prev.copy(
          name = if (candidate.name.isNotBlank()) candidate.name else prev.name,
          isPaired = candidate.isPaired || prev.isPaired,
          isGameHost = candidate.isGameHost || prev.isGameHost,
          deviceCategory = if (candidate.isGameHost || prev.isGameHost) "Ludo Host" else candidate.deviceCategory,
        )
        state.discoveredDevices.toMutableList().apply { set(existingIdx, merged) }
      } else {
        state.discoveredDevices + candidate
      }.sortedWith(
        compareByDescending<DiscoveredBluetoothDevice> { it.isGameHost }
          .thenByDescending { it.isPaired }
          .thenBy { it.name.lowercase() },
      )
      val nextPaired = state.pairedDevices.map { paired ->
        if (paired.address == candidate.address && candidate.isGameHost) {
          paired.copy(isGameHost = true, deviceCategory = "Ludo Host")
        } else {
          paired
        }
      }.sortedWith(
        compareByDescending<DiscoveredBluetoothDevice> { it.isGameHost }
          .thenBy { it.name.lowercase() },
      )
      state.copy(discoveredDevices = nextList, pairedDevices = nextPaired)
    }
  }

  @SuppressLint("MissingPermission")
  private fun probeSdpForDiscoveredDevices() {
    val btAdapter = adapter ?: return
    if (!hasPermissions(appContext) || !btAdapter.isEnabled) return
    val current = _uiState.value
    if (current.linkStatus == BluetoothLinkStatus.CONNECTING ||
      current.linkStatus == BluetoothLinkStatus.CONNECTED ||
      current.linkStatus == BluetoothLinkStatus.IN_MATCH
    ) {
      return
    }
    val candidates = (current.discoveredDevices + current.pairedDevices)
      .distinctBy { it.address }
      .filter { !it.isGameHost }
      .take(6)
    candidates.forEach { dev ->
      runCatching {
        btAdapter.getRemoteDevice(dev.address).fetchUuidsWithSdp()
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun toFilteredGameDevice(
    device: BluetoothDevice,
    extraUuids: Array<ParcelUuid>?,
  ): DiscoveredBluetoothDevice? {
    val address = device.address ?: return null
    val name = safeDeviceName(device)
    val btClass = safeBluetoothClass(device)
    val majorClass = btClass?.majorDeviceClass
    val devType = safeDeviceType(device)
    val cachedUuids = safeDeviceUuids(device)
    val hasLudoUuid = (cachedUuids.orEmpty().toList() + extraUuids.orEmpty().toList())
      .any { it.uuid == SERVICE_UUID }

    if (!isGameCompatibleDevice(name, majorClass, devType, hasLudoUuid)) {
      return null
    }

    val category = when {
      hasLudoUuid -> "Ludo Host"
      majorClass == BluetoothClass.Device.Major.PHONE -> "Phone"
      majorClass == BluetoothClass.Device.Major.COMPUTER -> "Tablet / PC"
      else -> "Android Device"
    }

    return DiscoveredBluetoothDevice(
      name = name?.takeIf { it.isNotBlank() } ?: "Phone ($address)",
      address = address,
      isPaired = safeIsBonded(device),
      isGameHost = hasLudoUuid,
      deviceCategory = category,
    )
  }

  @SuppressLint("MissingPermission")
  private fun safeBluetoothClass(device: BluetoothDevice?): BluetoothClass? {
    return try {
      device?.bluetoothClass
    } catch (_: SecurityException) {
      null
    }
  }

  @SuppressLint("MissingPermission")
  private fun safeDeviceType(device: BluetoothDevice?): Int {
    return try {
      device?.type ?: BluetoothDevice.DEVICE_TYPE_UNKNOWN
    } catch (_: SecurityException) {
      BluetoothDevice.DEVICE_TYPE_UNKNOWN
    }
  }

  @SuppressLint("MissingPermission")
  private fun safeDeviceUuids(device: BluetoothDevice?): Array<ParcelUuid>? {
    return try {
      device?.uuids
    } catch (_: SecurityException) {
      null
    }
  }

  @Suppress("DEPRECATION")
  private fun getUuidArrayExtra(intent: Intent): Array<ParcelUuid>? {
    val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID, ParcelUuid::class.java)
    } else {
      @Suppress("UNCHECKED_CAST")
      intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID)
    } ?: return null
    return raw.mapNotNull { it as? ParcelUuid }.toTypedArray()
  }

  private val rttSamples = ArrayDeque<Pair<Long, Long>>()

  @SuppressLint("MissingPermission")
  private fun safeAdapterName(btAdapter: BluetoothAdapter?): String {
    return try {
      btAdapter?.name?.takeIf { it.isNotBlank() } ?: "This Device"
    } catch (_: SecurityException) {
      "This Device"
    }
  }

  @SuppressLint("MissingPermission")
  private fun safeDeviceName(device: BluetoothDevice?): String? {
    return try {
      device?.name?.takeIf { it.isNotBlank() }
    } catch (_: SecurityException) {
      null
    }
  }

  @SuppressLint("MissingPermission")
  private fun safeIsBonded(device: BluetoothDevice?): Boolean {
    return try {
      device?.bondState == BluetoothDevice.BOND_BONDED
    } catch (_: SecurityException) {
      false
    }
  }

  @Suppress("DEPRECATION")
  private fun getDeviceExtra(intent: Intent): BluetoothDevice? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
    } else {
      intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
    }
  }

  companion object {
    private const val TAG = "BluetoothLudo"
    private const val SERVICE_NAME = "LudoRoyale"
    val SERVICE_UUID: UUID = UUID.fromString("8e29b6c0-4a1f-4d9d-9e3c-6d2f8a1b5c01")
    const val HOST_PEER_ID = "host"
    private const val MAX_REMOTE_GUESTS = 3
    private const val OUTBOUND_QUEUE_CAPACITY = 128
    private const val PONG_TIMEOUT_MS = 18_000L
    private const val MAX_RECONNECT_ATTEMPTS = 2
    private const val RECONNECT_BASE_DELAY_MS = 1_500L

    internal fun readLineBounded(reader: BufferedReader, maxChars: Int): String? {
      val sb = StringBuilder(256)
      var oversized = false
      while (true) {
        val ch = reader.read()
        if (ch == -1) {
          if (sb.isEmpty() && !oversized) return null
          return if (oversized) "" else sb.toString()
        }
        if (ch == '\n'.code) {
          return if (oversized) "" else sb.toString()
        }
        if (ch == '\r'.code) continue
        if (!oversized) {
          if (sb.length >= maxChars) {
            oversized = true
            sb.setLength(0)
          } else {
            sb.append(ch.toChar())
          }
        }
      }
    }

    private val NON_GAME_NAME_TOKENS = listOf(
      "keyboard", "kbd", "keychron", "mx keys", "magic keyboard",
      "mouse", "mx master", "mx anywhere", "magic mouse", "trackpad", "touchpad",
      "stylus", "pencil", "airpods", "earbuds", "earphone", "headset", "headphone",
      "speaker", "soundbar", "boombox", "smartwatch", "watch", "mi band", "fitbit",
      "printer", "scanner", "beacon", "tile", "airtag", "obd",
    )

    fun isGameCompatibleDevice(
      name: String?,
      majorDeviceClass: Int?,
      deviceType: Int,
      hasGameServiceUuid: Boolean,
    ): Boolean {
      // Any device explicitly advertising the Ludo Royale RFCOMM service UUID is always eligible
      if (hasGameServiceUuid) return true

      // Pure BLE peripherals/beacons/mice/keyboards cannot host or connect to Classic RFCOMM sockets
      if (deviceType == BluetoothDevice.DEVICE_TYPE_LE) return false

      // Explicitly block HID keyboards, mice, controllers, audio, wearables, printers, health, toys, networking
      when (majorDeviceClass) {
        BluetoothClass.Device.Major.PERIPHERAL,
        BluetoothClass.Device.Major.AUDIO_VIDEO,
        BluetoothClass.Device.Major.WEARABLE,
        BluetoothClass.Device.Major.IMAGING,
        BluetoothClass.Device.Major.HEALTH,
        BluetoothClass.Device.Major.TOY,
        BluetoothClass.Device.Major.NETWORKING,
        -> return false
      }

      val normalized = name?.trim().orEmpty().lowercase()
      if (normalized.isNotEmpty() && NON_GAME_NAME_TOKENS.any { token -> normalized.contains(token) }) {
        return false
      }

      if (majorDeviceClass == BluetoothClass.Device.Major.PHONE ||
        majorDeviceClass == BluetoothClass.Device.Major.COMPUTER
      ) {
        return true
      }

      // For UNCATEGORIZED/MISC/null classes before SDP completes, require an actual device name
      // (drops anonymous MAC-only accessories/trackers)
      return normalized.isNotEmpty()
    }

    fun hasHardware(context: Context): Boolean {
      return context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) &&
        context.getSystemService(BluetoothManager::class.java)?.adapter != null
    }

    fun requiredPermissions(): Array<String> {
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
          Manifest.permission.BLUETOOTH_CONNECT,
          Manifest.permission.BLUETOOTH_SCAN,
          Manifest.permission.BLUETOOTH_ADVERTISE,
        )
      } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
      }
    }

    fun hasPermissions(context: Context): Boolean {
      return requiredPermissions().all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
      }
    }
  }
}
