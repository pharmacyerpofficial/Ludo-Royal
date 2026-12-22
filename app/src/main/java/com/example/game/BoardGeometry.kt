package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class HexCellFrame(
  val centerX: Float,
  val centerY: Float,
  val angleRad: Float,
  val cellSize: Float,
)

/**
 * Board geometry supporting both:
 * - CLASSIC_4: 15x15 4-arm cross board (52 main track cells)
 * - HEX_6: 6-arm radial hexagonal board (78 main track cells)
 */
object BoardGeometry {

  /**
   * 52 outer track cells ordered clockwise starting at Red's start square (col=1, row=6).
   */
  val MAIN_TRACK_CELLS: List<Pair<Int, Int>> = listOf(
    // Red arm top row moving right (0..4)
    1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
    // Top arm left col moving up (5..10)
    6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
    // Top arm center turning right (11..12)
    7 to 0, 8 to 0,
    // Top arm right col moving down (13..17) -- 13 is Green Start (8, 1)
    8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
    // Right arm top row moving right (18..23)
    9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
    // Right arm center turning down (24..25)
    14 to 7, 14 to 8,
    // Right arm bottom row moving left (26..30) -- 26 is Yellow Start (13, 8)
    13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
    // Bottom arm right col moving down (31..36)
    8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
    // Bottom arm center turning left (37..38)
    7 to 14, 6 to 14,
    // Bottom arm left col moving up (39..43) -- 39 is Blue Start (6, 13)
    6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
    // Left arm bottom row moving left (44..49)
    5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
    // Left arm center turning up (50..51)
    0 to 7, 0 to 6,
  )

  val START_TRACK_INDICES: Map<PlayerColor, Int> = mapOf(
    PlayerColor.RED to 0,
    PlayerColor.GREEN to 13,
    PlayerColor.YELLOW to 26,
    PlayerColor.BLUE to 39,
  )

  val STAR_TRACK_INDICES: Set<Int> = setOf(8, 21, 34, 47)

  val SAFE_TRACK_INDICES: Set<Int> = START_TRACK_INDICES.values.toSet() + STAR_TRACK_INDICES

  val HEX_START_TRACK_INDICES: Map<PlayerColor, Int> = mapOf(
    PlayerColor.RED to 0,
    PlayerColor.GREEN to 13,
    PlayerColor.YELLOW to 26,
    PlayerColor.BLUE to 39,
    PlayerColor.PURPLE to 52,
    PlayerColor.CYAN to 65,
  )

  val HEX_STAR_TRACK_INDICES: Set<Int> = setOf(8, 21, 34, 47, 60, 73)

  val HEX_SAFE_TRACK_INDICES: Set<Int> = HEX_START_TRACK_INDICES.values.toSet() + HEX_STAR_TRACK_INDICES

  fun safeTrackIndices(layout: BoardLayout): Set<Int> = when (layout) {
    BoardLayout.CLASSIC_4 -> SAFE_TRACK_INDICES
    BoardLayout.HEX_6 -> HEX_SAFE_TRACK_INDICES
  }

  fun starTrackIndices(layout: BoardLayout): Set<Int> = when (layout) {
    BoardLayout.CLASSIC_4 -> STAR_TRACK_INDICES
    BoardLayout.HEX_6 -> HEX_STAR_TRACK_INDICES
  }

  fun startTrackIndices(layout: BoardLayout): Map<PlayerColor, Int> = when (layout) {
    BoardLayout.CLASSIC_4 -> START_TRACK_INDICES
    BoardLayout.HEX_6 -> HEX_START_TRACK_INDICES
  }

  fun classicStartTrackIndex(boardSlot: Int): Int = when (boardSlot.coerceIn(0, 3)) {
    0 -> 0
    1 -> 13
    2 -> 26
    else -> 39
  }

  fun homeStretchCellForSlot(boardSlot: Int, stretchStep: Int): Pair<Int, Int> {
    val s = stretchStep.coerceIn(0, 4)
    return when (boardSlot.coerceIn(0, 3)) {
      0 -> (1 + s) to 7
      1 -> 7 to (1 + s)
      2 -> (13 - s) to 7
      else -> 7 to (13 - s)
    }
  }

  fun homeStretchCell(color: PlayerColor, stretchStep: Int): Pair<Int, Int> =
    homeStretchCellForSlot(color.defaultBoardSlot, stretchStep)

  fun yardOriginForSlot(boardSlot: Int): Pair<Int, Int> = when (boardSlot.coerceIn(0, 3)) {
    0 -> 0 to 0
    1 -> 9 to 0
    2 -> 9 to 9
    else -> 0 to 9
  }

  fun yardOrigin(color: PlayerColor): Pair<Int, Int> =
    yardOriginForSlot(color.defaultBoardSlot)

