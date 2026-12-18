package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }

    val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
    if (!debugToken.isNullOrEmpty()) {
      val persistenceKey = FirebaseApp.getInstance().persistenceKey
      val prefs = context.getSharedPreferences(
        "$DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE,
      )
      prefs.edit()
        .putString(DEBUG_SECRET_KEY, debugToken)
        .commit()
    }

    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
      DebugAppCheckProviderFactory.getInstance(),
    )
    AppCheckStatusHolder.markInstalled(
      providerName = "DebugAppCheckProvider",
      isDebugProvider = true,
    )
    Log.d(TAG, "DebugAppCheckProviderFactory installed.")
  } catch (t: Throwable) {
    AppCheckStatusHolder.markFailure(
      providerName = "DebugAppCheckProvider",
      isDebugProvider = true,
      error = t,
    )
    Log.e(TAG, "Failed to initialize Firebase App Check", t)
  }
}
