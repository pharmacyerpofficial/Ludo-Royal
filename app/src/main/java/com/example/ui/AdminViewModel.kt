package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdPlacementConfig
import com.example.data.AdPlacementRepository
import com.example.data.AdminOverviewSnapshot
import com.example.data.ModerationAndAdminRepository
import com.example.data.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ModerationAndAdminRepository(application.applicationContext)
  private val adPlacementRepository = AdPlacementRepository(application.applicationContext)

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
      val result = repository.loadAdminOverview()
      result.onSuccess { snapshot ->
        _uiState.update {
          it.copy(
            overview = UiState.Success(snapshot),
            adConfig = loadedAds,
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
}
