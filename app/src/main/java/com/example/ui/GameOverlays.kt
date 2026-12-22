package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdPlacementConfig
import com.example.game.CaptureMode
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.CyanPalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GreenPalette
import com.example.ui.theme.OrangePalette
import com.example.ui.theme.PinkPalette
import com.example.ui.theme.PurplePalette
import com.example.ui.theme.RedPalette
import com.example.ui.theme.YellowPalette
import com.example.ui.theme.palette
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PauseMenuOverlay(
  isMuted: Boolean,
  canRestart: Boolean = true,
  isTournamentMatch: Boolean = false,
  isOnlineTournamentMatch: Boolean = false,
  isBluetoothTournamentMatch: Boolean = false,
  activeBoardThemeId: String = "board_classic",
  onResume: () -> Unit,
  onToggleMute: () -> Unit,
  onOpenBoardThemes: (() -> Unit)? = null,
  onOpenRules: () -> Unit,
  onRestart: () -> Unit,
  onExitToMenu: () -> Unit,
) {
  var showSettingsDialog by remember { mutableStateOf(false) }

  if (showSettingsDialog) {
    BackHandler { showSettingsDialog = false }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ArenaBackgroundDeep.copy(alpha = 0.82f))
      .padding(24.dp)
      .testTag("pause_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.5.dp, ArenaOutline),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.pause_title),
          style = MaterialTheme.typography.headlineMedium,
          color = ArenaTextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))

        // 1. Resume
        Button(
          onClick = onResume,
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("resume_button"),
          shape = RoundedCornerShape(18.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = stringResource(R.string.resume_game), style = MaterialTheme.typography.titleMedium)
        }

        // 2. Restart (if allowed in this match type)
        if (canRestart) {
          OutlinedButton(
            onClick = onRestart,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("restart_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = ArenaTextPrimary,
            ),
          ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.restart_game), style = MaterialTheme.typography.labelLarge)
          }
        }

        // 3. Settings (hosts Sound, Board Theme & Rules inside dialog)
        OutlinedButton(
          onClick = { showSettingsDialog = true },
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("pause_settings_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ArenaOutline),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Icon(imageVector = Icons.Rounded.Settings, contentDescription = null, tint = GoldAccent)
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = "Settings", style = MaterialTheme.typography.labelLarge)
        }

        // 4. Exit
        OutlinedButton(
          onClick = onExitToMenu,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("exit_menu_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, RedPalette.primary.copy(alpha = 0.5f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RedPalette.primary.copy(alpha = 0.14f),
            contentColor = RedPalette.highlight,
          ),
        ) {
          Icon(imageVector = Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = when {
              isOnlineTournamentMatch -> "Back to Coin Cup"
              isBluetoothTournamentMatch -> "Back to Cup"
              isTournamentMatch -> "Back to Bracket"
              else -> stringResource(R.string.exit_to_menu)
            },
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }

    LudoModalDialog(
      visible = showSettingsDialog,
      onDismissRequest = { showSettingsDialog = false },
      title = {
        Text(text = "Game Settings", style = MaterialTheme.typography.headlineSmall)
      },
      text = {
        Column(
          modifier = Modifier.testTag("pause_settings_dialog"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onToggleMute,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("pause_mute_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = ArenaTextPrimary,
            ),
          ) {
            Icon(
              imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = null,
              tint = if (isMuted) ArenaTextSecondary else GoldAccent,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(if (isMuted) R.string.sound_off else R.string.sound_on),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          if (onOpenBoardThemes != null) {
            OutlinedButton(
              onClick = {
                showSettingsDialog = false
                onOpenBoardThemes()
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("pause_board_themes_button"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, ArenaOutline),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = ArenaTextPrimary,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, tint = GoldAccent)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Board Theme: ${boardSkinTitle(activeBoardThemeId)}",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }

          OutlinedButton(
            onClick = {
              showSettingsDialog = false
              onOpenRules()
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("pause_rules_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = ArenaTextPrimary,
            ),
          ) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.how_to_play), style = MaterialTheme.typography.labelLarge)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSettingsDialog = false }) {
          Text(text = stringResource(R.string.close), color = GoldAccent)
        }
      },
    )
  }
}

@Composable
fun WinScreenOverlay(
  winningColors: List<PlayerColor>,
  players: List<PlayerConfig>,
  standings: List<PlayerStanding>,
  totalTurns: Int,
  earnedCoins: Int = 0,
  placementCoins: Int = 0,
  firstOpeningCoins: Int = 0,
  firstHomeCoins: Int = 0,
  localPlayerRank: Int = 0,
  isOnlineMatch: Boolean = false,
  isQuickOnlineMatch: Boolean = false,
  isTournamentMatch: Boolean = false,
  isOnlineTournamentMatch: Boolean = false,
  isBluetoothTournamentMatch: Boolean = false,
  hasReplay: Boolean = false,
  promotionAnnouncement: String? = null,
  canRestart: Boolean = true,
  winMultiplierPopupEnabled: Boolean = false,
  winRewardMultiplier: Double = 2.0,
  rewardedAdReady: Boolean = false,
  isAdRestricted: Boolean = false,
  winMultiplierClaimed: Boolean = false,
  isWatchingWinMultiplierAd: Boolean = false,
  onWatchWinMultiplierAd: () -> Unit = {},
  isRematchLoading: Boolean = false,
  rematchRoomCode: String = "",
  onQuickRematch: (() -> Unit)? = null,
  onWatchReplay: (() -> Unit)? = null,
  onPlayAgain: () -> Unit,
  onBackToMenu: () -> Unit,
  matchDurationSec: Int = 0,
  isFastSpeed: Boolean = false,
  capturesByPlayer: Map<PlayerColor, Int> = emptyMap(),
) {
  val primaryWinnerColor = winningColors.firstOrNull() ?: PlayerColor.RED
  val winnerPlayers = players.filter { it.color in winningColors }
  val pal = primaryWinnerColor.palette()

  val headlineText = if (winnerPlayers.size > 1) {
    val teamNum = winnerPlayers.first().teamId + 1
    "Team $teamNum Wins!"
  } else {
    "${winnerPlayers.firstOrNull()?.name ?: primaryWinnerColor.displayName} Wins!"
  }

  val subtitleText = if (winnerPlayers.size > 1) {
    "${winnerPlayers.joinToString(" & ") { it.name }} finished in $totalTurns turns"
  } else {
    "Finished in $totalTurns turns"
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ArenaBackgroundDeep.copy(alpha = 0.86f))
      .testTag("win_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    ConfettiOverlayCanvas(modifier = Modifier.fillMaxSize())

    Card(
      modifier = Modifier
        .padding(20.dp)
        .fillMaxWidth()
        .widthIn(max = 460.dp),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(2.dp, GoldAccent),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(pal.primary)
            .border(3.dp, GoldAccent, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = "Winner trophy",
            tint = GoldAccent,
            modifier = Modifier.size(40.dp),
          )
        }

        Text(
          text = headlineText,
          style = MaterialTheme.typography.headlineLarge,
          color = GoldAccent,
        )
        Text(
          text = subtitleText,
          style = MaterialTheme.typography.bodyMedium,
          color = ArenaTextSecondary,
        )

        val topKo = MatchStatsAnalytics.topCapturer(capturesByPlayer)
        if (matchDurationSec > 0 || topKo != null || isFastSpeed) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("win_match_pace_stats"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (matchDurationSec > 0) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
                modifier = Modifier.weight(1f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = MatchStatsAnalytics.formatMatchDuration(matchDurationSec),
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Text(
                    text = "Match Time",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
              }
            }
            if (topKo != null) {
              val koName = players.firstOrNull { it.color == topKo.first }?.name ?: topKo.first.displayName
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
                modifier = Modifier.weight(1f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "${topKo.second} KO",
                    style = MaterialTheme.typography.labelLarge,
                    color = MintSuccess,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Text(
                    text = koName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            if (isFastSpeed) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = GoldAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                modifier = Modifier.weight(0.8f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "2×",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Text(
                    text = "Speed",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
              }
            }
          }
        }

        if (!promotionAnnouncement.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = pal.primary.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
          ) {
            Text(
              text = promotionAnnouncement,
              style = MaterialTheme.typography.labelMedium,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }

        if (isQuickOnlineMatch || isOnlineTournamentMatch) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (earnedCoins > 0) GoldAccent.copy(alpha = 0.16f) else ArenaSurfaceElevated,
            border = BorderStroke(
              width = 1.dp,
              color = if (earnedCoins > 0) GoldAccent else ArenaOutline,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("win_coins_reward"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MonetizationOn,
                  contentDescription = null,
                  tint = if (earnedCoins > 0) GoldAccent else ArenaTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = when {
                    earnedCoins > 0 -> "+$earnedCoins Coins Earned"
                    isOnlineTournamentMatch -> "Coin Cup Duel Settled • Check Bracket for Prize Pool"
                    else -> "Random Match complete • Place #1-#3 for Coins"
                  },
                  style = MaterialTheme.typography.labelLarge,
                  color = if (earnedCoins > 0 || isOnlineTournamentMatch) GoldAccent else ArenaTextSecondary,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (isQuickOnlineMatch && earnedCoins > 0) {
                val parts = buildList {
                  if (placementCoins > 0) add("#${localPlayerRank.coerceAtLeast(1)} Place: +$placementCoins")
                  if (firstOpeningCoins > 0) add("1st Opening: +$firstOpeningCoins")
                  if (firstHomeCoins > 0) add("1st Home: +$firstHomeCoins")
                }
                if (parts.isNotEmpty()) {
                  Text(
                    text = parts.joinToString("  •  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextPrimary,
                  )
                }
              }
            }
          }
        }

        val showWinnerMultiplierChoices = isQuickOnlineMatch && localPlayerRank == 1 && earnedCoins > 0
        if (showWinnerMultiplierChoices) {
          val normalizedMult = AdPlacementConfig.normalizeMultiplier(winRewardMultiplier)
          val extraBonusCoins = kotlin.math.round(earnedCoins * (normalizedMult - 1.0)).toInt().coerceAtLeast(1)
          val boostedTotal = earnedCoins + extraBonusCoins
          val multLabel = if (normalizedMult == 1.5) "1.5×" else "2×"

          if (winMultiplierClaimed) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MintSuccess.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.7f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("win_multiplier_claimed_badge"),
            ) {
              Text(
                text = "Verified Bonus Credited! +$extraBonusCoins Extra Coins ($multLabel Total)",
                style = MaterialTheme.typography.labelMedium,
                color = MintSuccess,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          } else {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("win_multiplier_card"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (winMultiplierPopupEnabled && rewardedAdReady && !isAdRestricted) {
                Button(
                  onClick = onWatchWinMultiplierAd,
                  enabled = !isWatchingWinMultiplierAd,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("win_multiplier_ad_button"),
                  shape = RoundedCornerShape(16.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MintSuccess,
                    contentColor = Color(0xFF06210E),
                  ),
                ) {
                  if (isWatchingWinMultiplierAd) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      color = Color(0xFF06210E),
                      strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Verifying Ad Bonus…",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                    )
                  } else {
                    Text(
                      text = "Watch Ad for $multLabel (+$extraBonusCoins Bonus → $boostedTotal Coins)",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.ExtraBold,
                    )
                  }
                }
              }

              OutlinedButton(
                onClick = onBackToMenu,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("win_collect_normal_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = GoldAccent,
                ),
              ) {
                Text(
                  text = "Collect $earnedCoins Coins (1×)",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          standings.forEach { entry ->
            val entryPal = entry.player.color.palette()
            val isWinner = entry.player.color in winningColors
            val rankPayout = if (isQuickOnlineMatch) {
              com.example.data.MatchRewardCalculator.placementCoins(entry.rank, isQuickOnline = true)
            } else {
              0
            }
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = if (isWinner) entryPal.primary.copy(alpha = 0.2f) else ArenaSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = if (isWinner) GoldAccent.copy(alpha = 0.6f) else ArenaOutline,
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
                ) {
                  Text(
                    text = "#${entry.rank}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isWinner) GoldAccent else ArenaTextSecondary,
                    fontWeight = FontWeight.Bold,
                  )
                  Box(
                    modifier = Modifier
                      .size(14.dp)
                      .clip(CircleShape)
                      .background(entryPal.primary),
                  )
                  Text(
                    text = entry.player.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaTextPrimary,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (isQuickOnlineMatch) {
                    Text(
                      text = "+$rankPayout",
                      style = MaterialTheme.typography.labelMedium,
                      color = if (rankPayout > 0) GoldAccent else ArenaTextSecondary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = "${entry.finishedCount}/${entry.totalTokens} Home  •  ${entry.capturesMade} KO",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArenaTextSecondary,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (canRestart) {
          Button(
            onClick = onPlayAgain,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("play_again_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isFastSpeed) "Rematch (Same Rules • 2×)" else "Rematch (Same Rules)",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        } else if (isOnlineMatch && !isOnlineTournamentMatch && onQuickRematch != null) {
          Button(
            onClick = onQuickRematch,
            enabled = !isRematchLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("win_rematch_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MintSuccess,
              contentColor = Color(0xFF06210E),
            ),
          ) {
            if (isRematchLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color(0xFF06210E),
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = "Opening Rematch…", style = MaterialTheme.typography.titleMedium)
            } else {
              Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (rematchRoomCode.isNotBlank()) "Join Rematch ($rematchRoomCode)" else "Quick Rematch",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        } else if (isTournamentMatch || isOnlineTournamentMatch || isBluetoothTournamentMatch) {
          Button(
            onClick = onBackToMenu,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("win_back_menu_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = when {
                isOnlineTournamentMatch -> "Continue Coin Cup"
                isBluetoothTournamentMatch -> "Continue Bluetooth Cup"
                else -> "Continue Bracket"
              },
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }

        if (hasReplay && onWatchReplay != null) {
          OutlinedButton(
            onClick = onWatchReplay,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("win_watch_replay_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = GoldAccent,
            ),
          ) {
            Icon(imageVector = Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Watch Match Replay", style = MaterialTheme.typography.labelLarge)
          }
        }

        if ((!isTournamentMatch && !isOnlineTournamentMatch && !isBluetoothTournamentMatch) || canRestart) {
          OutlinedButton(
            onClick = onBackToMenu,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("win_back_menu_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = ArenaTextPrimary,
            ),
          ) {
            Text(
              text = when {
                isOnlineTournamentMatch -> "Back to Coin Cup"
                isBluetoothTournamentMatch -> "Back to Cup"
                isTournamentMatch -> "Back to Bracket"
                else -> stringResource(R.string.back_to_menu)
              },
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

private data class ConfettiParticle(
  val xFraction: Float,
  val yStart: Float,
  val speed: Float,
  val swayPhase: Float,
  val sizeDp: Float,
  val rotationSpeed: Float,
  val color: Color,
  val shapeType: Int,
)

private data class FireworkBurst(
  val xFraction: Float,
  val yFraction: Float,
  val cycleOffsetSec: Float,
  val color: Color,
)

@Composable
private fun ConfettiOverlayCanvas(modifier: Modifier = Modifier) {
  val paletteColors = remember {
    listOf(
      RedPalette.primary,
      GreenPalette.primary,
      YellowPalette.primary,
      BluePalette.primary,
      PurplePalette.primary,
      CyanPalette.primary,
      OrangePalette.primary,
      PinkPalette.primary,
      GoldAccent,
      MintSuccess,
    )
  }

  val particles = remember {
    val rng = Random(42)
    List(110) {
      ConfettiParticle(
        xFraction = rng.nextFloat(),
        yStart = -rng.nextFloat() * 1.25f,
        speed = 0.20f + rng.nextFloat() * 0.30f,
        swayPhase = rng.nextFloat() * 6.28f,
        sizeDp = 6f + rng.nextFloat() * 9f,
        rotationSpeed = (rng.nextFloat() - 0.5f) * 380f,
        color = paletteColors[it % paletteColors.size],
        shapeType = it % 5,
      )
    }
  }

  val fireworks = remember {
    listOf(
      FireworkBurst(xFraction = 0.18f, yFraction = 0.16f, cycleOffsetSec = 0.0f, color = GoldAccent),
      FireworkBurst(xFraction = 0.82f, yFraction = 0.19f, cycleOffsetSec = 0.9f, color = MintSuccess),
      FireworkBurst(xFraction = 0.50f, yFraction = 0.11f, cycleOffsetSec = 1.8f, color = CyanPalette.primary),
    )
  }

  var elapsedNanos by remember { mutableLongStateOf(0L) }
  LaunchedEffect(Unit) {
    val startNanos = withFrameNanos { it }
    while (true) {
      withFrameNanos { now ->
        elapsedNanos = now - startNanos
      }
    }
  }

  val elapsedSec = elapsedNanos / 1_000_000_000f

  Canvas(modifier = modifier) {
    // Periodic celebratory firework bursts behind the trophy card
    val cycleSec = 2.7f
    fireworks.forEach { fw ->
      val localT = ((elapsedSec + fw.cycleOffsetSec) % cycleSec) / 1.35f
      if (localT in 0f..1f) {
        val cx = fw.xFraction * size.width
        val cy = fw.yFraction * size.height
        val maxR = size.minDimension * 0.22f
        val eased = 1f - (1f - localT) * (1f - localT)
        val alpha = (1f - localT).coerceIn(0f, 1f) * 0.72f
        drawCircle(
          color = fw.color.copy(alpha = alpha * 0.35f),
          radius = maxR * eased,
          center = Offset(cx, cy),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = (3.5f * density) * (1f - localT * 0.5f)),
        )
        val sparkCount = 12
        for (i in 0 until sparkCount) {
          val rad = (2.0 * kotlin.math.PI * i / sparkCount)
          val dist = maxR * eased * (0.78f + (i % 2) * 0.22f)
          val sx = cx + kotlin.math.cos(rad).toFloat() * dist
          val sy = cy + kotlin.math.sin(rad).toFloat() * dist + localT * localT * 18f * density
          drawCircle(
            color = (if (i % 2 == 0) fw.color else Color.White).copy(alpha = alpha),
            radius = (3.2f * density) * (1f - localT * 0.45f),
            center = Offset(sx, sy),
          )
        }
      }
    }

    // Lush tumbling victory confetti ribbons, circles & diamonds
    particles.forEach { p ->
      val yCycle = (p.yStart + elapsedSec * p.speed) % 1.30f
      val yPos = (if (yCycle < -0.1f) yCycle + 1.30f else yCycle) * size.height
      val sway = sin(elapsedSec * 2.5f + p.swayPhase) * 32f
      val xPos = p.xFraction * size.width + sway
      val px = p.sizeDp * density

      when (p.shapeType) {
        0 -> {
          drawCircle(
            color = p.color.copy(alpha = 0.90f),
            radius = px * 0.42f,
            center = Offset(xPos, yPos),
          )
        }
        1 -> {
          rotate(degrees = elapsedSec * p.rotationSpeed, pivot = Offset(xPos, yPos)) {
            drawRect(
              color = p.color.copy(alpha = 0.92f),
              topLeft = Offset(xPos - px * 0.36f, yPos - px * 0.36f),
              size = Size(px * 0.72f, px * 0.72f),
            )
          }
        }
        else -> {
          rotate(degrees = elapsedSec * p.rotationSpeed, pivot = Offset(xPos, yPos)) {
            drawRect(
              color = p.color.copy(alpha = 0.92f),
              topLeft = Offset(xPos - px * 0.56f, yPos - px * 0.24f),
              size = Size(px * 1.12f, px * 0.48f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun RulesDialog(
  visible: Boolean,
  rules: LudoRules,
  playerCount: Int,
  onDismiss: () -> Unit,
) {
  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (rules.isClassicPreset) "Match Rules (Classic)" else "Match Rules (Custom)",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 380.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val tokenLabel = if (rules.tokensPerPlayer == 1) "1 token" else "${rules.tokensPerPlayer} tokens"
        val leaveRule = when {
          rules.needOneOrSixToLeaveHome -> "Roll a 1 or 6 to move a token out of home ($tokenLabel per player)."
          rules.needSixToLeaveHome -> "Roll a 6 to move a token out of home ($tokenLabel per player)."
          else -> "Any dice roll moves a token out of home ($tokenLabel per player)."
        }
        RuleLine("Starting", leaveRule)

        val captureText = when (rules.captureMode) {
          CaptureMode.DISABLED -> "Capturing is disabled — tokens share squares peacefully."
          CaptureMode.NORMAL -> {
            val need6 = if (rules.needSixToCapture) "Requires rolling a 6 to capture. " else ""
            val effect = "Captured tokens ${rules.capturePenalty.label.lowercase()}. "
            val safe = if (rules.safeStarSquares) "Star & start squares are safe." else "No safe star squares."
            "$need6$effect$safe"
          }
          CaptureMode.FORCED -> {
            val need6 = if (rules.needSixToCapture) "Requires a 6 to capture. " else ""
            val effect = "Captured tokens ${rules.capturePenalty.label.lowercase()}. "
            val safe = if (rules.safeStarSquares) "Star & start squares are safe." else "No safe star squares."
            "Forced capture: if a capture is possible, you must take it. $need6$effect$safe"
          }
        }
        RuleLine("Capturing", captureText)

        val bonusList = buildList {
          if (rules.extraTurnOnSix) add("rolling a 6")
          if (rules.extraTurnOnCapture) add("capturing")
          if (rules.extraTurnOnCenter) add("reaching the center")
        }
        val bonusDesc = if (bonusList.isEmpty()) "No bonus rolls." else "Bonus roll on ${bonusList.joinToString(", ")}."
        RuleLine(
          "Dice (${rules.diceCount} ${if (rules.diceCount == 1) "Die" else "Dice"})",
          "$bonusDesc Three 6s in a row: ${rules.threeSixesPenalty.label}.",
        )

        val moveNotes = buildList {
          if (rules.blockingEnabled) add("2 same-color tokens block opponents")
          add(if (rules.exactRollToCenter) "exact roll needed for center" else "overshoot allowed to enter center")
          if (!rules.mustMoveIfAvailable) add("optional move (Skip allowed)")
          if (rules.stackedTokensMoveTogether) add("stacked own tokens move together")
        }
        RuleLine("Movement", moveNotes.joinToString("; ").replaceFirstChar { it.uppercase() } + ".")

        val winDesc = if (rules.teamMode && LudoRules.isTeamModeSupported(playerCount)) {
          "2 vs 2 Team Mode: partners win when both finish all tokens."
        } else {
          rules.winCondition.label + "."
        }
        val timerDesc = if (rules.turnTimerSeconds > 0) " Turn timer: ${rules.turnTimerSeconds}s (auto-moves on timeout)." else ""
        RuleLine("Winning & Extras", "$winDesc$timerDesc")
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.close), color = GoldAccent)
      }
    },
  )
}

@Composable
private fun RuleLine(title: String, body: String) {
  Column {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      color = GoldAccent,
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = ArenaTextSecondary,
    )
  }
}
