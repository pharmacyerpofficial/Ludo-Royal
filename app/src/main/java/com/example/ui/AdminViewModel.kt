package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdPlacementConfig
import com.example.data.AdPlacementRepository
import com.example.data.AdminAdAnalyticsRow
import com.example.data.AdminAuditLogEntry
import com.example.data.AdminOverviewSnapshot
import com.example.data.AdminPlayerDetail
import com.example.data.AdminTelemetrySnapshot
import com.example.data.ArchivedSeasonRanking
import com.example.data.ArchivedSeasonSummary
import com.example.data.BackendApiClient
import com.example.data.CoCSeasonConfig
import com.example.data.LiveOpsBannerConfig
import com.example.data.LiveOpsRepository
import com.example.data.ModerationAndAdminRepository
import com.example.data.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
  val overview: UiState<AdminOverviewSnapshot> = UiState.Loading,
  val adConfig: AdPlacementConfig = AdPlacementConfig(),
  val searchQuery: String = "",
  val showOpenReportsOnly: Boolean = true,
  val isActionBusy: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
  val selectedPlayerDetail: AdminPlayerDetail? = null,
  val isLoadingPlayerDetail: Boolean = false,
  val adAnalyticsRows: List<AdminAdAnalyticsRow> = emptyList(),
  val adSortBy: String = "most_ads",
  val adFilterBy: String = "all",
  val seasonConfig: CoCSeasonConfig = CoCSeasonConfig(),
  val archivedSeasons: List<ArchivedSeasonSummary> = emptyList(),
  val selectedSeasonRankings: List<ArchivedSeasonRanking> = emptyList(),
  val auditLogs: List<AdminAuditLogEntry> = emptyList(),
  val liveOpsBanner: LiveOpsBannerConfig = LiveOpsBannerConfig(),
  val telemetrySnapshot: AdminTelemetrySnapshot? = null,
  val isTelemetryLoading: Boolean = false,
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ModerationAndAdminRepository(application.applicationContext)
  private val adPlacementRepository = AdPlacementRepository(application.applicationContext)
  private val liveOpsRepository = LiveOpsRepository(application.applicationContext)
  private val backendApiClient = BackendApiClient()

  private val _uiState = MutableStateFlow(AdminUiState())
  val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

  fun refreshOverview() {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          overview = if (it.overview is UiState.Success) it.overview else UiState.Loading,
          errorMessage = null,
        )
      }
      val verifyResult = repository.verifyBackendAdminAccess()
      val isVerified = verifyResult.getOrElse { err ->
        _uiState.update {
          it.copy(
            overview = UiState.Error(err.localizedMessage ?: "Backend admin verification failed."),
            isActionBusy = false,
          )
        }
        return@launch
      }
      if (!isVerified) {
        _uiState.update {
          it.copy(
            overview = UiState.Error("Admin access is restricted to backend-verified operator accounts."),
            isActionBusy = false,
          )
        }
        return@launch
      }
      val loadedAds = adPlacementRepository.loadAdPlacementConfig().getOrElse { _uiState.value.adConfig }
      val loadedSeasonCfg = repository.loadCoCSeasonConfig().getOrElse { _uiState.value.seasonConfig }
      val loadedArchives = repository.loadArchivedSeasons().getOrElse { _uiState.value.archivedSeasons }
      val loadedAuditLogs = repository.loadAdminAuditLogs().getOrElse { _uiState.value.auditLogs }
      val cur = _uiState.value
      val loadedAnalytics = repository.loadAdAnalytics(cur.adSortBy, cur.adFilterBy)
        .getOrElse { cur.adAnalyticsRows }
      val loadedBanner = runCatching {
        liveOpsRepository.observeAnnouncementBanner().firstOrNull()
      }.getOrNull() ?: cur.liveOpsBanner
      val loadedTelemetry = if (backendApiClient.isConfigured()) {
        backendApiClient.fetchAdminTelemetry().getOrElse { cur.telemetrySnapshot }
      } else {
        cur.telemetrySnapshot
      }

      val result = repository.loadAdminOverview()
      result.onSuccess { snapshot ->
        _uiState.update {
          it.copy(
            overview = UiState.Success(snapshot),
            adConfig = loadedAds,
            seasonConfig = loadedSeasonCfg,
            archivedSeasons = loadedArchives,
            auditLogs = loadedAuditLogs,
            adAnalyticsRows = loadedAnalytics,
            liveOpsBanner = loadedBanner,
            telemetrySnapshot = loadedTelemetry,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            overview = UiState.Error(err.localizedMessage ?: "Failed to load admin overview."),
          )
        }
      }
    }
  }

  fun openPlayerDetails(targetUid: String) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoadingPlayerDetail = true,
          selectedPlayerDetail = it.selectedPlayerDetail?.takeIf { d -> d.uid == targetUid },
          errorMessage = null,
        )
      }
      repository.loadPlayerDetails(targetUid).onSuccess { detail ->
        _uiState.update {
          it.copy(
            isLoadingPlayerDetail = false,
            selectedPlayerDetail = detail,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isLoadingPlayerDetail = false,
            errorMessage = err.localizedMessage ?: "Failed to load player details.",
          )
        }
      }
    }
  }

  fun closePlayerDetails() {
    _uiState.update { it.copy(selectedPlayerDetail = null, isLoadingPlayerDetail = false) }
  }

  fun adjustPlayerTrophies(targetUid: String, delta: Int, reason: String) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      repository.adjustPlayerTrophies(targetUid, delta, reason).onSuccess { nextTrophies ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = "Updated trophies to $nextTrophies.",
          )
        }
        openPlayerDetails(targetUid)
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to adjust trophies.",
          )
        }
      }
    }
  }

  fun setPlayerAdRestriction(
    targetUid: String,
    active: Boolean,
    startAtMs: Long,
    endAtMs: Long,
    reason: String,
  ) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      repository.setPlayerAdRestriction(targetUid, active, startAtMs, endAtMs, reason).onSuccess {
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = if (active) "Temporary ad restriction applied." else "Ad availability restored.",
          )
        }
        openPlayerDetails(targetUid)
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to update ad restriction.",
          )
        }
      }
    }
  }

  fun setAdAnalyticsSortAndFilter(sortBy: String, filterBy: String) {
    _uiState.update { it.copy(adSortBy = sortBy, adFilterBy = filterBy) }
    viewModelScope.launch {
      repository.loadAdAnalytics(sortBy, filterBy).onSuccess { rows ->
        _uiState.update { it.copy(adAnalyticsRows = rows) }
      }
    }
  }

  fun saveCoCSeasonConfig(config: CoCSeasonConfig) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      repository.saveCoCSeasonConfig(config).onSuccess { saved ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            seasonConfig = saved,
            statusMessage = "Seasonal configuration saved.",
          )
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to save season configuration.",
          )
        }
      }
    }
  }

  fun runSeasonRollover(endedSeasonKey: String, nextSeasonKey: String, reason: String) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      repository.runSeasonRollover(endedSeasonKey, nextSeasonKey, reason).onSuccess { summary ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = "Season ${summary.seasonKey} settled! Ranked ${summary.playerCount} players.",
          )
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Season settlement failed.",
          )
        }
      }
    }
  }

  fun loadSeasonRankings(seasonKey: String) {
    viewModelScope.launch {
      repository.loadSeasonRankings(seasonKey).onSuccess { list ->
        _uiState.update { it.copy(selectedSeasonRankings = list) }
      }
    }
  }

  fun saveLiveOpsBanner(banner: LiveOpsBannerConfig) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      backendApiClient.updateLiveOpsBanner(banner).onSuccess { saved ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            liveOpsBanner = saved,
            statusMessage = if (saved.enabled) "LiveOps banner published." else "LiveOps banner disabled.",
          )
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to update announcement banner.",
          )
        }
      }
    }
  }

  fun sendLiveOpsNotification(
    scope: String,
    targetUid: String,
    title: String,
    body: String,
    category: String,
  ) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      backendApiClient.sendLiveOpsNotification(
        scope = scope,
        targetUid = targetUid,
        title = title,
        body = body,
        category = category,
      ).onSuccess {
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = if (scope == "targeted") {
              "Targeted inbox notification sent to $targetUid."
            } else {
              "Global inbox notification broadcasted."
            },
          )
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to send notification.",
          )
        }
      }
    }
  }

  fun saveAdPlacementConfig(config: AdPlacementConfig) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      val res = adPlacementRepository.saveAdPlacementConfig(config)
      res.onSuccess { saved ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            adConfig = saved,
            statusMessage = "Ad placement settings saved and synced live.",
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to save ad placement settings.",
          )
        }
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query.take(40)) }
  }

  fun setShowOpenReportsOnly(openOnly: Boolean) {
    _uiState.update { it.copy(showOpenReportsOnly = openOnly) }
  }

  fun clearMessages() {
    _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
  }

  fun grantCoins(targetUid: String, targetName: String, amount: Int, note: String) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      val result = repository.adminGrantCoins(targetUid = targetUid, amount = amount, note = note)
      result.onSuccess { newBalance ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = "Updated $targetName's balance to $newBalance Coins.",
          )
        }
        if (_uiState.value.selectedPlayerDetail?.uid == targetUid) {
          openPlayerDetails(targetUid)
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to update player Coins.",
          )
        }
      }
    }
  }

  fun setPlayerBlocked(targetUid: String, targetName: String, blocked: Boolean, reason: String) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      val result = repository.adminSetPlayerBlocked(
        targetUid = targetUid,
        blocked = blocked,
        reason = reason,
      )
      result.onSuccess {
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = if (blocked) "$targetName has been blocked from online play." else "$targetName has been unblocked.",
          )
        }
        if (_uiState.value.selectedPlayerDetail?.uid == targetUid) {
          openPlayerDetails(targetUid)
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to update player restriction.",
          )
        }
      }
    }
  }

  fun deletePlayer(targetUid: String, targetName: String, reason: String = "Deleted by admin") {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      val result = repository.adminDeletePlayer(
        targetUid = targetUid,
        reason = reason,
      )
      result.onSuccess {
        _uiState.update {
          it.copy(
            isActionBusy = false,
            selectedPlayerDetail = if (it.selectedPlayerDetail?.uid == targetUid) null else it.selectedPlayerDetail,
            statusMessage = "$targetName has been permanently deleted.",
          )
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to delete player account.",
          )
        }
      }
    }
  }

  fun resolveReport(
    reportId: String,
    status: String,
    alsoBlockUid: String? = null,
    reportedName: String = "",
    blockReason: String = "",
  ) {
    if (_uiState.value.isActionBusy) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true, statusMessage = null, errorMessage = null) }
      if (!alsoBlockUid.isNullOrBlank()) {
        val blockRes = repository.adminSetPlayerBlocked(
          targetUid = alsoBlockUid,
          blocked = true,
          reason = blockReason.ifBlank { "Suspended following player report" },
        )
        if (blockRes.isFailure) {
          _uiState.update {
            it.copy(
              isActionBusy = false,
              errorMessage = blockRes.exceptionOrNull()?.localizedMessage ?: "Failed to block reported player.",
            )
          }
          return@launch
        }
      }
      val res = repository.adminResolveReport(reportId = reportId, status = status)
      res.onSuccess {
        _uiState.update {
          it.copy(
            isActionBusy = false,
            statusMessage = if (!alsoBlockUid.isNullOrBlank()) {
              "Blocked $reportedName and marked report as $status."
            } else {
              "Report marked as $status."
            },
          )
        }
        refreshOverview()
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isActionBusy = false,
            errorMessage = err.localizedMessage ?: "Failed to update report.",
          )
        }
      }
    }
  }

  fun refreshTelemetry() {
    if (_uiState.value.isTelemetryLoading) return
    viewModelScope.launch {
      _uiState.update { it.copy(isTelemetryLoading = true, errorMessage = null) }
      backendApiClient.fetchAdminTelemetry().onSuccess { snap ->
        _uiState.update {
          it.copy(
            isTelemetryLoading = false,
            telemetrySnapshot = snap,
            statusMessage = if (snap.firestoreOk) {
              "Backend probe healthy (${snap.probeLatencyMs}ms)."
            } else {
              "Backend probe reported a Firestore issue."
            },
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isTelemetryLoading = false,
            errorMessage = err.localizedMessage ?: "Failed to run backend health probe.",
          )
        }
      }
    }
  }
}
