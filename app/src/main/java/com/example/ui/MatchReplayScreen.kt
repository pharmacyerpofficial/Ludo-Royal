package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MatchReplay
import com.example.data.ReplayEventType
import com.example.data.ReplayFrame
import com.example.game.PlayerConfig
import com.example.game.TokenState
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.palette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun MatchReplayScreen(
  replay: MatchReplay?,
  fallbackBoardThemeId: String,
  fallbackDiceThemeId: String,
  fallbackTokenStyleId: String,
  onBack: () -> Unit,
) {
  var showLogDialog by remember { mutableStateOf(false) }

  BackHandler {
    if (showLogDialog) {
      showLogDialog = false
    } else {
      onBack()
    }
  }

  if (replay == null || replay.frames.isEmpty()) {
    EmptyReplayView(onBack = onBack)
    return
  }

  var currentStepIndex by remember(replay.matchId) { mutableIntStateOf(0) }
  var isPlaying by remember(replay.matchId) { mutableStateOf(false) }
  var speedMultiplier by remember(replay.matchId) { mutableIntStateOf(1) }

  val maxStep = (replay.frames.size - 1).coerceAtLeast(0)
  val safeIndex = currentStepIndex.coerceIn(0, maxStep)
  val currentFrame = replay.frames[safeIndex]
  val reconstructedTokens = remember(replay.matchId, safeIndex) {
    replay.tokensAtFrame(safeIndex)
  }

  val boardTheme = replay.boardThemeId.ifBlank { fallbackBoardThemeId }
  val diceTheme = replay.diceThemeId.ifBlank { fallbackDiceThemeId }
  val tokenStyle = replay.tokenStyleId.ifBlank { fallbackTokenStyleId }
  val (arenaTop, arenaBottom) = remember(boardTheme) { boardThemeArenaColors(boardTheme) }

  LaunchedEffect(isPlaying, speedMultiplier, safeIndex, replay.matchId) {
    if (isPlaying) {
      if (safeIndex >= maxStep) {
        isPlaying = false
      } else {
        val delayMs = when (speedMultiplier) {
          4 -> 220L
          2 -> 420L
          else -> 780L
        }
        delay(delayMs)
        currentStepIndex = (safeIndex + 1).coerceAtMost(maxStep)
      }
    }
  }

  LudoColorfulBackground(
    modifier = Modifier.testTag("match_replay_screen"),
    contentModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
    boardThemeId = boardTheme,
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      val isWide = maxWidth > maxHeight && maxWidth >= 600.dp

      if (isWide) {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .weight(1.1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            ReplayBoardCanvas(
              replay = replay,
              currentFrame = currentFrame,
              tokens = reconstructedTokens,
              boardTheme = boardTheme,
              tokenStyle = tokenStyle,
              modifier = Modifier.fillMaxHeight(0.95f),
            )
          }

          Column(
            modifier = Modifier
              .weight(0.9f)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            ReplayTopBar(
              replay = replay,
              onBack = onBack,
              onOpenLog = {
                isPlaying = false
                showLogDialog = true
              },
            )
            ReplayPlayersStrip(
              players = replay.players,
              tokens = reconstructedTokens,
              currentFrame = currentFrame,
            )
            ReplayTransportDock(
              replay = replay,
              frameIndex = safeIndex,
              maxStep = maxStep,
              currentFrame = currentFrame,
              isPlaying = isPlaying,
              speedMultiplier = speedMultiplier,
              diceThemeId = diceTheme,
              onScrub = { next ->
                isPlaying = false
                currentStepIndex = next.coerceIn(0, maxStep)
              },
              onJumpStart = {
                isPlaying = false
                currentStepIndex = 0
              },
              onStepBack = {
                isPlaying = false
                currentStepIndex = (safeIndex - 1).coerceAtLeast(0)
              },
              onTogglePlay = {
                if (!isPlaying && safeIndex >= maxStep) {
                  currentStepIndex = 0
                }
                isPlaying = !isPlaying
              },
              onStepForward = {
                isPlaying = false
                currentStepIndex = (safeIndex + 1).coerceAtMost(maxStep)
              },
              onJumpEnd = {
                isPlaying = false
                currentStepIndex = maxStep
              },
              onCycleSpeed = {
                speedMultiplier = when (speedMultiplier) {
                  1 -> 2
                  2 -> 4
                  else -> 1
                }
              },
            )
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .align(Alignment.Center),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          ReplayTopBar(
            replay = replay,
            onBack = onBack,
            onOpenLog = {
              isPlaying = false
              showLogDialog = true
            },
          )

          ReplayPlayersStrip(
            players = replay.players,
            tokens = reconstructedTokens,
            currentFrame = currentFrame,
          )

          Box(
            modifier = Modifier
              .weight(1f, fill = false)
              .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            ReplayBoardCanvas(
              replay = replay,
              currentFrame = currentFrame,
              tokens = reconstructedTokens,
              boardTheme = boardTheme,
              tokenStyle = tokenStyle,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          ReplayTransportDock(
            replay = replay,
            frameIndex = safeIndex,
            maxStep = maxStep,
            currentFrame = currentFrame,
            isPlaying = isPlaying,
            speedMultiplier = speedMultiplier,
            diceThemeId = diceTheme,
            onScrub = { next ->
              isPlaying = false
              currentStepIndex = next.coerceIn(0, maxStep)
            },
            onJumpStart = {
              isPlaying = false
              currentStepIndex = 0
            },
            onStepBack = {
              isPlaying = false
              currentStepIndex = (safeIndex - 1).coerceAtLeast(0)
            },
            onTogglePlay = {
              if (!isPlaying && safeIndex >= maxStep) {
                currentStepIndex = 0
              }
              isPlaying = !isPlaying
            },
            onStepForward = {
              isPlaying = false
              currentStepIndex = (safeIndex + 1).coerceAtMost(maxStep)
            },
            onJumpEnd = {
              isPlaying = false
              currentStepIndex = maxStep
            },
            onCycleSpeed = {
              speedMultiplier = when (speedMultiplier) {
                1 -> 2
                2 -> 4
                else -> 1
              }
            },
          )
        }
      }
    }

    ReplayTimelineDialog(
      visible = showLogDialog,
      replay = replay,
      currentStepIndex = safeIndex,
      onJumpToStep = { step ->
        currentStepIndex = step.coerceIn(0, maxStep)
        showLogDialog = false
      },
      onDismiss = { showLogDialog = false },
    )
  }
}

@Composable
private fun ReplayBoardCanvas(
  replay: MatchReplay,
  currentFrame: ReplayFrame,
  tokens: Map<com.example.game.PlayerColor, List<TokenState>>,
  boardTheme: String,
  tokenStyle: String,
  modifier: Modifier = Modifier,
) {
  val movingHighlight = if (currentFrame.eventType == ReplayEventType.TOKEN_MOVE &&
    currentFrame.movedTokenIds.isNotEmpty()
  ) {
    currentFrame.actorColor to currentFrame.movedTokenIds
  } else {
    null
  }
  LudoBoardCanvas(
    players = replay.players,
    tokens = tokens,
    rules = replay.rules,
    currentTurnColor = currentFrame.actorColor,
    legalTokenIds = emptyList(),
    activeMovingTokens = movingHighlight,
    captureBurst = null,
    onTokenTap = {},
    modifier = modifier,
    boardThemeId = boardTheme,
    tokenStyleId = tokenStyle,
  )
}

@Composable
private fun ReplayTopBar(
  replay: MatchReplay,
  onBack: () -> Unit,
  onOpenLog: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("replay_back_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = ArenaSurfaceElevated,
          contentColor = ArenaTextPrimary,
        ),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back",
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Match Replay",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${replay.modeLabel}  •  ${replay.totalTurns} turns",
          style = MaterialTheme.typography.labelSmall,
          color = GoldAccent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    OutlinedButton(
      onClick = onOpenLog,
      modifier = Modifier
        .height(44.dp)
        .testTag("replay_timeline_button"),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
      colors = ButtonDefaults.outlinedButtonColors(
        containerColor = ArenaSurfaceElevated,
        contentColor = GoldAccent,
      ),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ListAlt,
        contentDescription = "Open move log",
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = "Log (${replay.frames.size})", style = MaterialTheme.typography.labelMedium)
    }
  }
}

