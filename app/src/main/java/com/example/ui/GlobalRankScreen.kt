package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutFromGoogle
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LudoStats
import com.example.data.ReportReason
import com.example.data.SeasonSystem
import com.example.data.UiState
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun GlobalRankTabContent(
  currentUser: FirebaseUser?,
  stats: LudoStats,
  modifier: Modifier = Modifier,
  onReportPlayer: (reportedUid: String, reportedName: String, reason: ReportReason, details: String, onResult: (Result<String>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
) {
  if (currentUser == null) {
    GlobalRankSignInCard(
      stats = stats,
      modifier = modifier,
    )
  } else {
    val uid = currentUser.uid
    key(uid) {
      val rankViewModel: GlobalRankViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            GlobalRankViewModel(
              repository = LeaderboardRepository(db),
              currentUserId = uid,
            )
          }
        },
      )

      AuthenticatedGlobalRankContent(
        currentUser = currentUser,
        stats = stats,
        rankViewModel = rankViewModel,
        modifier = modifier,
        onReportPlayer = onReportPlayer,
      )
    }
  }
}

@Composable
private fun GlobalRankSignInCard(
  stats: LudoStats,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  val league = stats.leagueProgress
  val pal = league.currentTier.family.palette()

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.5.dp, pal.rim.copy(alpha = 0.7f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(pal.primary.copy(alpha = 0.16f), Color.Transparent),
            ),
          )
          .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        LeagueShieldBadge(
          family = league.currentTier.family,
          division = league.currentTier.division,
          size = 76.dp,
        )

        Text(
          text = stringResource(R.string.global_rank_title),
          style = MaterialTheme.typography.headlineSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.ExtraBold,
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = pal.deep.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, pal.rim.copy(alpha = 0.65f)),
        ) {
          Text(
            text = "${league.currentTier.title}  •  ${league.trophies} Trophies",
            style = MaterialTheme.typography.labelLarge,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }

        Text(
          text = stringResource(R.string.global_rank_sign_in_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = ArenaTextSecondary,
        )

        if (authError != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = RedPalette.primary.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, RedPalette.highlight.copy(alpha = 0.5f)),
          ) {
            Text(
              text = authError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = RedPalette.highlight,
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            )
          }
        }

        Button(
          onClick = {
            authError = null
            isSigningIn = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isSigningIn = false
              },
              onAuthError = { msg ->
                isSigningIn = false
                authError = msg
              },
              scope = scope,
              onAuthCancelled = {
                isSigningIn = false
              },
            )
          },
          enabled = !isSigningIn,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("global_rank_google_signin_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          if (isSigningIn) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color(0xFF231900),
              strokeWidth = 2.5.dp,
            )
          } else {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Login,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.sign_in_with_google),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AuthenticatedGlobalRankContent(
  currentUser: FirebaseUser,
  stats: LudoStats,
  rankViewModel: GlobalRankViewModel,
  modifier: Modifier = Modifier,
  onReportPlayer: (reportedUid: String, reportedName: String, reason: ReportReason, details: String, onResult: (Result<String>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val leaderboardState by rankViewModel.leaderboardState.collectAsStateWithLifecycle()
  val syncStatus by rankViewModel.syncStatus.collectAsStateWithLifecycle()
  val sortMode by rankViewModel.sortMode.collectAsStateWithLifecycle()
  var reportTarget by remember { mutableStateOf<LeaderboardEntry?>(null) }
  var isSubmittingReport by remember { mutableStateOf(false) }
  var reportError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(
    currentUser.uid,
    stats.quickOnlinePlayed,
    stats.quickOnlineWins,
    stats.quickOnlinePodiums,
    stats.quickOnlineCaptures,
    stats.quickOnlineBestStreak,
    stats.seasonKey,
    stats.seasonCarryoverTrophies,
    stats.profileName,
    stats.avatarId,
  ) {
    rankViewModel.syncStats(
      stats = stats,
      googleFallbackName = currentUser.displayName,
    )
  }

  val entries = (leaderboardState as? UiState.Success)?.data.orEmpty()
  val myIndex = entries.indexOfFirst { it.userId == currentUser.uid }
  val myRankLabel = if (myIndex >= 0) "#${myIndex + 1}" else "—"
  val myLeague = stats.leagueProgress
  val pal = myLeague.currentTier.family.palette()

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Monthly UTC Season Banner
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("global_rank_season_banner"),
      shape = RoundedCornerShape(16.dp),
      color = ArenaSurfaceElevated,
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Column {
            Text(
              text = SeasonSystem.seasonDisplayTitle(),
              style = MaterialTheme.typography.labelLarge,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Monthly Trophy Reset • Coins & Career Wins stay safe",
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = ArenaSurface,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
        ) {
          Text(
            text = "${SeasonSystem.daysRemainingInSeason()}d left",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Player's Current Global Standing Banner
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("global_rank_my_standing_card"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.5.dp, pal.rim.copy(alpha = 0.78f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              colors = listOf(pal.primary.copy(alpha = 0.22f), Color.Transparent),
            ),
          )
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          LeagueShieldBadge(
            family = myLeague.currentTier.family,
            division = myLeague.currentTier.division,
            size = 62.dp,
          )

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "YOUR GLOBAL RANK",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = stats.profileName,
              style = MaterialTheme.typography.titleLarge,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val myWinRate = if (stats.quickOnlinePlayed > 0) {
              ((stats.quickOnlineWins * 100f) / stats.quickOnlinePlayed).toInt().coerceIn(0, 100)
            } else {
              0
            }
            Text(
              text = "${myLeague.currentTier.title} • ${myLeague.trophies} Trophies • ${stats.quickOnlineWins}W ($myWinRate%)",
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextSecondary,
            )
            stats.equippedBadge?.let { badge ->
              Spacer(modifier = Modifier.height(4.dp))
              ProfileBadgeChip(badge = badge)
            }
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = pal.deep.copy(alpha = 0.85f),
            border = BorderStroke(1.5.dp, GoldAccent),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = myRankLabel,
                style = MaterialTheme.typography.titleLarge,
                color = GoldAccent,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "WORLD",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextSecondary,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              rankViewModel.syncStats(
                stats = stats,
                googleFallbackName = currentUser.displayName,
              )
            },
            enabled = syncStatus !is RankSyncStatus.Syncing,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("global_rank_sync_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = GoldAccent,
            ),
          ) {
            if (syncStatus is RankSyncStatus.Syncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = GoldAccent,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = if (syncStatus is RankSyncStatus.Synced) Icons.Rounded.CloudDone else Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.global_rank_sync),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          OutlinedButton(
            onClick = {
              signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
              )
            },
            modifier = Modifier
              .height(48.dp)
              .testTag("global_rank_signout_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = ArenaTextSecondary,
            ),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = stringResource(R.string.global_rank_sign_out),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.global_rank_sign_out),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        if (syncStatus is RankSyncStatus.Failed) {
          Text(
            text = (syncStatus as RankSyncStatus.Failed).message,
            style = MaterialTheme.typography.bodySmall,
            color = RedPalette.highlight,
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Public,
        contentDescription = null,
        tint = GoldAccent,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = "Global Leaderboard",
        style = MaterialTheme.typography.titleMedium,
        color = GoldAccent,
        fontWeight = FontWeight.Bold,
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .testTag("global_rank_sort_row"),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LeaderboardSortMode.entries.forEach { mode ->
        val selected = sortMode == mode
        FilterChip(
          selected = selected,
          onClick = { rankViewModel.setSortMode(mode) },
          label = {
            Text(
              text = mode.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          },
          modifier = Modifier.testTag("global_rank_sort_${mode.name.lowercase()}"),
          colors = FilterChipDefaults.filterChipColors(
            containerColor = ArenaSurface,
            labelColor = ArenaTextSecondary,
            selectedContainerColor = GoldAccent,
            selectedLabelColor = Color(0xFF231900),
          ),
          border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = ArenaOutline,
            selectedBorderColor = GoldAccent,
          ),
        )
      }
    }

    when (val state = leaderboardState) {
      is UiState.Loading -> {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(24.dp),
              color = GoldAccent,
              strokeWidth = 2.5.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Loading global rankings…",
              style = MaterialTheme.typography.bodyMedium,
              color = ArenaTextSecondary,
            )
          }
        }
      }

      is UiState.Error -> {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.dp, RedPalette.highlight.copy(alpha = 0.6f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Unable to load Global Rank",
              style = MaterialTheme.typography.titleSmall,
              color = RedPalette.highlight,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextSecondary,
            )
          }
        }
      }

      is UiState.Success -> {
        if (state.data.isEmpty()) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Leaderboard,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(28.dp),
              )
              Text(
                text = stringResource(R.string.global_rank_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextSecondary,
              )
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.data.forEachIndexed { idx, entry ->
              val isSelf = entry.userId == currentUser.uid
              GlobalRankRowCard(
                rank = idx + 1,
                entry = entry,
                isCurrentUser = isSelf,
                onReportClick = if (isSelf) {
                  null
                } else {
                  {
                    reportError = null
                    reportTarget = entry
                  }
                },
              )
            }
          }
        }
      }
    }
  }

  reportTarget?.let { target ->
    ReportPlayerDialog(
      visible = true,
      targetName = target.displayName,
      isBusy = isSubmittingReport,
      errorMessage = reportError,
      onSubmit = { reason, details ->
        isSubmittingReport = true
        reportError = null
        onReportPlayer(target.userId, target.displayName, reason, details) { res ->
          isSubmittingReport = false
          res.onSuccess {
            reportTarget = null
          }.onFailure { err ->
            reportError = err.localizedMessage ?: "Failed to submit report."
          }
        }
      },
      onDismiss = {
        if (!isSubmittingReport) {
          reportTarget = null
          reportError = null
        }
      },
    )
  }
}