  fun yardTokenCenterForSlot(
    boardSlot: Int,
    tokenId: Int,
    tokensPerPlayer: Int = 4,
  ): Pair<Float, Float> {
    val (ox, oy) = yardOriginForSlot(boardSlot)
    val (dx, dy) = when (tokensPerPlayer.coerceIn(1, 4)) {
      1 -> 3.0f to 3.0f
      2 -> (if (tokenId % 2 == 0) 2.1f else 3.9f) to 3.0f
      3 -> when (tokenId % 3) {
        0 -> 3.0f to 2.05f
        1 -> 2.1f to 3.85f
        else -> 3.9f to 3.85f
      }
      else -> {
        val px = if (tokenId % 2 == 0) 2.1f else 3.9f
        val py = if (tokenId < 2) 2.1f else 3.9f
        px to py
      }
    }
    return (ox + dx) to (oy + dy)
  }

  fun yardTokenCenter(
    color: PlayerColor,
    tokenId: Int,
    tokensPerPlayer: Int = 4,
  ): Pair<Float, Float> = yardTokenCenterForSlot(color.defaultBoardSlot, tokenId, tokensPerPlayer)

  fun goalTokenCenterForSlot(boardSlot: Int, slotIndex: Int = 0): Pair<Float, Float> {
    val slot = boardSlot.coerceIn(0, 3)
    val base = when (slot) {
      0 -> 6.62f to 7.5f
      1 -> 7.5f to 6.62f
      2 -> 8.38f to 7.5f
      else -> 7.5f to 8.38f
    }
    val jitter = when (slotIndex % 4) {
      0 -> -0.22f to -0.18f
      1 -> 0.22f to -0.18f
      2 -> -0.22f to 0.18f
      else -> 0.22f to 0.18f
    }
    return when (slot) {
      0, 2 -> base.first to (base.second + jitter.second * 1.45f)
      else -> (base.first + jitter.first * 1.45f) to base.second
    }
  }

  fun goalTokenCenter(color: PlayerColor, slotIndex: Int = 0): Pair<Float, Float> =
    goalTokenCenterForSlot(color.defaultBoardSlot, slotIndex)

  // ---- Hexagonal 6-Player Geometry (normalized 0f..1f canvas space) ----

  // Regular hexagon with side 3.0 cells -> apothem = 3 * cos(30deg) = 2.5980762 cells
  const val HEX_APOTHEM_CELLS = 2.5980762f
  private val HEX_MAX_RADIUS_CELLS = hypot((HEX_APOTHEM_CELLS + 6f).toDouble(), 1.5).toFloat()
  val HEX_CELL_NORM: Float = 0.482f / HEX_MAX_RADIUS_CELLS

  fun hexArmAngleRad(armIndex: Int): Float =
    ((-90.0 + (armIndex % 6) * 60.0) * PI / 180.0).toFloat()

  private fun hexCellPosition(armIndex: Int, lateralCells: Float, radialCells: Float): HexCellFrame {
    val theta = hexArmAngleRad(armIndex)
    val ux = cos(theta.toDouble()).toFloat()
    val uy = sin(theta.toDouble()).toFloat()
    val vx = -uy
    val vy = ux
    val cx = 0.5f + HEX_CELL_NORM * (radialCells * ux + lateralCells * vx)
    val cy = 0.5f + HEX_CELL_NORM * (radialCells * uy + lateralCells * vy)
    return HexCellFrame(cx, cy, theta, HEX_CELL_NORM)
  }

  fun hexTrackCellFrame(trackIndex: Int): HexCellFrame {
    val idx = ((trackIndex % 78) + 78) % 78
    val arm = idx / 13
    val offset = idx % 13
    val nextArm = (arm + 1) % 6
    return when {
      offset in 0..4 -> hexCellPosition(arm, 1.0f, HEX_APOTHEM_CELLS + (4 - offset) + 0.5f)
      offset in 5..10 -> hexCellPosition(nextArm, -1.0f, HEX_APOTHEM_CELLS + (offset - 5) + 0.5f)
      offset == 11 -> hexCellPosition(nextArm, 0.0f, HEX_APOTHEM_CELLS + 5.5f)
      else -> hexCellPosition(nextArm, 1.0f, HEX_APOTHEM_CELLS + 5.5f)
    }
  }

  fun hexHomeStretchCellFrame(color: PlayerColor, stretchStep: Int): HexCellFrame {
    val arm = color.ordinal.coerceIn(0, 5)
    val step = stretchStep.coerceIn(0, 4)
    return hexCellPosition(arm, 0.0f, HEX_APOTHEM_CELLS + (4 - step) + 0.5f)
  }

  fun hexYardCenterNormalized(color: PlayerColor): Pair<Float, Float> {
    val bisector = hexArmAngleRad(color.ordinal) + (PI / 6.0).toFloat()
    val dist = 6.45f * HEX_CELL_NORM
    return (0.5f + dist * cos(bisector.toDouble()).toFloat()) to
      (0.5f + dist * sin(bisector.toDouble()).toFloat())
  }

