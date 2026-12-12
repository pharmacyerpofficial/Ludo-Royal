package com.example.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.bluetooth.BluetoothLinkStatus
import com.example.bluetooth.BluetoothLudoManager
import com.example.bluetooth.BluetoothRole
import com.example.bluetooth.BluetoothUiState
import com.example.bluetooth.DiscoveredBluetoothDevice
import com.example.data.LudoStats
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GreenPalette
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette

private enum class LobbyModeTab {
  HOST,
  JOIN,
}

@Composable
fun BluetoothLobbyScreen(
  btState: BluetoothUiState,
  setupConfig: MatchConfig,
  stats: LudoStats,
  onBack: () -> Unit,
  onRefreshBluetooth: () -> Unit,
  onStartHosting: () -> Unit,
  onStopHosting: () -> Unit,
  onStartScan: () -> Unit,
  onStopScan: () -> Unit,
  onConnectToDevice: (DiscoveredBluetoothDevice) -> Unit,
  onPlayerCountChange: (Int) -> Unit,
  onTokensPerPlayerChange: (Int) -> Unit,
  onHostColorSelected: (PlayerColor) -> Unit,
  onStartMatch: () -> Unit,
  onOpenProfileCustomization: () -> Unit = {},
) {
  BackHandler {
    onStopScan()
    onBack()
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        onRefreshBluetooth()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    onRefreshBluetooth()
  }

  val systemActionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) {
    onRefreshBluetooth()
  }

  var activeMode by remember(btState.role) {
    mutableStateOf(
      when (btState.role) {
        BluetoothRole.GUEST -> LobbyModeTab.JOIN
        BluetoothRole.HOST -> LobbyModeTab.HOST
        BluetoothRole.NONE -> LobbyModeTab.HOST
      },
    )
  }

  LudoColorfulBackground(
    boardThemeId = stats.equippedBoardTheme,
    contentModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 580.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Top Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            IconButton(
              onClick = {
                onStopScan()
                onBack()
              },
              modifier = Modifier
                .size(48.dp)
                .testTag("bt_back_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = ArenaTextPrimary,
              ),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Play Hub",
              )
            }
            Column {
              Text(
                text = stringResource(R.string.bluetooth_lobby_title),
                style = MaterialTheme.typography.headlineSmall,
                color = ArenaTextPrimary,
              )
              Text(
                text = if (btState.hasPermissions && btState.isAdapterEnabled) {
                  "Device: ${btState.localAdapterName}"
                } else {
                  "Nearby wireless Ludo"
                },
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          IconButton(
            onClick = onRefreshBluetooth,
            modifier = Modifier
              .size(48.dp)
              .testTag("bt_refresh_button"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = GoldAccent,
            ),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh Bluetooth state",
            )
          }
        }

        if (btState.role == BluetoothRole.NONE) {
          PlayerLoadoutBannerCard(
            stats = stats,
            onClick = onOpenProfileCustomization,
            modifier = Modifier.testTag("bt_customize_profile_button"),
          )
        }

        // Status / Error Banner
        BluetoothStatusCard(btState = btState)

        when {
          !btState.hasHardware -> {
            RequirementGateCard(
              icon = Icons.Rounded.BluetoothDisabled,
              title = "Bluetooth Hardware Unavailable",
              description = "This device or emulator does not have a Bluetooth radio. Use a physical Android device with Bluetooth to host or join wireless matches, or play Pass & Play in Offline mode.",
              buttonText = "Back to Modes",
              buttonTestTag = "bt_no_hardware_back_button",
              accentColor = RedPalette.primary,
              onAction = onBack,
            )
          }

          !btState.hasPermissions -> {
            RequirementGateCard(
              icon = Icons.Rounded.Security,
              title = "Bluetooth Access Needed",
              description = "Grant nearby device access so Ludo Royale can discover phones nearby, open a wireless room, and exchange dice turns.",
              buttonText = stringResource(R.string.bluetooth_grant_permissions),
              buttonTestTag = "bt_grant_permissions_button",
              accentColor = GoldAccent,
              onAction = {
                permissionLauncher.launch(BluetoothLudoManager.requiredPermissions())
              },
            )
          }

          !btState.isAdapterEnabled -> {
            RequirementGateCard(
              icon = Icons.Rounded.BluetoothDisabled,
              title = "Bluetooth is Turned Off",
              description = "Enable Bluetooth on this device to host a Ludo room or connect to another player's device.",
              buttonText = stringResource(R.string.bluetooth_turn_on),
              buttonTestTag = "bt_enable_adapter_button",
              accentColor = GreenPalette.primary,
              onAction = {
                systemActionLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
              },
            )
          }

          else -> {
            // Host / Join Segmented Selector
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ArenaSurface)
                .border(1.dp, ArenaOutline, RoundedCornerShape(16.dp))
                .padding(5.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val canSwitchTabs = btState.linkStatus != BluetoothLinkStatus.CONNECTING &&
                btState.role != BluetoothRole.HOST &&
                btState.role != BluetoothRole.GUEST

              LobbyTabChip(
                label = stringResource(R.string.bluetooth_host_tab),
                icon = Icons.Rounded.Sensors,
                selected = activeMode == LobbyModeTab.HOST,
                enabled = canSwitchTabs || activeMode == LobbyModeTab.HOST,
                onClick = { activeMode = LobbyModeTab.HOST },
                modifier = Modifier
                  .weight(1f)
                  .testTag("bt_mode_host"),
              )
              LobbyTabChip(
                label = stringResource(R.string.bluetooth_join_tab),
                icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                selected = activeMode == LobbyModeTab.JOIN,
                enabled = canSwitchTabs || activeMode == LobbyModeTab.JOIN,
                onClick = { activeMode = LobbyModeTab.JOIN },
                modifier = Modifier
                  .weight(1f)
                  .testTag("bt_mode_join"),
              )
            }

            if (activeMode == LobbyModeTab.HOST) {
              HostRoomContent(
                btState = btState,
                setupConfig = setupConfig,
                hostProfileName = stats.profileName,
                onStartHosting = onStartHosting,
                onStopHosting = onStopHosting,
                onRequestDiscoverable = {
                  val discoverIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                    putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                  }
                  systemActionLauncher.launch(discoverIntent)
                },
                onPlayerCountChange = onPlayerCountChange,
                onTokensPerPlayerChange = onTokensPerPlayerChange,
                onHostColorSelected = onHostColorSelected,
                onStartMatch = onStartMatch,
              )
            } else {
              JoinRoomContent(
                btState = btState,
                onStartScan = onStartScan,
                onStopScan = onStopScan,
                onConnectToDevice = onConnectToDevice,
                onLeaveRoom = onStopHosting,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BluetoothStatusCard(btState: BluetoothUiState) {
  val isError = btState.errorMessage != null
  val isConnected = btState.linkStatus == BluetoothLinkStatus.CONNECTED ||
    (btState.role == BluetoothRole.HOST && btState.connectedGuests.isNotEmpty())
  val borderColor = when {
    isError -> RedPalette.primary
    isConnected -> MintSuccess
    btState.linkStatus == BluetoothLinkStatus.HOSTING -> GreenPalette.primary
    else -> ArenaOutline
  }
  val icon = when {
    isError -> Icons.Rounded.Close
    isConnected -> Icons.Rounded.BluetoothConnected
    btState.linkStatus == BluetoothLinkStatus.HOSTING -> Icons.Rounded.BluetoothAudio
    else -> Icons.Rounded.Bluetooth
  }
  val iconTint = when {
    isError -> RedPalette.highlight
    isConnected -> MintSuccess
    btState.linkStatus == BluetoothLinkStatus.HOSTING -> GreenPalette.highlight
    else -> GoldAccent
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = ArenaSurface,
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(iconTint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = btState.errorMessage ?: btState.statusText,
          style = MaterialTheme.typography.bodyMedium,
          color = if (isError) RedPalette.highlight else ArenaTextPrimary,
          fontWeight = FontWeight.Medium,
        )
        if (!isError && isConnected) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = MintSuccess,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (btState.role == BluetoothRole.GUEST && btState.syncRttMs != null) {
                "${stringResource(R.string.bluetooth_sync_active)} • ${btState.syncRttMs}ms"
              } else {
                stringResource(R.string.bluetooth_sync_active)
              },
              style = MaterialTheme.typography.labelSmall,
              color = MintSuccess,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RequirementGateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  description: String,
  buttonText: String,
  buttonTestTag: String,
  accentColor: Color,
  onAction: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.16f))
          .border(1.5.dp, accentColor.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(32.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = ArenaTextSecondary,
      )
      Button(
        onClick = onAction,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .testTag(buttonTestTag),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = accentColor,
          contentColor = if (accentColor == GoldAccent) Color(0xFF231900) else Color.White,
        ),
      ) {
        Text(
          text = buttonText,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun LobbyTabChip(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(enabled = enabled, onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) GoldAccent else Color.Transparent,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) Color(0xFF231900) else ArenaTextSecondary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Color(0xFF231900) else ArenaTextSecondary,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HostRoomContent(
  btState: BluetoothUiState,
  setupConfig: MatchConfig,
  hostProfileName: String,
  onStartHosting: () -> Unit,
  onStopHosting: () -> Unit,
  onRequestDiscoverable: () -> Unit,
  onPlayerCountChange: (Int) -> Unit,
  onTokensPerPlayerChange: (Int) -> Unit,
  onHostColorSelected: (PlayerColor) -> Unit,
  onStartMatch: () -> Unit,
) {
  val isHosting = btState.role == BluetoothRole.HOST
  val minPlayers = maxOf(2, 1 + btState.connectedGuests.size)
  val hostColor = setupConfig.seats.firstOrNull()?.color ?: PlayerColor.RED

  // Room Control Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Wireless Room",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Open your room so nearby friends can tap \"${btState.localAdapterName}\" on their Join tab.",
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextSecondary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { if (isHosting) onStopHosting() else onStartHosting() },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("bt_host_toggle_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isHosting) RedPalette.primary else GreenPalette.primary,
            contentColor = Color.White,
          ),
        ) {
          Icon(
            imageVector = if (isHosting) Icons.Rounded.Close else Icons.Rounded.Sensors,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(if (isHosting) R.string.bluetooth_stop_hosting else R.string.bluetooth_start_hosting),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        OutlinedButton(
          onClick = onRequestDiscoverable,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("bt_discoverable_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = GoldAccent,
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.Visibility,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.bluetooth_make_discoverable),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }

  // Host Match Config Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Match Setup",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )

      // Player count
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Players (empty seats become Bots)",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(2, 3, 4).forEach { count ->
            val selected = setupConfig.playerCount == count
            val allowed = count >= minPlayers
            Surface(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = allowed) { onPlayerCountChange(count) },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) GoldAccent else ArenaSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = if (selected) GoldAccent else ArenaOutline,
              ),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "${count}P",
                  style = MaterialTheme.typography.labelLarge,
                  color = when {
                    selected -> Color(0xFF231900)
                    !allowed -> ArenaTextSecondary.copy(alpha = 0.45f)
                    else -> ArenaTextPrimary
                  },
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // Tokens per player
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Tokens Per Player",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(1, 2, 3, 4).forEach { count ->
            val selected = setupConfig.rules.tokensPerPlayer == count
            Surface(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onTokensPerPlayerChange(count) },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) GoldAccent else ArenaSurfaceElevated,
              border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "$count",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // Host Color
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Your Color (${hostColor.displayName})",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PlayerColor.ALL_COLORS.forEach { color ->
            val pal = color.palette()
            val selected = color == hostColor
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(pal.primary)
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) GoldAccent else Color.White.copy(alpha = 0.35f),
                  shape = CircleShape,
                )
                .clickable { onHostColorSelected(color) },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "${color.displayName} selected",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  // Players in Room Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.GroupAdd,
            contentDescription = null,
            tint = GoldAccent,
          )
          Text(
            text = "Room Roster (${1 + btState.connectedGuests.size}/${setupConfig.playerCount})",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Host row
      LobbyRosterRow(
        name = "${hostProfileName.ifBlank { "Host" }} (You)",
        roleTag = "Host",
        color = hostColor,
        ready = true,
      )

      if (btState.connectedGuests.isEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.HourglassTop,
              contentDescription = null,
              tint = ArenaTextSecondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = if (isHosting) {
                "Waiting for at least 1 nearby player to join…"
              } else {
                "Tap \"Open Room\" above so friends can connect."
              },
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextSecondary,
            )
          }
        }
      } else {
        btState.connectedGuests.forEach { guest ->
          LobbyRosterRow(
            name = guest.playerName,
            roleTag = "Connected",
            color = guest.assignedColor,
            ready = true,
          )
        }
      }
    }
  }

  // Start Match CTA
  Button(
    onClick = onStartMatch,
    enabled = isHosting && btState.connectedGuests.isNotEmpty(),
    modifier = Modifier
      .fillMaxWidth()
      .height(56.dp)
      .testTag("bt_start_match_button"),
    shape = RoundedCornerShape(18.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = GoldAccent,
      contentColor = Color(0xFF231900),
      disabledContainerColor = ArenaSurfaceElevated,
      disabledContentColor = ArenaTextSecondary,
    ),
  ) {
    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = stringResource(R.string.bluetooth_start_match),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun JoinRoomContent(
  btState: BluetoothUiState,
  onStartScan: () -> Unit,
  onStopScan: () -> Unit,
  onConnectToDevice: (DiscoveredBluetoothDevice) -> Unit,
  onLeaveRoom: () -> Unit,
) {
  val isConnected = btState.role == BluetoothRole.GUEST && btState.linkStatus == BluetoothLinkStatus.CONNECTED
  val isConnecting = btState.role == BluetoothRole.GUEST && btState.linkStatus == BluetoothLinkStatus.CONNECTING
  var ludoHostsOnly by remember { mutableStateOf(false) }

  if (isConnected) {
    val lobby = btState.remoteLobby
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.5.dp, MintSuccess),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.BluetoothConnected,
            contentDescription = null,
            tint = MintSuccess,
          )
          Text(
            text = "Connected to ${lobby?.hostName ?: "Host"}",
            style = MaterialTheme.typography.titleLarge,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }

        if (lobby != null) {
          LobbyRosterRow(
            name = "Your Seat Color: ${lobby.assignedColor.displayName}",
            roleTag = "${lobby.config.playerCount}P • ${lobby.config.rules.tokensPerPlayer} Tokens",
            color = lobby.assignedColor,
            ready = true,
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MintSuccess.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = MintSuccess,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (btState.isClockSynced) {
                "Audio & Turn Clock Synced (${btState.syncRttMs ?: 0}ms ping)"
              } else {
                "Calibrating synchronized audio & turn clock…"
              },
              style = MaterialTheme.typography.labelMedium,
              color = MintSuccess,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Text(
          text = "Waiting for Host to press Start Bluetooth Match…",
          style = MaterialTheme.typography.bodyMedium,
          color = GoldAccent,
        )

        OutlinedButton(
          onClick = onLeaveRoom,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("bt_leave_room_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, RedPalette.primary.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RedPalette.primary.copy(alpha = 0.14f),
            contentColor = RedPalette.highlight,
          ),
        ) {
          Text(
            text = stringResource(R.string.bluetooth_leave_room),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
    return
  }

  Button(
    onClick = { if (btState.isScanning) onStopScan() else onStartScan() },
    enabled = !isConnecting,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 52.dp)
      .testTag("bt_scan_button"),
    shape = RoundedCornerShape(16.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = GoldAccent,
      contentColor = Color(0xFF231900),
    ),
  ) {
    if (btState.isScanning || isConnecting) {
      CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        strokeWidth = 2.dp,
        color = Color(0xFF231900),
      )
    } else {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
        contentDescription = null,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = when {
        isConnecting -> "Connecting…"
        btState.isScanning -> stringResource(R.string.bluetooth_scanning)
        else -> stringResource(R.string.bluetooth_scan_nearby)
      },
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = stringResource(R.string.bluetooth_game_filter_note),
      style = MaterialTheme.typography.labelSmall,
      color = ArenaTextSecondary,
      modifier = Modifier
        .weight(1f)
        .padding(end = 8.dp),
    )
    Surface(
      modifier = Modifier
        .heightIn(min = 40.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable { ludoHostsOnly = !ludoHostsOnly }
        .testTag("bt_hosts_only_filter"),
      shape = RoundedCornerShape(12.dp),
      color = if (ludoHostsOnly) MintSuccess.copy(alpha = 0.2f) else ArenaSurface,
      border = BorderStroke(1.dp, if (ludoHostsOnly) MintSuccess else ArenaOutline),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = if (ludoHostsOnly) MintSuccess else ArenaTextSecondary,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = stringResource(R.string.bluetooth_hosts_only_filter),
          style = MaterialTheme.typography.labelSmall,
          color = if (ludoHostsOnly) MintSuccess else ArenaTextSecondary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }

  val visibleDiscovered = remember(btState.discoveredDevices, ludoHostsOnly) {
    if (ludoHostsOnly) btState.discoveredDevices.filter { it.isGameHost } else btState.discoveredDevices
  }
  val visiblePaired = remember(btState.pairedDevices, ludoHostsOnly) {
    if (ludoHostsOnly) btState.pairedDevices.filter { it.isGameHost } else btState.pairedDevices
  }

  DeviceListCard(
    title = "Nearby Game Devices",
    devices = visibleDiscovered,
    emptyText = when {
      btState.isScanning -> "Scanning for nearby phones running Ludo Royale…"
      ludoHostsOnly && btState.discoveredDevices.isNotEmpty() ->
        "No active Ludo Host badge detected yet. Turn off \"Ludo Hosts Only\" or re-scan after Host opens room."
      else -> "Tap \"Scan Nearby Devices\" after the Host taps Open Room & Make Discoverable."
    },
    enabled = !isConnecting,
    onDeviceClick = onConnectToDevice,
  )

  DeviceListCard(
    title = "Paired Phones & Tablets",
    devices = visiblePaired,
    emptyText = if (ludoHostsOnly && btState.pairedDevices.isNotEmpty()) {
      "No paired device currently advertising an open Ludo room. Turn off \"Ludo Hosts Only\" to connect directly."
    } else {
      "No paired phones or tablets found. Keyboards, mice & audio gear are automatically hidden."
    },
    enabled = !isConnecting,
    onDeviceClick = onConnectToDevice,
  )
}

@Composable
private fun DeviceListCard(
  title: String,
  devices: List<DiscoveredBluetoothDevice>,
  emptyText: String,
  enabled: Boolean,
  onDeviceClick: (DiscoveredBluetoothDevice) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      if (devices.isEmpty()) {
        Text(
          text = emptyText,
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      } else {
        devices.forEach { device ->
          val highlightHost = device.isGameHost
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 56.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable(enabled = enabled) { onDeviceClick(device) }
              .testTag("bt_device_${device.address}"),
            shape = RoundedCornerShape(14.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(
              width = 1.dp,
              color = if (highlightHost) MintSuccess.copy(alpha = 0.75f) else ArenaOutline,
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = if (highlightHost) Icons.Rounded.Sensors else Icons.Rounded.Devices,
                  contentDescription = null,
                  tint = if (highlightHost) MintSuccess else GoldAccent,
                  modifier = Modifier.size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = device.name,
                      style = MaterialTheme.typography.titleSmall,
                      color = ArenaTextPrimary,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = if (highlightHost) MintSuccess.copy(alpha = 0.18f) else ArenaSurface,
                      border = BorderStroke(
                        1.dp,
                        if (highlightHost) MintSuccess.copy(alpha = 0.65f) else ArenaOutline,
                      ),
                    ) {
                      Text(
                        text = device.deviceCategory,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlightHost) MintSuccess else ArenaTextSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Text(
                    text = device.address,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Connect",
                style = MaterialTheme.typography.labelLarge,
                color = if (highlightHost) MintSuccess else GoldAccent,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LobbyRosterRow(
  name: String,
  roleTag: String,
  color: PlayerColor,
  ready: Boolean,
) {
  val pal = color.palette()
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, pal.primary.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(pal.primary)
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        )
        Text(
          text = name,
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (ready) MintSuccess.copy(alpha = 0.16f) else ArenaSurface,
        border = BorderStroke(1.dp, if (ready) MintSuccess.copy(alpha = 0.6f) else ArenaOutline),
      ) {
        Text(
          text = roleTag,
          style = MaterialTheme.typography.labelSmall,
          color = if (ready) MintSuccess else ArenaTextSecondary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}