@Composable
private fun GlobalRankRowCard(
  rank: Int,
  entry: LeaderboardEntry,
  isCurrentUser: Boolean,
  onReportClick: (() -> Unit)? = null,
) {
  val rankAccent = when (rank) {
    1 -> GoldAccent
    2 -> Color(0xFFD6E2F0)
    3 -> Color(0xFFD78852)
    else -> ArenaTextSecondary
  }
  val family = entry.resolvedLeagueFamily()
  val leaguePal = family.palette()
  val (avatarIcon, avatarColor) = AVATAR_ICONS[entry.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("global_rank_row_$rank"),
    shape = RoundedCornerShape(18.dp),
    color = if (isCurrentUser) leaguePal.primary.copy(alpha = 0.22f) else ArenaSurface,
    border = BorderStroke(
      width = if (isCurrentUser || rank <= 3) 1.5.dp else 1.dp,
      color = when {
        isCurrentUser -> GoldAccent
        rank <= 3 -> rankAccent.copy(alpha = 0.65f)
        else -> ArenaOutline
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Rank badge (#1, #2, #3...)
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(
            if (rank <= 3) rankAccent.copy(alpha = 0.18f) else ArenaSurfaceElevated,
          )
          .border(1.dp, rankAccent.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#$rank",
          style = MaterialTheme.typography.labelLarge,
          color = rankAccent,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      // Chosen emblem avatar
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(avatarPal.primary)
          .border(1.5.dp, if (isCurrentUser) GoldAccent else ArenaOutline, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = avatarIcon,
          contentDescription = null,
          tint = avatarPal.onPrimary,
          modifier = Modifier.size(20.dp),
        )
      }

      // Name + League & wins
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = entry.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isCurrentUser) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = GoldAccent,
            ) {
              Text(
                text = "YOU",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF231900),
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              )
            }
          }
        }
        Text(
          text = "${entry.leagueTitle} • ${entry.wins} Wins • ${entry.winRatePercent}% Win Rate",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // League crest + trophy score
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        LeagueShieldBadge(
          family = family,
          division = entry.leagueTitle.substringAfterLast(' ', "").takeIf {
            it in setOf("I", "II", "III")
          }.orEmpty(),
          size = 30.dp,
        )
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = "Trophies",
              tint = GoldAccent,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${entry.trophies}",
              style = MaterialTheme.typography.labelMedium,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        if (onReportClick != null) {
          IconButton(
            onClick = onReportClick,
            modifier = Modifier
              .size(48.dp)
              .testTag("report_player_${entry.userId}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Flag,
              contentDescription = "Report ${entry.displayName}",
              tint = ArenaTextSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