  fun hexYardTokenCenterNormalized(
    color: PlayerColor,
    tokenId: Int,
    tokensPerPlayer: Int = 4,
  ): Pair<Float, Float> {
    val (yx, yy) = hexYardCenterNormalized(color)
    val offset = when (tokensPerPlayer.coerceIn(1, 4)) {
      1 -> 0f to 0f
      2 -> if (tokenId == 0) -0.50f to 0f else 0.50f to 0f
      3 -> when (tokenId % 3) {
        0 -> 0f to -0.54f
        1 -> -0.50f to 0.36f
        else -> 0.50f to 0.36f
      }
      else -> {
        val dx = if (tokenId % 2 == 0) -0.48f else 0.48f
        val dy = if (tokenId < 2) -0.48f else 0.48f
        dx to dy
      }
    }
    return (yx + offset.first * HEX_CELL_NORM) to (yy + offset.second * HEX_CELL_NORM)
  }

  fun hexGoalTokenCenterNormalized(color: PlayerColor, slotIndex: Int = 0): Pair<Float, Float> {
    val theta = hexArmAngleRad(color.ordinal)
    val ux = cos(theta.toDouble()).toFloat()
    val uy = sin(theta.toDouble()).toFloat()
    val vx = -uy
    val vy = ux
    val slotLateral = ((slotIndex % 4) - 1.5f) * 0.24f
    val radial = 1.62f
    return (0.5f + HEX_CELL_NORM * (radial * ux + slotLateral * vx)) to
      (0.5f + HEX_CELL_NORM * (radial * uy + slotLateral * vy))
  }

  /**
   * Returns continuous (x, y) normalized in 0f..1f board space for ANY layout and progress.
   */
  fun tokenCenterNormalized(
    color: PlayerColor,
    tokenId: Int,
    progress: Int,
    layout: BoardLayout = BoardLayout.CLASSIC_4,
    tokensPerPlayer: Int = 4,
    finishedSlotIndex: Int = 0,
    boardSlot: Int = color.defaultBoardSlot,
  ): Pair<Float, Float> {
    return when (layout) {
      BoardLayout.CLASSIC_4 -> {
        val (gx, gy) = tokenCenterForProgress(
          color = color,
          tokenId = tokenId,
          progress = progress,
          finishedSlotIndex = finishedSlotIndex,
          boardSlot = boardSlot,
          tokensPerPlayer = tokensPerPlayer,
        )
        (gx / 15f) to (gy / 15f)
      }
      BoardLayout.HEX_6 -> when {
        progress < 0 -> hexYardTokenCenterNormalized(color, tokenId, tokensPerPlayer)
        progress in 0..layout.maxMainTrackProgress -> {
          val idx = (color.startTrackIndex + progress) % layout.trackLength
          val frame = hexTrackCellFrame(idx)
          frame.centerX to frame.centerY
        }
        progress in layout.homeStretchStart until layout.goalProgress -> {
          val frame = hexHomeStretchCellFrame(color, progress - layout.homeStretchStart)
          frame.centerX to frame.centerY
        }
        else -> hexGoalTokenCenterNormalized(color, finishedSlotIndex)
      }
    }
  }

  /**
   * Returns continuous (x, y) cell center in 0f..15f grid space for CLASSIC_4 progress (-1..56).
   */
  fun tokenCenterForProgress(
    color: PlayerColor,
    tokenId: Int,
    progress: Int,
    finishedSlotIndex: Int = 0,
    boardSlot: Int = color.defaultBoardSlot,
    tokensPerPlayer: Int = 4,
  ): Pair<Float, Float> {
    return when {
      progress < 0 -> yardTokenCenterForSlot(boardSlot, tokenId, tokensPerPlayer)
      progress in 0..50 -> {
        val idx = (classicStartTrackIndex(boardSlot) + progress) % 52
        val (col, row) = MAIN_TRACK_CELLS[idx]
        (col + 0.5f) to (row + 0.5f)
      }
      progress in 51..55 -> {
        val (col, row) = homeStretchCellForSlot(boardSlot, progress - 51)
        (col + 0.5f) to (row + 0.5f)
      }
      else -> goalTokenCenterForSlot(boardSlot, finishedSlotIndex)
    }
  }

  /**
   * Logical board slot key used to detect multiple tokens sharing the exact same square.
   */
  fun cellOccupancyKey(token: TokenState): String? {
    val layout = token.layout
    return when {
      token.progress < 0 -> null
      token.progress in 0..layout.maxMainTrackProgress ->
        "T_${(token.effectiveStartTrackIndex() + token.progress) % layout.trackLength}"
      token.progress in layout.homeStretchStart until layout.goalProgress ->
        "H_${token.boardSlot}_${token.color.name}_${token.progress}"
      else -> null
    }
  }
}
