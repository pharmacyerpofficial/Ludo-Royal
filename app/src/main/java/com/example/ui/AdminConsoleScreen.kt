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

private enum class AdminSubTab {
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

@Composable
private fun AdminMetricsSection(stats: AdminDashboardStats) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = ArenaSurfaceElevated,
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = SeasonSystem.seasonDisplayTitle(stats.currentSeasonKey),
            style = MaterialTheme.typography.titleSmall,
            color = GoldAccent,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = "Monthly UTC rank & trophy rollover active",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = ArenaSurface,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "${SeasonSystem.daysRemainingInSeason()}d left",
            style = MaterialTheme.typography.labelMedium,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AdminKpiCard(
        icon = Icons.Rounded.Groups,
        title = "Players Online",
        value = "${stats.onlineNowCount}",
        subtitle = "${stats.totalPlayers} total • ${stats.blockedPlayersCount} blocked",
        accent = MintSuccess,
        modifier = Modifier.weight(1f),
      )
      AdminKpiCard(
        icon = Icons.Rounded.Schedule,
        title = "Avg Playtime",
        value = SeasonSystem.formatPlayTimeDuration(stats.avgPlayTimeSecondsPerPlayer),
        subtitle = "Session avg ${SeasonSystem.formatPlayTimeDuration(stats.avgSessionSeconds)}",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AdminKpiCard(
        icon = Icons.Rounded.Public,
        title = "Online Matches",
        value = "${stats.totalOnlineMatches}",
        subtitle = "${stats.liveRoomsNow} live rooms now",
        accent = BluePalette.highlight,
        modifier = Modifier.weight(1f),
      )
      AdminKpiCard(
        icon = Icons.Rounded.EmojiEvents,
        title = "Tournaments",
        value = "${stats.totalTournaments}",
        subtitle = "${stats.activeTournamentMatchesNow} cup matches live",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun AdminKpiCard(
  icon: ImageVector,
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AdminPlayerCard(
  rank: Int,
  player: AdminPlayerSummary,
  isBusy: Boolean,
  isSelf: Boolean = false,
  onOpenDetails: () -> Unit,
  onGiveCoins: () -> Unit,
  onToggleBlock: () -> Unit,
  onDelete: () -> Unit,
) {
  val (avatarIcon, avatarColor) = AVATAR_ICONS[player.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenDetails)
      .testTag("admin_player_card_${player.uid}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (player.blocked) RedPalette.primary.copy(alpha = 0.14f) else ArenaSurface,
    ),
    border = BorderStroke(
      width = 1.dp,
      color = when {
        player.blocked -> RedPalette.highlight
        player.isOnlineRecentlyActive -> MintSuccess.copy(alpha = 0.7f)
        else -> ArenaOutline
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(avatarPal.primary)
            .border(1.5.dp, if (player.isOnlineRecentlyActive) MintSuccess else ArenaOutline, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = avatarIcon,
            contentDescription = null,
            tint = avatarPal.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "#$rank ${player.displayName}",
              style = MaterialTheme.typography.titleSmall,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (player.isOnlineRecentlyActive) {
              StatusPill(text = "ONLINE", bg = MintSuccess.copy(alpha = 0.2f), fg = MintSuccess)
            }
            if (player.blocked) {
              StatusPill(text = "BLOCKED", bg = RedPalette.primary.copy(alpha = 0.28f), fg = RedPalette.highlight)
            }
          }
          Text(
            text = "${player.leagueTitle} • ${player.trophies} Trophies • ${player.coins} Coins • Value ${player.playerValueScore}",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
          )
          Text(
            text = "Playtime: ${SeasonSystem.formatPlayTimeDuration(player.totalPlayTimeSeconds)} (${player.sessionsPlayed} sessions) • Ads: ${player.totalAdsWatched}",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
          Text(
            text = "Online: ${player.onlineWins}W/${player.onlineGamesPlayed}P • All: ${player.gamesWon}W/${player.gamesPlayed}P • ID ${player.uid.take(8)}",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
          if (player.adRestrictedNow) {
            Text(
              text = "Ad Watch Paused: ${player.adRestrictionReason.ifBlank { "Active cooldown" }}",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
            )
          }
          if (player.blocked && player.blockedReason.isNotBlank()) {
            Text(
              text = "Reason: ${player.blockedReason}",
              style = MaterialTheme.typography.labelSmall,
              color = RedPalette.highlight,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedButton(
          onClick = onOpenDetails,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_player_details_${player.uid}"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = GoldAccent,
          ),
        ) {
          Text(text = "Details", fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onGiveCoins,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_give_coins_${player.uid}"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = "Coins", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
          onClick = onToggleBlock,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_block_toggle_${player.uid}"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(
            1.dp,
            if (player.blocked) MintSuccess else RedPalette.highlight.copy(alpha = 0.8f),
          ),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = if (player.blocked) MintSuccess else RedPalette.highlight,
          ),
        ) {
          Icon(
            imageVector = if (player.blocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (player.blocked) "Unblock" else "Block",
            fontWeight = FontWeight.Bold,
          )
        }

        if (!isSelf) {
          IconButton(
            onClick = onDelete,
            enabled = !isBusy,
            modifier = Modifier
              .size(48.dp)
              .testTag("admin_delete_player_${player.uid}"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = RedPalette.primary.copy(alpha = 0.22f),
              contentColor = RedPalette.highlight,
            ),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteForever,
              contentDescription = "Delete ${player.displayName}",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminReportCard(
  report: PlayerReport,
  isBusy: Boolean,
  onBlockAndResolve: () -> Unit,
  onMarkActionTaken: () -> Unit,
  onDismiss: () -> Unit,
) {
  val reasonLabel = ReportReason.fromCode(report.reason).label
  val isOpen = report.status == "open"
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_report_card_${report.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, if (isOpen) RedPalette.highlight.copy(alpha = 0.7f) else ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Flag,
            contentDescription = null,
            tint = if (isOpen) RedPalette.highlight else ArenaTextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Reported: ${report.reportedName}",
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusPill(
          text = report.status.uppercase(),
          bg = if (isOpen) RedPalette.primary.copy(alpha = 0.25f) else ArenaSurfaceElevated,
          fg = if (isOpen) RedPalette.highlight else ArenaTextSecondary,
        )
      }

      Text(
        text = "Reason: $reasonLabel",
        style = MaterialTheme.typography.labelMedium,
        color = GoldAccent,
        fontWeight = FontWeight.SemiBold,
      )
      if (report.details.isNotBlank()) {
        Text(
          text = "\"${report.details}\"",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextPrimary,
        )
      }
      Text(
        text = "By ${report.reporterName} • Source: ${report.sourceContext} • Target ID ${report.reportedUid.take(8)}",
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )

      if (isOpen || report.status == "reviewed") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Button(
            onClick = onBlockAndResolve,
            enabled = !isBusy,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = RedPalette.primary,
              contentColor = Color.White,
            ),
          ) {
            Text("Block Player", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onMarkActionTaken,
            enabled = !isBusy,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MintSuccess),
          ) {
            Text("Resolved", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onDismiss,
            enabled = !isBusy,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaTextSecondary),
          ) {
            Text("Dismiss", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminTournamentCard(tournament: AdminTournamentSummary) {
  val statusUpper = tournament.status.uppercase()
  val (pillBg, pillFg, borderAccent) = when (tournament.status) {
    "playing" -> Triple(MintSuccess.copy(alpha = 0.22f), MintSuccess, MintSuccess.copy(alpha = 0.7f))
    "waiting" -> Triple(GoldAccent.copy(alpha = 0.22f), GoldAccent, GoldAccent.copy(alpha = 0.65f))
    "finished" -> Triple(BluePalette.primary.copy(alpha = 0.22f), BluePalette.highlight, ArenaOutline)
    else -> Triple(RedPalette.primary.copy(alpha = 0.22f), RedPalette.highlight, RedPalette.highlight.copy(alpha = 0.6f))
  }
  val totalRoundsSafe = tournament.totalRounds.coerceAtLeast(1)
  val roundProgress = when (tournament.status) {
    "finished" -> 1f
    "playing" -> (tournament.currentRound.toFloat() / totalRoundsSafe.toFloat()).coerceIn(0.08f, 1f)
    else -> 0f
  }
  val scheduleMode = if (tournament.simultaneousMatches) "Simultaneous" else "Sequential"

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_tournament_card_${tournament.tourneyId}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, borderAccent),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = tournament.title,
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusPill(text = statusUpper, bg = pillBg, fg = pillFg)
      }

      Text(
        text = "Host: ${tournament.hostName} • ${tournament.podSize}P Pods • $scheduleMode • ID ${tournament.tourneyId}",
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )

      Text(
        text = "Players ${tournament.participantCount}/${tournament.bracketSize} • Entry ${tournament.entryFee} • Host Fee ${tournament.hostFeeCoins} • Pot ${tournament.totalPotCoins} Coins",
        style = MaterialTheme.typography.labelSmall,
        color = GoldAccent,
        fontWeight = FontWeight.SemiBold,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = when (tournament.status) {
            "playing" -> "Round ${tournament.currentRound}/$totalRoundsSafe • ${tournament.activeMatchCount} live • ${tournament.completedMatchCount} done"
            "finished" -> "Completed • $totalRoundsSafe/$totalRoundsSafe rounds (${tournament.completedMatchCount} matches)"
            "cancelled" -> "Cancelled & refunded"
            else -> "Waiting for ${tournament.bracketSize - tournament.participantCount} more players"
          },
          style = MaterialTheme.typography.labelSmall,
          color = if (tournament.status == "playing") MintSuccess else ArenaTextSecondary,
        )
      }

      LinearProgressIndicator(
        progress = { roundProgress },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = if (tournament.status == "playing") MintSuccess else GoldAccent,
        trackColor = ArenaSurfaceElevated,
        strokeCap = StrokeCap.Round,
      )
    }
  }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = bg,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.ExtraBold,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun AdminEmptyCard(text: String) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.SportsEsports,
        contentDescription = null,
        tint = GoldAccent,
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = ArenaTextSecondary,
      )
    }
  }
}

@Composable
private fun AdminCoinGrantDialog(
  player: AdminPlayerSummary,
  isBusy: Boolean,
  onConfirm: (amount: Int, note: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var amountText by remember(player.uid) { mutableStateOf("500") }
  var noteText by remember(player.uid) { mutableStateOf("Admin reward") }
  val parsedAmount = amountText.trim().toIntOrNull()

  LudoModalDialog(
    visible = true,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Text(
        text = "Give Coins to ${player.displayName}",
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Current Balance: ${player.coins} Coins",
          style = MaterialTheme.typography.bodySmall,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(100, 500, 1000, -100).forEach { preset ->
            OutlinedButton(
              onClick = { amountText = preset.toString() },
              modifier = Modifier
                .weight(1f)
                .height(42.dp),
              contentPadding = PaddingValues(horizontal = 4.dp),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
            ) {
              Text(
                text = if (preset > 0) "+$preset" else "$preset",
                style = MaterialTheme.typography.labelSmall,
                color = if (preset > 0) GoldAccent else RedPalette.highlight,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(7) },
          label = { Text("Coin adjustment (-100,000 to +100,000)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldAccent,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_coin_amount_input"),
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it.take(48) },
          label = { Text("Ledger Note") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldAccent,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = parsedAmount ?: 0
          if (amt != 0) onConfirm(amt, noteText)
        },
        enabled = !isBusy && parsedAmount != null && parsedAmount != 0 && parsedAmount in -100_000..100_000,
        modifier = Modifier
          .height(48.dp)
          .testTag("admin_confirm_coin_grant"),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = Color(0xFF231900),
        ),
      ) {
        Text("Apply", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel", color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
private fun AdminBlockConfirmDialog(
  player: AdminPlayerSummary,
  isBusy: Boolean,
  onConfirm: (reason: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val willBlock = !player.blocked
  var reasonText by remember(player.uid) {
    mutableStateOf(
      if (willBlock) "Fair-play policy violation" else "",
    )
  }

  LudoModalDialog(
    visible = true,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = if (willBlock) RedPalette.highlight else MintSuccess,
        )
        Text(
          text = if (willBlock) "Block ${player.displayName}?" else "Unblock ${player.displayName}?",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (willBlock) {
            "Blocked players are prevented by Firestore security rules from joining or creating online rooms, Coin Cups, and submitting reports."
          } else {
            "Restores full online multiplayer and Coin Cup access for ${player.displayName}."
          },
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        if (willBlock) {
          OutlinedTextField(
            value = reasonText,
            onValueChange = { reasonText = it.take(160) },
            label = { Text("Suspension Reason") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = GoldAccent,
              unfocusedBorderColor = ArenaOutline,
              focusedTextColor = ArenaTextPrimary,
              unfocusedTextColor = ArenaTextPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_block_reason_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(reasonText) },
        enabled = !isBusy,
        modifier = Modifier
          .height(48.dp)
          .testTag("admin_confirm_block_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (willBlock) RedPalette.primary else MintSuccess,
          contentColor = Color.White,
        ),
      ) {
        Text(if (willBlock) "Block Player" else "Unblock Player", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel", color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
private fun AdminDeleteConfirmDialog(
  player: AdminPlayerSummary,
  isBusy: Boolean,
  onConfirm: (reason: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var reasonText by remember(player.uid) { mutableStateOf("Deleted by admin") }

  LudoModalDialog(
    visible = true,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteForever,
          contentDescription = null,
          tint = RedPalette.highlight,
        )
        Text(
          text = "Delete ${player.displayName}?",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "This permanently removes their profile, leaderboard entry, friends, and backend account data. This action cannot be undone.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        OutlinedTextField(
          value = reasonText,
          onValueChange = { reasonText = it.take(160) },
          label = { Text("Deletion Reason") },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RedPalette.highlight,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_delete_reason_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(reasonText) },
        enabled = !isBusy,
        modifier = Modifier
          .height(48.dp)
          .testTag("admin_confirm_delete_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = RedPalette.primary,
          contentColor = Color.White,
        ),
      ) {
        Text("Delete Forever", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel", color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
private fun AdminAdsManagementCard(
  initialConfig: AdPlacementConfig,
  isBusy: Boolean,
  onSaveConfig: (AdPlacementConfig) -> Unit,
) {
  var draft by remember(initialConfig) { mutableStateOf(initialConfig) }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_ads_management_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Campaign,
          contentDescription = null,
          tint = GoldAccent,
        )
        Column {
          Text(
            text = "AdMob Ad Placement Slots",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Control where ads appear and update live Ad Unit IDs",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }
      }

      AdminAdSwitchRow(
        title = "Master Ads Enabled",
        subtitle = "Global kill-switch for all popup & rewarded ad opportunities",
        checked = draft.adsEnabled,
        onCheckedChange = { draft = draft.copy(adsEnabled = it) },
        testTag = "admin_ad_toggle_master",
      )
      HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
      AdminAdSwitchRow(
        title = "Rewarded Video (+25 Coins)",
        subtitle = "Shown in Shop ONLY when a video ad is loaded & player not restricted",
        checked = draft.rewardedCoinsEnabled,
        onCheckedChange = { draft = draft.copy(rewardedCoinsEnabled = it) },
        testTag = "admin_ad_toggle_rewarded",
      )
      AdminAdSwitchRow(
        title = "Back-Navigation & Post-Match Interstitial",
        subtitle = "Shows loaded interstitial when navigating back (never interrupts active online matches)",
        checked = draft.backNavInterstitialEnabled,
        onCheckedChange = {
          draft = draft.copy(backNavInterstitialEnabled = it, postMatchInterstitialEnabled = it)
        },
        testTag = "admin_ad_toggle_interstitial",
      )
      AdminAdSwitchRow(
        title = "Online Win Reward Multiplier Popup",
        subtitle = "Winner chooses 1× skip or watches SSV ad for 2× / 1.5× Coins",
        checked = draft.winMultiplierPopupEnabled,
        onCheckedChange = { draft = draft.copy(winMultiplierPopupEnabled = it) },
        testTag = "admin_ad_toggle_win_multiplier",
      )
      AdminAdSwitchRow(
        title = "Offline Comeback Bonus Roll",
        subtitle = "Optional rewarded second-chance roll in offline vs-Bot matches only",
        checked = draft.offlineComebackEnabled,
        onCheckedChange = { draft = draft.copy(offlineComebackEnabled = it) },
        testTag = "admin_ad_toggle_offline_comeback",
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Win Multiplier:",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextPrimary,
          modifier = Modifier.weight(1f),
        )
        listOf(1.5, 2.0).forEach { mult ->
          val selected = draft.winRewardMultiplier == mult
          FilterChip(
            selected = selected,
            onClick = { draft = draft.copy(winRewardMultiplier = mult) },
            label = { Text(if (mult == 1.5) "1.5×" else "2×", fontWeight = FontWeight.Bold) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = GoldAccent,
              selectedLabelColor = Color(0xFF231900),
            ),
          )
        }
      }

      HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))

      OutlinedTextField(
        value = draft.rewardedAdUnitId,
        onValueChange = { draft = draft.copy(rewardedAdUnitId = it.take(80)) },
        label = { Text("Rewarded Ad Unit ID") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = GoldAccent,
          unfocusedBorderColor = ArenaOutline,
          focusedTextColor = ArenaTextPrimary,
          unfocusedTextColor = ArenaTextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = draft.interstitialAdUnitId,
        onValueChange = { draft = draft.copy(interstitialAdUnitId = it.take(80)) },
        label = { Text("Interstitial Ad Unit ID") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = GoldAccent,
          unfocusedBorderColor = ArenaOutline,
          focusedTextColor = ArenaTextPrimary,
          unfocusedTextColor = ArenaTextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            draft = draft.copy(
              rewardedAdUnitId = AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
              interstitialAdUnitId = AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID,
            )
          },
          enabled = !isBusy,
          modifier = Modifier.height(48.dp),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ArenaOutline),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaTextSecondary),
        ) {
          Text("Test IDs", fontWeight = FontWeight.SemiBold)
        }
        Button(
          onClick = { onSaveConfig(draft) },
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_save_ads_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Text("Save Ad Settings", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun AdminAdSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color(0xFF231900),
        checkedTrackColor = GoldAccent,
      ),
    )
  }
}

