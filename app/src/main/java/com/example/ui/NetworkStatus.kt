package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private const val PROBE_TIMEOUT_MS = 2500
private const val RECHECK_INTERVAL_MS = 12_000L

private val CONNECTIVITY_PROBE_URLS = listOf(
  "https://connectivitycheck.gstatic.com/generate_204",
  "https://clients3.google.com/generate_204",
)

private fun hasInternetTransport(connectivityManager: ConnectivityManager): Boolean {
  return try {
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  } catch (_: SecurityException) {
    false
  } catch (_: RuntimeException) {
    false
  }
}

private fun hasValidatedInternet(connectivityManager: ConnectivityManager): Boolean {
  return try {
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
      capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
  } catch (_: SecurityException) {
    false
  } catch (_: RuntimeException) {
    false
  }
}

private suspend fun probeEndpoint(urlString: String): Boolean = withContext(Dispatchers.IO) {
  var connection: HttpURLConnection? = null
  try {
    connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = "HEAD"
      connectTimeout = PROBE_TIMEOUT_MS
      readTimeout = PROBE_TIMEOUT_MS
      instanceFollowRedirects = false
      useCaches = false
    }
    val code = connection.responseCode
    code == HttpURLConnection.HTTP_NO_CONTENT || code == HttpURLConnection.HTTP_OK
  } catch (_: Exception) {
    false
  } finally {
    connection?.disconnect()
  }
}

private suspend fun verifyRealInternet(connectivityManager: ConnectivityManager?): Boolean {
  if (connectivityManager == null || !hasInternetTransport(connectivityManager)) return false
  for (url in CONNECTIVITY_PROBE_URLS) {
    if (probeEndpoint(url)) return true
  }
  return false
}

@Composable
fun rememberIsOnline(): Boolean {
  val context = LocalContext.current.applicationContext
  val lifecycleOwner = LocalLifecycleOwner.current
  val connectivityManager = remember(context) {
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  }
  var isOnline by remember(connectivityManager) {
    mutableStateOf(connectivityManager?.let(::hasValidatedInternet) == true)
  }
  var probeTick by remember { mutableIntStateOf(0) }

  DisposableEffect(connectivityManager, lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        if (connectivityManager == null || !hasInternetTransport(connectivityManager)) {
          isOnline = false
        } else {
          if (!hasValidatedInternet(connectivityManager)) {
            isOnline = false
          }
          probeTick += 1
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)

    if (connectivityManager == null) {
      isOnline = false
      return@DisposableEffect onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        probeTick += 1
      }

      override fun onLost(network: Network) {
        val stillHasTransport = try {
          if (connectivityManager.activeNetwork == network) false else hasInternetTransport(connectivityManager)
        } catch (_: RuntimeException) {
          false
        }
        if (!stillHasTransport) {
          isOnline = false
        } else {
          probeTick += 1
        }
      }

      override fun onUnavailable() {
        isOnline = false
      }

      override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
        val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        if (!hasInternet || !hasValidated) {
          isOnline = false
        }
        if (hasInternet) {
          probeTick += 1
        }
      }
    }

    val registered = try {
      connectivityManager.registerDefaultNetworkCallback(callback)
      true
    } catch (_: SecurityException) {
      isOnline = false
      false
    } catch (_: RuntimeException) {
      isOnline = false
      false
    }

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      if (registered) {
        try {
          connectivityManager.unregisterNetworkCallback(callback)
        } catch (_: IllegalArgumentException) {
          // Callback was already unregistered.
        }
      }
    }
  }

  LaunchedEffect(connectivityManager, probeTick) {
    if (connectivityManager == null) {
      isOnline = false
      return@LaunchedEffect
    }
    while (true) {
      val verified = verifyRealInternet(connectivityManager)
      isOnline = verified
      if (!hasInternetTransport(connectivityManager)) break
      delay(RECHECK_INTERVAL_MS)
    }
  }

  return isOnline
}
