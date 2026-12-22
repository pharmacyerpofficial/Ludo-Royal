package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.example.data.LudoLeagueSystem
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
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldInk
import com.example.ui.theme.GoldInkDeep
import com.example.ui.theme.LilitaOneFontFamily
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.ToyboxButton
import com.example.ui.theme.ToyboxCandyGreen
import com.example.ui.theme.ToyboxCandyGreenLip
import com.example.ui.theme.ToyboxPuffyLip
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxSunnyGold
import com.example.ui.theme.ToyboxSunnyGoldLip
import com.example.ui.theme.ToyboxVanillaCream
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
          color = GoldContainer,
          border = BorderStroke(1.5.dp, pal.primary.copy(alpha = 0.75f)),
        ) {
          Text(
            text = "${league.currentTier.title}  •  ${league.trophies} Trophies",
            style = MaterialTheme.typography.labelLarge,
            color = GoldInkDeep,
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

  // Auto-sync is already handled once at the MainActivity root to avoid redundant Firestore writes.
  val entries = (leaderboardState as? UiState.Success)?.data.orEmpty()
  val myIndex = entries.indexOfFirst { it.userId == currentUser.uid || it.id == currentUser.uid }
  val myEntry = entries.getOrNull(myIndex)
  val myRankLabel = if (myIndex >= 0) "#${myIndex + 1}" else "—"
  val authoritativeTrophies = myEntry?.trophies?.coerceAtLeast(0) ?: stats.serverTrophies
  val myLeague = remember(stats, authoritativeTrophies) {
    LudoLeagueSystem.evaluate(stats.copy(serverTrophies = authoritativeTrophies))
  }
  val effectiveName = when {
    !myEntry?.displayName.isNullOrBlank() && myEntry!!.displayName != "Player 1" -> myEntry.displayName
    stats.profileName.isNotBlank() && stats.profileName != "Player 1" -> stats.profileName
    !currentUser.displayName.isNullOrBlank() -> currentUser.displayName!!.trim()
    else -> stats.profileName.ifBlank { "Player 1" }
  }
  val effectivePlayed = maxOf(stats.quickOnlinePlayed, myEntry?.gamesPlayed ?: 0)
  val effectiveWins = maxOf(stats.quickOnlineWins, myEntry?.wins ?: 0)
  val myWinRate = if (effectivePlayed > 0) {
    ((effectiveWins * 100f) / effectivePlayed).toInt().coerceIn(0, 100)
  } else {
    0
  }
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
      shape = RoundedCornerShape(18.dp),
      color = ToyboxPuffyWhite,
      shadowElevation = 2.dp,
      border = BorderStroke(2.dp, ToyboxSunnyGold.copy(alpha = 0.8f)),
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
            tint = GoldInk,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = SeasonSystem.seasonDisplayTitle(),
              style = MaterialTheme.typography.labelLarge,
              color = GoldInk,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = "Monthly Trophy Reset • Coins & Career Wins stay safe",
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = GoldContainer,
          border = BorderStroke(1.5.dp, ToyboxSunnyGold),
        ) {
          Text(
            text = "${SeasonSystem.daysRemainingInSeason()}d left",
            style = MaterialTheme.typography.labelSmall,
            color = GoldInkDeep,
            fontWeight = FontWeight.ExtraBold,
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
      colors = CardDefaults.cardColors(containerColor = ToyboxPuffyWhite),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      border = BorderStroke(3.dp, pal.primary),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(pal.highlight.copy(alpha = 0.65f), ToyboxVanillaCream),
            ),
          )
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          LeagueShieldBadge(
            family = myLeague.currentTier.family,
            division = myLeague.currentTier.division,
            size = 64.dp,
          )

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "YOUR GLOBAL RANK",
              style = MaterialTheme.typography.labelSmall,
              color = GoldInk,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = effectiveName,
              style = MaterialTheme.typography.titleLarge,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${myLeague.currentTier.title} • ${myLeague.trophies} Trophies • ${effectiveWins}W ($myWinRate%)",
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextSecondary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            stats.equippedBadge?.let { badge ->
              Spacer(modifier = Modifier.height(4.dp))
              ProfileBadgeChip(badge = badge)
            }
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = pal.deep,
            border = BorderStroke(2.dp, ToyboxSunnyGold),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = myRankLabel,
                fontFamily = LilitaOneFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "WORLD",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFEF08A),
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ToyboxButton(
            onClick = {
              rankViewModel.syncStats(
                stats = stats,
                googleFallbackName = currentUser.displayName,
              )
            },
            enabled = syncStatus !is RankSyncStatus.Syncing,
            faceColor = ToyboxCandyGreen,
            lipColor = ToyboxCandyGreenLip,
            borderColor = Color.White,
            contentColor = Color.White,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("global_rank_sync_button"),
          ) {
            if (syncStatus is RankSyncStatus.Syncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = if (syncStatus is RankSyncStatus.Synced) Icons.Rounded.CloudDone else Icons.Rounded.Refresh,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.global_rank_sync),
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
            )
          }

          ToyboxButton(
            onClick = {
              signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
              )
            },
            faceColor = ToyboxPuffyWhite,
            lipColor = ToyboxPuffyLip,
            borderColor = Color(0xFFCBD5E1),
            contentColor = ArenaTextPrimary,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = Modifier.testTag("global_rank_signout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = stringResource(R.string.global_rank_sign_out),
              tint = ArenaTextPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.global_rank_sign_out),
              style = MaterialTheme.typography.labelLarge,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }

        if (syncStatus is RankSyncStatus.Failed) {
          Text(
            text = (syncStatus as RankSyncStatus.Failed).message,
            style = MaterialTheme.typography.bodySmall,
            color = RedPalette.deep,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = ToyboxPuffyWhite,
      border = BorderStroke(2.dp, ToyboxSunnyGold.copy(alpha = 0.8f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Public,
          contentDescription = null,
          tint = GoldInk,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Global Leaderboard",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.ExtraBold,
        )
      }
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
            containerColor = ToyboxPuffyWhite,
            labelColor = ArenaTextPrimary,
            selectedContainerColor = ToyboxSunnyGold,
            selectedLabelColor = Color.White,
          ),
          border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color(0xFFCBD5E1),
            selectedBorderColor = ToyboxSunnyGoldLip,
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
    1 -> GoldInk
    2 -> Color(0xFF475569)
    3 -> Color(0xFF9A3412)
    else -> ArenaTextSecondary
  }
  val rankBg = when (rank) {
    1 -> GoldContainer
    2 -> Color(0xFFF1F5F9)
    3 -> Color(0xFFFFEDD5)
    else -> ArenaSurfaceElevated
  }
  val family = entry.resolvedLeagueFamily()
  val (avatarIcon, avatarColor) = AVATAR_ICONS[entry.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("global_rank_row_$rank"),
    shape = RoundedCornerShape(18.dp),
    color = if (isCurrentUser) Color(0xFFFFFBEB) else ToyboxPuffyWhite,
    shadowElevation = if (isCurrentUser || rank <= 3) 3.dp else 1.dp,
    border = BorderStroke(
      width = if (isCurrentUser) 2.5.dp else if (rank <= 3) 1.5.dp else 1.dp,
      color = when {
        isCurrentUser -> ToyboxSunnyGold
        rank <= 3 -> rankAccent.copy(alpha = 0.65f)
        else -> Color(0xFFE2E8F0)
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Rank badge (#1, #2, #3...)
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(rankBg)
          .border(1.5.dp, rankAccent.copy(alpha = 0.7f), CircleShape),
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
          .size(38.dp)
          .clip(CircleShape)
          .background(avatarPal.primary)
          .border(1.5.dp, if (isCurrentUser) ToyboxSunnyGold else Color.White, CircleShape),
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
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isCurrentUser) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = ToyboxSunnyGold,
            ) {
              Text(
                text = "YOU",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              )
            }
          }
        }
        Text(
          text = "${entry.leagueTitle} • ${entry.wins}W • ${entry.winRatePercent}%",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // League crest + trophy score
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        LeagueShieldBadge(
          family = family,
          division = entry.leagueTitle.substringAfterLast(' ', "").takeIf {
            it in setOf("I", "II", "III")
          }.orEmpty(),
          size = 28.dp,
        )
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = GoldContainer,
          border = BorderStroke(1.dp, ToyboxSunnyGold.copy(alpha = 0.7f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = "Trophies",
              tint = GoldInk,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${entry.trophies}",
              style = MaterialTheme.typography.labelMedium,
              color = GoldInkDeep,
              fontWeight = FontWeight.ExtraBold,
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
