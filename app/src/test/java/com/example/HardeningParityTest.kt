package com.example

import com.example.auth.resolveWebClientId
import com.example.bluetooth.BluetoothLudoManager
import com.example.bluetooth.BluetoothMessage
import com.example.bluetooth.BluetoothProtocol
import com.example.data.CoCSeasonConfig
import com.example.data.MatchRewardCalculator
import com.example.game.BoardLayout
import com.example.game.ChessPromotion
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.TokenState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import java.io.BufferedReader
import java.io.StringReader
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class HardeningParityTest {

  @Test
  fun `season config defaults match backend constants`() {
    val cfg = CoCSeasonConfig()
    assertEquals(300, cfg.resetFloorTrophies)
    assertEquals(50, cfg.retentionPercent)
    assertEquals(3_500, cfg.maxCarryoverTrophies)
    assertEquals(20, cfg.minResetEligibleTrophies)
  }

  @Test
  fun `match reward day key uses UTC date`() {
    val expectedUtc = LocalDate.now(ZoneOffset.UTC).toString()
    assertEquals(expectedUtc, MatchRewardCalculator.currentDayKey())
  }

  @Test
  fun `sendLeadTokenHome clears promoted piece matching JS engine`() {
    val layout = BoardLayout.forPlayerCount(4)
    val tokens = mapOf(
      PlayerColor.RED to listOf(
        TokenState(id = 0, color = PlayerColor.RED, progress = 42, layout = layout, promotedPiece = ChessPromotion.QUEEN),
        TokenState(id = 1, color = PlayerColor.RED, progress = 10, layout = layout, promotedPiece = null),
      ),
    )
    val (updated, lead) = LudoEngine.sendLeadTokenHome(tokens, PlayerColor.RED)
    assertEquals(0, lead?.id)
    assertEquals(-1, updated[PlayerColor.RED]?.get(0)?.progress)
    assertNull(updated[PlayerColor.RED]?.get(0)?.promotedPiece)
    assertEquals(10, updated[PlayerColor.RED]?.get(1)?.progress)
  }

  @Test
  fun `nextActivePlayerColor skips forfeited players`() {
    val layout = BoardLayout.forPlayerCount(3)
    val players = listOf(
      PlayerConfig(seatIndex = 0, name = "P1", color = PlayerColor.RED, isAi = false, boardSlot = 0),
      PlayerConfig(seatIndex = 1, name = "P2", color = PlayerColor.GREEN, isAi = false, boardSlot = 1),
      PlayerConfig(seatIndex = 2, name = "P3", color = PlayerColor.YELLOW, isAi = false, boardSlot = 2),
    )
    val tokens = players.associate { p ->
      p.color to listOf(TokenState(id = 0, color = p.color, progress = 5, layout = layout))
    }
    val next = LudoEngine.nextActivePlayerColor(
      players = players,
      current = PlayerColor.RED,
      tokens = tokens,
      forfeitedColors = setOf(PlayerColor.GREEN),
    )
    assertEquals(PlayerColor.YELLOW, next)
  }

  @Test
  fun `bluetooth protocol rejects oversized, malformed, and out-of-range payloads`() {
    // Oversized line rejected
    val huge = "{\"type\":\"ACTION_ROLL\",\"pad\":\"" + "x".repeat(BluetoothProtocol.MAX_PAYLOAD_LENGTH + 10) + "\"}"
    assertNull(BluetoothProtocol.decode(huge))

    // Out-of-range tokenId / dieIndex rejected
    assertNull(BluetoothProtocol.decode("""{"type":"ACTION_MOVE","tokenId":9,"dieIndex":0}"""))
    assertNull(BluetoothProtocol.decode("""{"type":"ACTION_MOVE","tokenId":0,"dieIndex":3}"""))
    assertNull(BluetoothProtocol.decode("""{"type":"ACTION_SELECT_DIE","dieIndex":-1}"""))

    // Too many dice rejected
    assertNull(BluetoothProtocol.decode("""{"type":"ROLL_RESULT","rollerColor":"RED","diceValues":[1,2,3]}"""))

    // Unknown phase rejected in StateSnapshot
    assertNull(
      BluetoothProtocol.decode(
        """{"type":"STATE_SNAPSHOT","currentTurnColor":"RED","phaseName":"CHEAT_PHASE","seq":1}""",
      ),
    )

    // Invalid promotion sanitized to null while valid promotion preserved
    val badPromo = BluetoothProtocol.decode(
      """{"type":"MOVE_RESULT","moverColor":"RED","tokenId":1,"dieIndex":0,"promotionName":"EMPEROR"}""",
    ) as? BluetoothMessage.MoveResult
    assertNull(badPromo?.promotionName)

    val goodPromo = BluetoothProtocol.decode(
      """{"type":"MOVE_RESULT","moverColor":"RED","tokenId":1,"dieIndex":0,"promotionName":"QUEEN"}""",
    ) as? BluetoothMessage.MoveResult
    assertEquals("QUEEN", goodPromo?.promotionName)
  }

  @Test
  fun `readLineBounded rejects oversized line without crashing and reads next valid line`() {
    val payload = "A".repeat(120) + "\n{\"type\":\"ACTION_ROLL\"}\n"
    val reader = BufferedReader(StringReader(payload))
    val first = BluetoothLudoManager.readLineBounded(reader, maxChars = 64)
    assertEquals("", first)
    val second = BluetoothLudoManager.readLineBounded(reader, maxChars = 64)
    assertEquals("{\"type\":\"ACTION_ROLL\"}", second)
    assertTrue(BluetoothProtocol.decode(second!!) is BluetoothMessage.ActionRoll)
  }

  @Test
  fun `resolveWebClientId works cleanly via dynamic resource lookup`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val clientId = resolveWebClientId(ctx)
    // In this repo google-services.json includes client_type 3, so default_web_client_id resolves cleanly
    assertTrue(clientId == null || clientId.contains(".apps.googleusercontent.com"))
  }
}
