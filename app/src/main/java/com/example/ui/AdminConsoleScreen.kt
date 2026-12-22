package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AdPlacementConfig
import com.example.data.AdminDashboardStats
import com.example.data.AdminPlayerSummary
import com.example.data.AdminTournamentSummary
import com.example.data.PlayerReport
import com.example.data.ReportReason
import com.example.data.SeasonSystem
import com.example.data.UiState
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import com.google.firebase.auth.FirebaseUser

internal enum class AdminSubTab {
  PLAYERS,
  AD_ANALYTICS,
  SEASON,
  LIVEOPS,
  TOURNAMENTS,
  REPORTS,
  ADS,
}

@Composable
fun AdminConsoleScreen(
  currentUser: FirebaseUser?,
  isBackendAdminVerified: Boolean,
  boardThemeId: String,
  onBack: () -> Unit,
  adminViewModel: AdminViewModel = viewModel(),
) {
  val uiState by adminViewModel.uiState.collectAsStateWithLifecycle()
  var activeSubTab by remember { mutableIntStateOf(AdminSubTab.PLAYERS.ordinal) }
  var coinTarget by remember { mutableStateOf<AdminPlayerSummary?>(null) }
  var blockTarget by remember { mutableStateOf<AdminPlayerSummary?>(null) }
  var deleteTarget by remember { mutableStateOf<AdminPlayerSummary?>(null) }

  BackHandler {
    when {
      coinTarget != null -> coinTarget = null
      blockTarget != null -> blockTarget = null
      deleteTarget != null -> deleteTarget = null
      uiState.selectedPlayerDetail != null -> adminViewModel.closePlayerDetails()
      else -> onBack()
    }
  }

  val isVerifiedAdmin = isBackendAdminVerified

  LaunchedEffect(currentUser?.uid, isVerifiedAdmin) {
    if (isVerifiedAdmin) {
      adminViewModel.refreshOverview()
    }
  }

  LudoColorfulBackground(
    modifier = Modifier
      .fillMaxSize()
      .testTag("admin_console_screen"),
    contentModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
    boardThemeId = boardThemeId,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header bar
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
                .testTag("admin_back_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = ArenaTextPrimary,
              ),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to profile",
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AdminPanelSettings,
                  contentDescription = null,
                  tint = GoldAccent,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "Admin Console",
                  style = MaterialTheme.typography.titleLarge,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = currentUser?.email ?: "Operator Only",
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (isVerifiedAdmin) {
            IconButton(
              onClick = adminViewModel::refreshOverview,
              modifier = Modifier
                .size(48.dp)
                .testTag("admin_refresh_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = GoldAccent,
              ),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh admin metrics",
              )
            }
          }
        }

        if (!isVerifiedAdmin) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.5.dp, RedPalette.highlight),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Restricted Access",
                style = MaterialTheme.typography.titleMedium,
                color = RedPalette.highlight,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Only the verified operator account can access live player metrics, Coin grants, and moderation controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextSecondary,
              )
              Button(
                onClick = onBack,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GoldAccent,
                  contentColor = Color(0xFF231900),
                ),
              ) {
                Text("Return to Profile", fontWeight = FontWeight.Bold)
              }
            }
          }
          return@Column
        }

        val bannerMsg = uiState.errorMessage ?: uiState.statusMessage
        val bannerIsError = !uiState.errorMessage.isNullOrBlank()
        if (!bannerMsg.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (bannerIsError) RedPalette.primary.copy(alpha = 0.2f) else MintSuccess.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, if (bannerIsError) RedPalette.highlight else MintSuccess),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = bannerMsg,
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextPrimary,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = adminViewModel::clearMessages,
                modifier = Modifier.size(48.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Dismiss message",
                  tint = ArenaTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        when (val overviewState = uiState.overview) {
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
                  text = "Loading live telemetry…",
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
              border = BorderStroke(1.dp, RedPalette.highlight.copy(alpha = 0.7f)),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Unable to Load Admin Overview",
                  style = MaterialTheme.typography.titleMedium,
                  color = RedPalette.highlight,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = overviewState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                )
                Button(
                  onClick = adminViewModel::refreshOverview,
                  modifier = Modifier.height(48.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = Color(0xFF231900),
                  ),
                ) {
                  Text("Retry", fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          is UiState.Success -> {
            val snapshot = overviewState.data
            val filteredPlayers = remember(snapshot.players, uiState.searchQuery) {
              val q = uiState.searchQuery.trim()
              if (q.isEmpty()) {
                snapshot.players
              } else {
                snapshot.players.filter {
                  it.displayName.contains(q, ignoreCase = true) ||
                    it.uid.contains(q, ignoreCase = true) ||
                    it.leagueTitle.contains(q, ignoreCase = true)
                }
              }
            }
            val shownReports = remember(snapshot.reports, uiState.showOpenReportsOnly) {
              if (uiState.showOpenReportsOnly) {
                snapshot.reports.filter { it.status == "open" }
              } else {
                snapshot.reports
              }
            }

            LazyColumn(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
              contentPadding = PaddingValues(bottom = 20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              item(key = "admin_kpi_grid") {
                AdminMetricsSection(stats = snapshot.stats)
              }

              item(key = "admin_tabs_row") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  val playersSelected = activeSubTab == AdminSubTab.PLAYERS.ordinal
                  FilterChip(
                    selected = playersSelected,
                    onClick = { activeSubTab = AdminSubTab.PLAYERS.ordinal },
                    label = {
                      Text(
                        text = "Players (${snapshot.players.size})",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_players"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = GoldAccent,
                      selectedLabelColor = Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = playersSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )

                  val adAnalyticsSelected = activeSubTab == AdminSubTab.AD_ANALYTICS.ordinal
                  FilterChip(
                    selected = adAnalyticsSelected,
                    onClick = { activeSubTab = AdminSubTab.AD_ANALYTICS.ordinal },
                    label = {
                      Text(
                        text = "Ad Analytics",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_ad_analytics"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = GoldAccent,
                      selectedLabelColor = Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = adAnalyticsSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )

                  val seasonSelected = activeSubTab == AdminSubTab.SEASON.ordinal
                  FilterChip(
                    selected = seasonSelected,
                    onClick = { activeSubTab = AdminSubTab.SEASON.ordinal },
                    label = {
                      Text(
                        text = "Season",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_season"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = GoldAccent,
                      selectedLabelColor = Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = seasonSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )

                  val liveOpsSelected = activeSubTab == AdminSubTab.LIVEOPS.ordinal
                  FilterChip(
                    selected = liveOpsSelected,
                    onClick = { activeSubTab = AdminSubTab.LIVEOPS.ordinal },
                    label = {
                      Text(
                        text = "LiveOps",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_liveops"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = GoldAccent,
                      selectedLabelColor = Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = liveOpsSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )

                  val tourneysSelected = activeSubTab == AdminSubTab.TOURNAMENTS.ordinal
                  FilterChip(
                    selected = tourneysSelected,
                    onClick = { activeSubTab = AdminSubTab.TOURNAMENTS.ordinal },
                    label = {
                      Text(
                        text = "Cups (${snapshot.tournaments.size})",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_tournaments"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = GoldAccent,
                      selectedLabelColor = Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = tourneysSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )

                  val reportsSelected = activeSubTab == AdminSubTab.REPORTS.ordinal
                  FilterChip(
                    selected = reportsSelected,
                    onClick = { activeSubTab = AdminSubTab.REPORTS.ordinal },
                    label = {
                      Text(
                        text = "Reports (${snapshot.stats.openReportsCount})",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_reports"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = if (snapshot.stats.openReportsCount > 0) RedPalette.primary else GoldAccent,
                      selectedLabelColor = if (snapshot.stats.openReportsCount > 0) Color.White else Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = reportsSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )

                  val adsSelected = activeSubTab == AdminSubTab.ADS.ordinal
                  FilterChip(
                    selected = adsSelected,
                    onClick = { activeSubTab = AdminSubTab.ADS.ordinal },
                    label = {
                      Text(
                        text = "Ads Config",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("admin_tab_ads"),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = ArenaSurface,
                      labelColor = ArenaTextSecondary,
                      selectedContainerColor = GoldAccent,
                      selectedLabelColor = Color(0xFF231900),
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = adsSelected,
                      borderColor = ArenaOutline,
                      selectedBorderColor = GoldAccent,
                    ),
                  )
                }
              }

              if (activeSubTab == AdminSubTab.PLAYERS.ordinal) {
                item(key = "admin_player_search") {
                  OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = adminViewModel::updateSearchQuery,
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = GoldAccent,
                      )
                    },
                    label = { Text("Search name, rank or UID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = GoldAccent,
                      unfocusedBorderColor = ArenaOutline,
                      focusedTextColor = ArenaTextPrimary,
                      unfocusedTextColor = ArenaTextPrimary,
                      focusedLabelColor = GoldAccent,
                      unfocusedLabelColor = ArenaTextSecondary,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("admin_player_search"),
                  )
                }

                if (filteredPlayers.isEmpty()) {
                  item(key = "admin_players_empty") {
                    AdminEmptyCard(text = "No matching players found.")
                  }
                } else {
                  itemsIndexed(
                    items = filteredPlayers,
                    key = { _, p -> "admin_player_${p.uid}" },
                  ) { index, player ->
                    AdminPlayerCard(
                      rank = index + 1,
                      player = player,
                      isBusy = uiState.isActionBusy,
                      isSelf = player.uid == currentUser?.uid,
                      onOpenDetails = { adminViewModel.openPlayerDetails(player.uid) },
                      onGiveCoins = { coinTarget = player },
                      onToggleBlock = { blockTarget = player },
                      onDelete = { deleteTarget = player },
                    )
                  }
                }
              } else if (activeSubTab == AdminSubTab.AD_ANALYTICS.ordinal) {
                item(key = "admin_ad_analytics_panel") {
                  AdminAdAnalyticsSection(
                    rows = uiState.adAnalyticsRows,
                    sortBy = uiState.adSortBy,
                    filterBy = uiState.adFilterBy,
                    onSelectSortAndFilter = adminViewModel::setAdAnalyticsSortAndFilter,
                    onOpenPlayerDetails = adminViewModel::openPlayerDetails,
                  )
                }
              } else if (activeSubTab == AdminSubTab.SEASON.ordinal) {
                item(key = "admin_coc_season_panel") {
                  AdminCoCSeasonSection(
                    config = uiState.seasonConfig,
                    archivedSeasons = uiState.archivedSeasons,
                    selectedSeasonRankings = uiState.selectedSeasonRankings,
                    auditLogs = uiState.auditLogs,
                    isBusy = uiState.isActionBusy,
                    onSaveConfig = adminViewModel::saveCoCSeasonConfig,
                    onRunSeasonRollover = adminViewModel::runSeasonRollover,
                    onLoadSeasonRankings = adminViewModel::loadSeasonRankings,
                  )
                }
              } else if (activeSubTab == AdminSubTab.LIVEOPS.ordinal) {
                item(key = "admin_telemetry_panel") {
                  AdminTelemetrySection(
                    telemetry = uiState.telemetrySnapshot,
                    isLoading = uiState.isTelemetryLoading,
                    onRunHealthProbe = adminViewModel::refreshTelemetry,
                  )
                }
                item(key = "admin_liveops_panel") {
                  AdminLiveOpsSection(
                    bannerConfig = uiState.liveOpsBanner,
                    players = snapshot.players,
                    isBusy = uiState.isActionBusy,
                    onSaveBanner = adminViewModel::saveLiveOpsBanner,
                    onSendNotification = adminViewModel::sendLiveOpsNotification,
                  )
                }
              } else if (activeSubTab == AdminSubTab.TOURNAMENTS.ordinal) {
                if (snapshot.tournaments.isEmpty()) {
                  item(key = "admin_tournaments_empty") {
                    AdminEmptyCard(text = "No online Coin Cups hosted yet.")
                  }
                } else {
                  itemsIndexed(
                    items = snapshot.tournaments,
                    key = { _, t -> "admin_tourney_${t.tourneyId}" },
                  ) { _, tourney ->
                    AdminTournamentCard(tournament = tourney)
                  }
                }
              } else if (activeSubTab == AdminSubTab.REPORTS.ordinal) {
                item(key = "admin_reports_filter") {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilterChip(
                      selected = uiState.showOpenReportsOnly,
                      onClick = { adminViewModel.setShowOpenReportsOnly(true) },
                      label = { Text("Open (${snapshot.stats.openReportsCount})") },
                      colors = FilterChipDefaults.filterChipColors(
                        containerColor = ArenaSurface,
                        labelColor = ArenaTextSecondary,
                        selectedContainerColor = GoldAccent,
                        selectedLabelColor = Color(0xFF231900),
                      ),
                    )
                    FilterChip(
                      selected = !uiState.showOpenReportsOnly,
                      onClick = { adminViewModel.setShowOpenReportsOnly(false) },
                      label = { Text("All (${snapshot.reports.size})") },
                      colors = FilterChipDefaults.filterChipColors(
                        containerColor = ArenaSurface,
                        labelColor = ArenaTextSecondary,
                        selectedContainerColor = GoldAccent,
                        selectedLabelColor = Color(0xFF231900),
                      ),
                    )
                  }
                }

                if (shownReports.isEmpty()) {
                  item(key = "admin_reports_empty") {
                    AdminEmptyCard(
                      text = if (uiState.showOpenReportsOnly) {
                        "No open player reports right now."
                      } else {
                        "No player reports submitted yet."
                      },
                    )
                  }
                } else {
                  itemsIndexed(
                    items = shownReports,
                    key = { _, r -> "admin_report_${r.id}" },
                  ) { _, report ->
                    AdminReportCard(
                      report = report,
                      isBusy = uiState.isActionBusy,
                      onBlockAndResolve = {
                        adminViewModel.resolveReport(
                          reportId = report.id,
                          status = "action_taken",
                          alsoBlockUid = report.reportedUid,
                          reportedName = report.reportedName,
                          blockReason = "Suspended: ${ReportReason.fromCode(report.reason).label}",
                        )
                      },
                      onMarkActionTaken = {
                        adminViewModel.resolveReport(reportId = report.id, status = "action_taken")
                      },
                      onDismiss = {
                        adminViewModel.resolveReport(reportId = report.id, status = "dismissed")
                      },
                    )
                  }
                }
              } else {
                item(key = "admin_ads_panel") {
                  AdminAdsManagementCard(
                    initialConfig = uiState.adConfig,
                    isBusy = uiState.isActionBusy,
                    onSaveConfig = adminViewModel::saveAdPlacementConfig,
                  )
                }
              }
            }
          }
        }
      }
    }

    if (uiState.selectedPlayerDetail != null || uiState.isLoadingPlayerDetail) {
      val overviewPlayers = (uiState.overview as? UiState.Success)?.data?.players.orEmpty()
      AdminPlayerDetailsDialog(
        detail = uiState.selectedPlayerDetail,
        isLoading = uiState.isLoadingPlayerDetail,
        isBusy = uiState.isActionBusy,
        onAdjustTrophies = adminViewModel::adjustPlayerTrophies,
        onSetAdRestriction = adminViewModel::setPlayerAdRestriction,
        onOpenCoinsGrant = { targetUid ->
          coinTarget = overviewPlayers.firstOrNull { it.uid == targetUid }
            ?: uiState.selectedPlayerDetail?.let { d ->
              AdminPlayerSummary(
                uid = d.uid,
                displayName = d.displayName,
                avatarId = d.avatarId,
                coins = d.coins,
                gamesPlayed = d.gamesPlayed,
                gamesWon = d.gamesWon,
                onlineGamesPlayed = d.onlineGamesPlayed,
                onlineWins = d.onlineWins,
                trophies = d.trophies,
                leagueTitle = d.leagueTitle,
                totalPlayTimeSeconds = d.totalPlayTimeSeconds,
                sessionsPlayed = d.sessionsPlayed,
                avgSessionSeconds = 0L,
                onlineNow = false,
                lastActiveAtMs = 0L,
                isOnlineRecentlyActive = false,
                seasonKey = "",
                blocked = d.blocked,
                blockedReason = d.blockedReason,
                accountStatus = d.accountStatus,
              )
            }
        },
        onToggleBlock = { targetUid ->
          blockTarget = overviewPlayers.firstOrNull { it.uid == targetUid }
        },
        onDeletePlayer = { targetUid ->
          deleteTarget = overviewPlayers.firstOrNull { it.uid == targetUid }
            ?: uiState.selectedPlayerDetail?.let { d ->
              AdminPlayerSummary(
                uid = d.uid,
                displayName = d.displayName,
                avatarId = d.avatarId,
                coins = d.coins,
                gamesPlayed = d.gamesPlayed,
                gamesWon = d.gamesWon,
                onlineGamesPlayed = d.onlineGamesPlayed,
                onlineWins = d.onlineWins,
                trophies = d.trophies,
                leagueTitle = d.leagueTitle,
                totalPlayTimeSeconds = d.totalPlayTimeSeconds,
                sessionsPlayed = d.sessionsPlayed,
                avgSessionSeconds = 0L,
                onlineNow = false,
                lastActiveAtMs = 0L,
                isOnlineRecentlyActive = false,
                seasonKey = "",
                blocked = d.blocked,
                blockedReason = d.blockedReason,
                accountStatus = d.accountStatus,
              )
            }
        },
        isSelf = uiState.selectedPlayerDetail?.uid == currentUser?.uid,
        onDismiss = adminViewModel::closePlayerDetails,
      )
    }

    coinTarget?.let { target ->
      AdminCoinGrantDialog(
        player = target,
        isBusy = uiState.isActionBusy,
        onConfirm = { amount, note ->
          adminViewModel.grantCoins(
            targetUid = target.uid,
            targetName = target.displayName,
            amount = amount,
            note = note,
          )
          coinTarget = null
        },
        onDismiss = { coinTarget = null },
      )
    }

    blockTarget?.let { target ->
      AdminBlockConfirmDialog(
        player = target,
        isBusy = uiState.isActionBusy,
        onConfirm = { reason ->
          adminViewModel.setPlayerBlocked(
            targetUid = target.uid,
            targetName = target.displayName,
            blocked = !target.blocked,
            reason = reason,
          )
          blockTarget = null
        },
        onDismiss = { blockTarget = null },
      )
    }

    deleteTarget?.let { target ->
      AdminDeleteConfirmDialog(
        player = target,
        isBusy = uiState.isActionBusy,
        onConfirm = { reason ->
          adminViewModel.deletePlayer(
            targetUid = target.uid,
            targetName = target.displayName,
            reason = reason,
          )
          deleteTarget = null
        },
        onDismiss = { deleteTarget = null },
      )
    }
  }
}