@Composable
private fun ReplayPlayersStrip(
  players: List<PlayerConfig>,
  tokens: Map<com.example.game.PlayerColor, List<TokenState>>,
  currentFrame: ReplayFrame,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    players.forEach { p ->
      val pal = p.color.palette()
      val isActor = p.color == currentFrame.actorColor
      val list = tokens[p.color].orEmpty()
      val homeCount = list.count { it.isFinished }
      val captures = currentFrame.capturesByPlayer[p.color] ?: 0
      Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
        color = if (isActor) ArenaSurfaceElevated else ArenaSurface,
        border = BorderStroke(
          width = if (isActor) 1.8.dp else 1.dp,
          color = if (isActor) GoldAccent else ArenaOutline,
        ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier
              .size(11.dp)
              .clip(CircleShape)
              .background(pal.primary)
              .border(1.dp, Color.White, CircleShape),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = p.name,
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextPrimary,
              fontWeight = if (isActor) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$homeCount/${list.size} Home • KO $captures",
              style = MaterialTheme.typography.labelSmall,
              color = if (isActor) pal.highlight else ArenaTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReplayTransportDock(
  replay: MatchReplay,
  frameIndex: Int,
  maxStep: Int,
  currentFrame: ReplayFrame,
  isPlaying: Boolean,
  speedMultiplier: Int,
  diceThemeId: String,
  onScrub: (Int) -> Unit,
  onJumpStart: () -> Unit,
  onStepBack: () -> Unit,
  onTogglePlay: () -> Unit,
  onStepForward: () -> Unit,
  onJumpEnd: () -> Unit,
  onCycleSpeed: () -> Unit,
) {
  val actorPlayer = replay.playerFor(currentFrame.actorColor)
  val actorPal = currentFrame.actorColor.palette()
  val isHighlight = currentFrame.capturedTokens.isNotEmpty() ||
    currentFrame.reachedGoal ||
    currentFrame.eventType == ReplayEventType.MATCH_END

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.5.dp, if (isHighlight) GoldAccent else ArenaOutline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(12.dp)
              .clip(CircleShape)
              .background(actorPal.primary)
              .border(1.dp, Color.White, CircleShape),
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isHighlight) GoldAccent.copy(alpha = 0.2f) else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (isHighlight) GoldAccent else ArenaOutline),
          ) {
            Text(
              text = "T${currentFrame.turnNumber} • ${currentFrame.eventType.badgeLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = if (isHighlight) GoldAccent else actorPal.highlight,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Text(
            text = actorPlayer?.name ?: currentFrame.actorColor.displayName,
            style = MaterialTheme.typography.labelMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (currentFrame.diceValues.isNotEmpty()) {
            currentFrame.diceValues.forEach { dVal ->
              Box(modifier = Modifier.size(26.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawDieFace(value = dVal, diceThemeId = diceThemeId)
                }
              }
            }
          }
          Text(
            text = "${frameIndex + 1}/${replay.frames.size}",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
            modifier = Modifier.testTag("replay_step_counter"),
          )
        }
      }

      Text(
        text = currentFrame.summary,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isHighlight) GoldAccent else ArenaTextPrimary,
        fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("replay_frame_summary"),
      )

      Slider(
        value = frameIndex.toFloat(),
        onValueChange = { onScrub(it.roundToInt()) },
        valueRange = 0f..maxStep.toFloat().coerceAtLeast(1f),
        enabled = maxStep > 0,
        colors = SliderDefaults.colors(
          thumbColor = GoldAccent,
          activeTrackColor = GoldAccent,
          inactiveTrackColor = ArenaOutline,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("replay_scrubber"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onJumpStart,
          enabled = frameIndex > 0,
          modifier = Modifier
            .size(48.dp)
            .testTag("replay_start_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Icon(imageVector = Icons.Rounded.FirstPage, contentDescription = "Jump to start")
        }

        IconButton(
          onClick = onStepBack,
          enabled = frameIndex > 0,
          modifier = Modifier
            .size(48.dp)
            .testTag("replay_prev_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Icon(imageVector = Icons.Rounded.SkipPrevious, contentDescription = "Previous step")
        }

        FilledIconButton(
          onClick = onTogglePlay,
          modifier = Modifier
            .size(54.dp)
            .testTag("replay_play_pause_button"),
          colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause replay" else "Play replay",
            modifier = Modifier.size(30.dp),
          )
        }

        IconButton(
          onClick = onStepForward,
          enabled = frameIndex < maxStep,
          modifier = Modifier
            .size(48.dp)
            .testTag("replay_next_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Icon(imageVector = Icons.Rounded.SkipNext, contentDescription = "Next step")
        }

        IconButton(
          onClick = onJumpEnd,
          enabled = frameIndex < maxStep,
          modifier = Modifier
            .size(48.dp)
            .testTag("replay_end_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Icon(imageVector = Icons.AutoMirrored.Rounded.LastPage, contentDescription = "Jump to end")
        }

        Surface(
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCycleSpeed)
            .testTag("replay_speed_button"),
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${speedMultiplier}x",
              style = MaterialTheme.typography.labelLarge,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReplayTimelineDialog(
  visible: Boolean,
  replay: MatchReplay,
  currentStepIndex: Int,
  onJumpToStep: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var filterIndex by remember { mutableIntStateOf(0) } // 0=All, 1=Moves & KOs, 2=Rolls

  val filteredFrames = remember(replay.matchId, filterIndex) {
    when (filterIndex) {
      1 -> replay.frames.filter {
        it.eventType == ReplayEventType.TOKEN_MOVE ||
          it.capturedTokens.isNotEmpty() ||
          it.eventType == ReplayEventType.MATCH_END
      }
      2 -> replay.frames.filter { it.eventType == ReplayEventType.DICE_ROLL }
      else -> replay.frames
    }
  }

  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(imageVector = Icons.Rounded.History, contentDescription = null, tint = GoldAccent)
        Text(
          text = "Match Event Log",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf("All", "Moves", "Rolls").forEachIndexed { idx, label ->
            val selected = filterIndex == idx
            Surface(
              modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { filterIndex = idx },
              shape = RoundedCornerShape(10.dp),
              color = if (selected) GoldAccent else ArenaSurfaceElevated,
              border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filteredFrames, key = { it.stepIndex }) { frame ->
            val isCurrent = frame.stepIndex == currentStepIndex
            val pal = frame.actorColor.palette()
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onJumpToStep(frame.stepIndex) },
              shape = RoundedCornerShape(12.dp),
              color = if (isCurrent) GoldAccent.copy(alpha = 0.16f) else ArenaSurfaceElevated,
              border = BorderStroke(
                width = if (isCurrent) 1.5.dp else 1.dp,
                color = if (isCurrent) GoldAccent else ArenaOutline,
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(pal.primary),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Step ${frame.stepIndex + 1} • Turn ${frame.turnNumber} (${frame.eventType.badgeLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrent) GoldAccent else ArenaTextSecondary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = frame.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (frame.diceValues.isNotEmpty()) {
                  Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(
                      imageVector = Icons.Rounded.Casino,
                      contentDescription = null,
                      tint = GoldAccent,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = frame.diceValues.joinToString("+"),
                      style = MaterialTheme.typography.labelSmall,
                      color = GoldAccent,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(text = "Close", color = GoldAccent)
      }
    },
  )
}

@Composable
private fun EmptyReplayView(onBack: () -> Unit) {
  LudoColorfulBackground(
    contentModifier = Modifier
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, ArenaOutline),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.EmojiEvents,
          contentDescription = null,
          tint = GoldAccent,
          modifier = Modifier.size(44.dp),
        )
        Text(
          text = "No Completed Match Yet",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
        Text(
          text = "Finish any Offline, Online, Bluetooth, or Tournament game and come back here to scrub through every dice roll and token move.",
          style = MaterialTheme.typography.bodyMedium,
          color = ArenaTextSecondary,
        )
        OutlinedButton(
          onClick = onBack,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(text = "Back", color = MintSuccess)
        }
      }
    }
  }
}
