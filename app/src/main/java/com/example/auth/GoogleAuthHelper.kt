package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

internal tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

internal fun resolveWebClientId(context: Context): String? {
  val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
  if (resId == 0) return null
  return runCatching { context.getString(resId) }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val clientId = resolveWebClientId(context)
  if (clientId == null) {
    onUnauthenticated()
    return
  }
  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(true)
    .build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val clientId = resolveWebClientId(context)
  if (clientId == null) {
    onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
    return
  }
  val activity = context.findActivity()
  if (activity == null) {
    onAuthError("Unable to launch Google Sign-In without an active screen.")
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError("Unexpected credential type returned by Google Sign-In")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      if (BuildConfig.DEBUG) {
        Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      }
      onAuthCancelled()
    } catch (e: Exception) {
      if (BuildConfig.DEBUG) {
        Log.e(TAG, "Google Sign-In failed", e)
      }
      onAuthError(e.localizedMessage ?: "Sign in failed")
    }
  }
}

fun signOutFromGoogle(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        if (BuildConfig.DEBUG) {
          Log.w(TAG, "Failed to clear credential state: ${e.message}")
        }
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}

suspend fun ensureFreshAuthForAccountDeletion(
  context: Context,
  credentialManager: CredentialManager,
): Result<Unit> {
  val currentUser = Firebase.auth.currentUser ?: return Result.success(Unit)
  val lastSignInMs = currentUser.metadata?.lastSignInTimestamp ?: 0L
  val ageMs = System.currentTimeMillis() - lastSignInMs
  if (lastSignInMs > 0L && ageMs < 4 * 60_000L) {
    return Result.success(Unit)
  }
  val activity = context.findActivity()
    ?: return Result.failure(IllegalStateException("Open an active screen to confirm Google account deletion."))
  val clientId = resolveWebClientId(context)
    ?: return Result.failure(IllegalStateException("Google Sign-In client ID missing."))
  return try {
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(signInOption)
      .build()
    val cred = credentialManager.getCredential(activity, request).credential
    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
      currentUser.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
      Result.success(Unit)
    } else {
      Result.failure(IllegalStateException("Unexpected Google verification credential."))
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Result.failure(e)
  }
}

suspend fun deleteFirebaseAuthAccountAndClearCredentials(
  credentialManager: CredentialManager,
  context: Context? = null,
): Result<Boolean> = withContext(NonCancellable) {
  var authDeleted = false
  var error: Exception? = null
  try {
    val currentUser = Firebase.auth.currentUser
    if (currentUser != null) {
      try {
        currentUser.delete().await()
        authDeleted = true
      } catch (recentErr: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
        if (context != null) {
          val reauthRes = ensureFreshAuthForAccountDeletion(context, credentialManager)
          if (reauthRes.isSuccess) {
            currentUser.delete().await()
            authDeleted = true
          } else {
            throw recentErr
          }
        } else {
          throw recentErr
        }
      }
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    error = e
    if (BuildConfig.DEBUG) {
      Log.w(TAG, "FirebaseAuth user delete returned exception: ${e.message}")
    }
  } finally {
    try {
      credentialManager.clearCredentialState(ClearCredentialStateRequest())
    } catch (e: Exception) {
      if (BuildConfig.DEBUG) {
        Log.w(TAG, "Failed to clear credential state after deletion: ${e.message}")
      }
    }
    Firebase.auth.signOut()
  }
  if (error != null && !authDeleted) {
    Result.failure(error)
  } else {
    Result.success(authDeleted)
  }
}
