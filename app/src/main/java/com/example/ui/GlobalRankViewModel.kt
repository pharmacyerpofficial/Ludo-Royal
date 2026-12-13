package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LudoStats
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RankSyncStatus {
  data object Idle : RankSyncStatus
  data object Syncing : RankSyncStatus
  data object Synced : RankSyncStatus
  data class Failed(val message: String) : RankSyncStatus
}

class GlobalRankViewModel(
  private val repository: LeaderboardRepository,
  private val currentUserId: String,
) : ViewModel() {

  val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
    repository.observeGlobalLeaderboard()
      .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        if (BuildConfig.DEBUG) {
          Log.w(TAG, "Error observing global leaderboard", rootError)
        }
        emit(UiState.Error(rootError.message ?: "Failed to load global rank"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _syncStatus = MutableStateFlow<RankSyncStatus>(RankSyncStatus.Idle)
  val syncStatus: StateFlow<RankSyncStatus> = _syncStatus.asStateFlow()

  fun syncStats(stats: LudoStats, googleFallbackName: String? = null) {
    viewModelScope.launch {
      _syncStatus.value = RankSyncStatus.Syncing
      val result = repository.syncPlayerStats(
        currentUserId = currentUserId,
        stats = stats,
        googleFallbackName = googleFallbackName,
      )
      _syncStatus.value = result.fold(
        onSuccess = { RankSyncStatus.Synced },
        onFailure = { error ->
          RankSyncStatus.Failed(error.localizedMessage ?: "Failed to sync rank")
        },
      )
    }
  }

  private companion object {
    const val TAG = "GlobalRankVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
