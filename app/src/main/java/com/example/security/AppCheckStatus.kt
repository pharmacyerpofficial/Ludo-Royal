package com.example.security

import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

data class AppCheckStatus(
  val initialized: Boolean = false,
  val providerName: String = "Unconfigured",
  val isDebugProvider: Boolean = false,
  val lastTokenSuccess: Boolean? = null,
  val lastError: String? = null,
  val checkedAtMs: Long = 0L,
)

object AppCheckStatusHolder {
  private val _status = MutableStateFlow(AppCheckStatus())
  val status: StateFlow<AppCheckStatus> = _status.asStateFlow()

  fun markInstalled(providerName: String, isDebugProvider: Boolean) {
    _status.value = AppCheckStatus(
      initialized = true,
      providerName = providerName,
      isDebugProvider = isDebugProvider,
      lastTokenSuccess = _status.value.lastTokenSuccess,
      lastError = null,
      checkedAtMs = System.currentTimeMillis(),
    )
  }

  fun markFailure(providerName: String, isDebugProvider: Boolean, error: Throwable) {
    _status.value = AppCheckStatus(
      initialized = false,
      providerName = providerName,
      isDebugProvider = isDebugProvider,
      lastTokenSuccess = false,
      lastError = error.localizedMessage ?: error::class.java.simpleName,
      checkedAtMs = System.currentTimeMillis(),
    )
  }

  suspend fun fetchAppCheckToken(forceRefresh: Boolean = false): String? {
    return try {
      val tokenResult = FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh).await()
      val token = tokenResult.token
      _status.value = _status.value.copy(
        initialized = true,
        lastTokenSuccess = token.isNotBlank(),
        lastError = if (token.isBlank()) "Empty App Check token returned." else null,
        checkedAtMs = System.currentTimeMillis(),
      )
      token.takeIf { it.isNotBlank() }
    } catch (t: Throwable) {
      _status.value = _status.value.copy(
        lastTokenSuccess = false,
        lastError = t.localizedMessage ?: t::class.java.simpleName,
        checkedAtMs = System.currentTimeMillis(),
      )
      null
    }
  }
}
