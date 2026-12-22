package com.example.security

import com.example.BuildConfig
import com.example.data.BackendApiClient

data class ProductionLockdownStatus(
  val isReleaseBuild: Boolean = !BuildConfig.DEBUG,
  val backendUrlConfigured: Boolean = false,
  val appCheckInitialized: Boolean = false,
  val appCheckVerified: Boolean = false,
  val blocked: Boolean = false,
  val reasons: List<String> = emptyList(),
)

object ProductionSecurityGate {

  fun evaluateStatus(
    isReleaseBuild: Boolean = !BuildConfig.DEBUG,
    backendUrlConfigured: Boolean,
    appCheckStatus: AppCheckStatus,
  ): ProductionLockdownStatus {
    val reasons = mutableListOf<String>()
    val tokenVerified = appCheckStatus.initialized &&
      appCheckStatus.lastTokenSuccess == true &&
      (!isReleaseBuild || !appCheckStatus.isDebugProvider)

    if (isReleaseBuild) {
      if (!backendUrlConfigured) {
        reasons += "Trusted backend URL (BACKEND_BASE_URL) is missing or invalid in this release build."
      }
      if (!appCheckStatus.initialized) {
        val err = appCheckStatus.lastError?.takeIf { it.isNotBlank() } ?: "Provider not installed"
        reasons += "Firebase App Check failed to initialize ($err)."
      } else if (appCheckStatus.isDebugProvider) {
        reasons += "Debug App Check provider is not permitted in release builds."
      } else if (appCheckStatus.lastTokenSuccess != true) {
        val err = appCheckStatus.lastError?.takeIf { it.isNotBlank() } ?: "Integrity token unavailable"
        reasons += "Firebase App Check attestation could not be verified ($err)."
      }
    }

    return ProductionLockdownStatus(
      isReleaseBuild = isReleaseBuild,
      backendUrlConfigured = backendUrlConfigured,
      appCheckInitialized = appCheckStatus.initialized,
      appCheckVerified = tokenVerified,
      blocked = isReleaseBuild && reasons.isNotEmpty(),
      reasons = reasons,
    )
  }

  suspend fun verifyAndEvaluate(
    backendApi: BackendApiClient,
    isReleaseBuild: Boolean = !BuildConfig.DEBUG,
    tokenFetcher: suspend (Boolean) -> String? = { force -> AppCheckStatusHolder.fetchAppCheckToken(force) },
  ): ProductionLockdownStatus {
    if (!isReleaseBuild) {
      return evaluateStatus(
        isReleaseBuild = false,
        backendUrlConfigured = backendApi.isConfigured(requireHttps = false),
        appCheckStatus = AppCheckStatusHolder.status.value,
      )
    }
    if (AppCheckStatusHolder.status.value.initialized) {
      tokenFetcher(false)
    }
    return evaluateStatus(
      isReleaseBuild = true,
      backendUrlConfigured = backendApi.isConfigured(requireHttps = true),
      appCheckStatus = AppCheckStatusHolder.status.value,
    )
  }
}
