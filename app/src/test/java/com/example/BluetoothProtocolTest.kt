package com.example

import com.example.bluetooth.BluetoothMessage
import com.example.bluetooth.BluetoothProtocol
import com.example.game.AiDifficulty
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.SeatConfig
import com.example.game.ThreeSixesPenalty
import com.example.game.WinCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BluetoothProtocolTest {

  @Test
  fun lobbyUpdateRoundTripPreservesConfigAndRules() {
    val config = MatchConfig(
      playerCount = 3,
      seats = listOf(
        SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "HostPlayer", color = PlayerColor.CYAN, tokenStyleId = "token_chess_pawn"),
        SeatConfig(seatIndex = 1, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "GuestOne", color = PlayerColor.ORANGE, tokenStyleId = "token_classic"),
        SeatConfig(seatIndex = 2, isBot = true, difficulty = AiDifficulty.HARD, name = "PurpleBot", color = PlayerColor.PURPLE, tokenStyleId = "token_classic"),
        SeatConfig(seatIndex = 3, isBot = true, difficulty = AiDifficulty.EASY, name = "BlueBot", color = PlayerColor.BLUE, tokenStyleId = "token_classic"),
      ),
      rules = LudoRules(
        diceCount = 2,
        tokensPerPlayer = 2,
        safeStarSquares = false,
        captureMode = CaptureMode.FORCED,
        capturePenalty = CapturePenalty.BACK_10_STEPS,
        threeSixesPenalty = ThreeSixesPenalty.TOKEN_GOES_HOME,
        winCondition = WinCondition.LAST_ONE_STANDING,
        turnTimerSeconds = 20,
      ),
    )

    val original = BluetoothMessage.LobbyUpdate(
      hostName = "HostPlayer",
      config = config,
      assignedColor = PlayerColor.ORANGE,
      connectedGuests = 1,
    )

    val decoded = BluetoothProtocol.decode(BluetoothProtocol.encode(original))
    assertEquals(original, decoded)
  }

  @Test
  fun startAndTurnMessagesRoundTripCleanly() {
    val config = MatchConfig(
      playerCount = 2,
      rules = LudoRules(tokensPerPlayer = 3),
    )
    val messages = listOf(
      BluetoothMessage.Hello(playerName = "Alice", avatarId = 3, tokenStyle = "token_chess_pawn"),
      BluetoothMessage.StartMatch(config = config, assignedColor = PlayerColor.GREEN),
      BluetoothMessage.ActionRoll,
      BluetoothMessage.RollResult(rollerColor = PlayerColor.GREEN, diceValues = listOf(6, 4)),
      BluetoothMessage.ActionSelectDie(dieIndex = 1),
      BluetoothMessage.SelectDieResult(moverColor = PlayerColor.RED, dieIndex = 0),
      BluetoothMessage.ActionMove(tokenId = 2, dieIndex = 0),
      BluetoothMessage.MoveResult(
        moverColor = PlayerColor.GREEN,
        tokenId = 1,
        dieIndex = 0,
        promotionName = "QUEEN",
      ),
      BluetoothMessage.ActionSkip,
      BluetoothMessage.SkipResult(moverColor = PlayerColor.YELLOW),
      BluetoothMessage.RoomClosed(reason = "Host ended match"),
    )

    messages.forEach { msg ->
      val encoded = BluetoothProtocol.encode(msg)
      assertTrue("Encoded line must not contain newlines", !encoded.contains('\n'))
      val decoded = BluetoothProtocol.decode(encoded)
      assertEquals(msg, decoded)
    }
  }

  @Test
  fun syncAndClockAndMusicMessagesRoundTripCleanly() {
    val messages = listOf(
      BluetoothMessage.ClockPing(pingId = 7, t1ClientMs = 123456L),
      BluetoothMessage.ClockPong(pingId = 7, t1ClientMs = 123456L, t2HostRxMs = 123500L, t3HostTxMs = 123502L),
      BluetoothMessage.MusicSync(
        enabled = true,
        anchorHostMs = 90000L,
        trackDurationMs = 7200L,
        hostSentMs = 93600L,
        forceSnap = true,
      ),
      BluetoothMessage.StateSnapshot(
        seq = 14L,
        turnCount = 9,
        currentTurnColor = PlayerColor.BLUE,
        phaseName = "CHOOSING_TOKEN",
        diceValues = listOf(6, 4),
        remainingDice = listOf(4),
        selectedDieIndex = 0,
        earnedBonusThisRoll = true,
        consecutiveSixes = 1,
        tokensByColor = mapOf(
          PlayerColor.RED to listOf(0, 12, -1, 57),
          PlayerColor.BLUE to listOf(3, -1, 22, 10),
        ),
        promotionsByColor = mapOf(
          PlayerColor.RED to listOf(null, null, null, "QUEEN"),
          PlayerColor.BLUE to listOf(null, null, null, null),
        ),
        finishedOrder = listOf(PlayerColor.YELLOW),
        winningColors = emptyList(),
        capturesByPlayer = mapOf(PlayerColor.RED to 2, PlayerColor.BLUE to 1),
        sixesByPlayer = mapOf(PlayerColor.RED to 3, PlayerColor.BLUE to 1),
        aiColors = listOf(PlayerColor.YELLOW, PlayerColor.BLUE),
        firstOpeningBonusOwner = PlayerColor.RED,
        firstHomeBonusOwner = null,
        statusMessage = "BlueBot's turn",
      ),
      BluetoothMessage.ActionRequestSync,
    )

    messages.forEach { msg ->
      val encoded = BluetoothProtocol.encode(msg)
      assertTrue("Encoded sync line must not contain newlines", !encoded.contains('\n'))
      assertEquals(msg, BluetoothProtocol.decode(encoded))
    }
  }

  @Test
  fun deviceFilterBlocksKeyboardsMiceAudioAndBleOnlyPeripherals() {
    val classic = android.bluetooth.BluetoothDevice.DEVICE_TYPE_CLASSIC
    val bleOnly = android.bluetooth.BluetoothDevice.DEVICE_TYPE_LE

    // Keyboards & mice blocked
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "Logitech K380",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.PERIPHERAL,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "MX Master 3 Mouse",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.UNCATEGORIZED,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "Apple Magic Keyboard",
        majorDeviceClass = null,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    // Audio, wearables & BLE accessories blocked
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "Pixel Buds Pro",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "Galaxy Watch 7",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.WEARABLE,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "BLE Sensor",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.PHONE,
        deviceType = bleOnly,
        hasGameServiceUuid = false,
      ),
    )
    // Unnamed junk blocked
    org.junit.Assert.assertFalse(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "   ",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.UNCATEGORIZED,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )

    // Android phones, tablets/PCs, and explicit Ludo hosts accepted
    assertTrue(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "Pixel 9",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.PHONE,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    assertTrue(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = "Galaxy Tab S9",
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.COMPUTER,
        deviceType = classic,
        hasGameServiceUuid = false,
      ),
    )
    assertTrue(
      com.example.bluetooth.BluetoothLudoManager.isGameCompatibleDevice(
        name = null,
        majorDeviceClass = android.bluetooth.BluetoothClass.Device.Major.UNCATEGORIZED,
        deviceType = classic,
        hasGameServiceUuid = true,
      ),
    )
  }

  @Test
  fun musicSyncComputesExactCircularTargetAndDrift() {
    val dur = 7200L
    // 7200ms loop: elapsed 7200 + 1850 wraps cleanly to 1850ms
    assertEquals(
      1850,
      com.example.audio.SoundEngine.computeSyncTargetPositionMs(
        anchorMasterMs = 10_000L,
        masterNowMs = 19_050L,
        trackDurationMs = dur,
      ),
    )
    // Negative elapsed wraps cleanly backwards
    assertEquals(
      7000,
      com.example.audio.SoundEngine.computeSyncTargetPositionMs(
        anchorMasterMs = 10_000L,
        masterNowMs = 9_800L,
        trackDurationMs = dur,
      ),
    )
    // Circular phase drift across 0ms loop boundary (7190ms vs 15ms is 25ms apart, not 7175ms)
    assertEquals(
      25L,
      com.example.audio.SoundEngine.computeCircularPhaseDriftMs(
        currentPosMs = 7190L,
        targetPosMs = 15L,
        trackDurationMs = dur,
      ),
    )
  }

  @Test
  fun invalidPayloadReturnsNullSafely() {
    assertNull(BluetoothProtocol.decode(""))
    assertNull(BluetoothProtocol.decode("{bad json"))
    assertNull(BluetoothProtocol.decode("""{"type":"UNKNOWN_PACKET"}"""))
  }
}
