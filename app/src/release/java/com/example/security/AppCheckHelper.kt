package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

private const val TAG = "AppCheckInit"

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
      PlayIntegrityAppCheckProviderFactory.getInstance(),
    )
    AppCheckStatusHolder.markInstalled(
      providerName = "PlayIntegrityAppCheckProvider",
      isDebugProvider = false,
    )
    Log.i(TAG, "PlayIntegrityAppCheckProviderFactory installed.")
  } catch (t: Throwable) {
    AppCheckStatusHolder.markFailure(
      providerName = "PlayIntegrityAppCheckProvider",
      isDebugProvider = false,
      error = t,
    )
    Log.e(TAG, "Failed to initialize Play Integrity App Check", t)
  }
}
