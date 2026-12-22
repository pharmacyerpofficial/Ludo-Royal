package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private fun hasInternetConnection(connectivityManager: ConnectivityManager): Boolean {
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

@Composable
fun rememberIsOnline(): Boolean {
  val context = LocalContext.current.applicationContext
  val connectivityManager = remember(context) {
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  }
  var isOnline by remember(connectivityManager) {
    mutableStateOf(connectivityManager?.let(::hasInternetConnection) == true)
  }

  DisposableEffect(connectivityManager) {
    if (connectivityManager == null) {
      isOnline = false
      return@DisposableEffect onDispose {}
    }
    val mainHandler = Handler(Looper.getMainLooper())
    val update: (Boolean) -> Unit = { connected ->
      if (Looper.myLooper() == Looper.getMainLooper()) {
        isOnline = connected
      } else {
        mainHandler.post { isOnline = connected }
      }
    }
    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        update(hasInternetConnection(connectivityManager))
      }

      override fun onLost(network: Network) {
        val stillConnected = try {
          if (connectivityManager.activeNetwork == network) false else hasInternetConnection(connectivityManager)
        } catch (_: RuntimeException) {
          false
        }
        update(stillConnected)
      }

      override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
        update(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
      }
    }

    val registered = try {
      connectivityManager.registerDefaultNetworkCallback(callback)
      update(hasInternetConnection(connectivityManager))
      true
    } catch (_: SecurityException) {
      update(false)
      false
    } catch (_: RuntimeException) {
      update(false)
      false
    }

    onDispose {
      mainHandler.removeCallbacksAndMessages(null)
      if (registered) {
        try {
          connectivityManager.unregisterNetworkCallback(callback)
        } catch (_: IllegalArgumentException) {
          // Callback was already unregistered.
        }
      }
    }
  }

  return isOnline
}
