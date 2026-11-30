package com.taha.azanquran.data.cloud

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.taha.azanquran.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInResult {
  data class Success(val user: FirebaseUser) : GoogleSignInResult
  data object Cancelled : GoogleSignInResult
  data class Error(val message: String) : GoogleSignInResult
}

sealed interface AccountDeletionResult {
  data object Success : AccountDeletionResult
  data object RequiresRecentLogin : AccountDeletionResult
  data class Error(val message: String) : AccountDeletionResult
}

/**
 * Manages Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption)
 * and Firebase Authentication lifecycle for optional cloud backup & sync.
 */
object GoogleAuthManager {

  private const val TAG = "GoogleAuthManager"
  private val secureRandom = SecureRandom()

  private fun generateHashedNonce(): String {
    val rawNonceBytes = ByteArray(32)
    secureRandom.nextBytes(rawNonceBytes)
    val digest = MessageDigest.getInstance("SHA-256").digest(rawNonceBytes)
    return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
  }

  fun isFirebaseAvailable(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }
      .getOrDefault(false)
  }

  fun currentUser(context: Context): FirebaseUser? {
    if (!isFirebaseAvailable(context)) return null
    return runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
  }

  fun observeAuthState(context: Context): Flow<FirebaseUser?> {
    if (!isFirebaseAvailable(context)) return flowOf(null)
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: return flowOf(null)
    return callbackFlow {
      val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
      }
      auth.addAuthStateListener(listener)
      trySend(auth.currentUser)
      awaitClose { auth.removeAuthStateListener(listener) }
    }
  }

  /**
   * Launches the native Sign in with Google bottom sheet via Credential Manager
   * and exchanges the Google ID token for a Firebase Auth credential.
   * Requires an Activity [context].
   */
  suspend fun signInWithGoogle(context: Context): GoogleSignInResult {
    if (!isFirebaseAvailable(context)) {
      return GoogleSignInResult.Error("Cloud services are not initialized on this build.")
    }
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
      .getOrNull()
      ?.takeIf { it.isNotBlank() }
      ?: return GoogleSignInResult.Error("Google Sign-In client ID is not configured.")

    val credentialManager = CredentialManager.create(context)
    val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
      .setNonce(generateHashedNonce())
      .build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleOption)
      .build()

    return try {
      val response = credentialManager.getCredential(
        context = context,
        request = request,
      )
      val credential = response.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
        val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
        val user = authResult.user
        if (user != null) {
          GoogleSignInResult.Success(user)
        } else {
          GoogleSignInResult.Error("Sign-in succeeded without a Firebase user.")
        }
      } else {
        GoogleSignInResult.Error("Unexpected credential type returned by Google Sign-In.")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "User cancelled Google Sign-In.", e)
      GoogleSignInResult.Cancelled
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google account credential available on device.", e)
      GoogleSignInResult.Error(
        "No Google account found on this device. Please add a Google account in device Settings and try again."
      )
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager Google Sign-In failed: ${e.message}", e)
      GoogleSignInResult.Error(e.message ?: "Google Sign-In failed.")
    } catch (e: Exception) {
      Log.e(TAG, "Firebase Google Sign-In failed: ${e.message}", e)
      GoogleSignInResult.Error(e.message ?: "Unable to complete sign-in.")
    }
  }

  /**
   * Executes listener cleanup before revoking Firebase Auth & Credential Manager state.
   */
  suspend fun signOutWithCleanup(
    context: Context,
    beforeSignOut: suspend () -> Unit = {},
  ) {
    withContext(NonCancellable) {
      runCatching { beforeSignOut() }
      if (isFirebaseAvailable(context)) {
        runCatching { FirebaseAuth.getInstance().signOut() }
      }
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
    }
  }

  private const val RECENT_LOGIN_WINDOW_MILLIS = 4L * 60L * 1000L

  private suspend fun isRecentSignIn(user: FirebaseUser): Boolean {
    val tokenAuthMillis = runCatching {
      user.getIdToken(false).await().authTimestamp * 1000L
    }.getOrDefault(0L)
    val metadataSignInMillis = runCatching {
      user.metadata?.lastSignInTimestamp ?: 0L
    }.getOrDefault(0L)
    val lastAuthMillis = maxOf(tokenAuthMillis, metadataSignInMillis)
    if (lastAuthMillis <= 0L) return false
    val ageMillis = System.currentTimeMillis() - lastAuthMillis
    return ageMillis in 0L..RECENT_LOGIN_WINDOW_MILLIS
  }

  private suspend fun reauthenticateWithGoogle(
    context: Context,
    user: FirebaseUser,
  ): Boolean {
    if (context !is android.app.Activity) return false
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
      .getOrNull()
      ?.takeIf { it.isNotBlank() }
      ?: return false
    return try {
      val credentialManager = CredentialManager.create(context)
      val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
        .setNonce(generateHashedNonce())
        .build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleOption)
        .build()
      val response = credentialManager.getCredential(
        context = context,
        request = request,
      )
      val credential = response.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
        user.reauthenticate(firebaseCred).await()
        true
      } else {
        false
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "User cancelled re-authentication prior to account deletion.", e)
      false
    } catch (e: Exception) {
      Log.w(TAG, "Google re-authentication prior to account deletion failed: ${e.message}", e)
      false
    }
  }

  /**
   * Permanently deletes the signed-in user's Firestore cloud backups and Firebase Auth account,
   * then clears Credential Manager state (Google Play Account Deletion policy compliance).
   *
   * Verifies recent sign-in (or re-authenticates) BEFORE deleting cloud data so a stale session
   * never permanently wipes cloud records only to fail on [FirebaseAuthRecentLoginRequiredException].
   */
  suspend fun deleteAccountAndCloudData(context: Context): AccountDeletionResult {
    if (!isFirebaseAvailable(context)) {
      return AccountDeletionResult.Error("Cloud services are not initialized on this build.")
    }
    val user = currentUser(context)
      ?: return AccountDeletionResult.Error("No signed-in account found.")

    return withContext(NonCancellable) {
      // 1. Verify recent sign-in (or re-authenticate) BEFORE touching any Firestore data.
      if (!isRecentSignIn(user)) {
        val reauthenticated = reauthenticateWithGoogle(context, user)
        if (!reauthenticated) {
          return@withContext AccountDeletionResult.RequiresRecentLogin
        }
      }

      // 2. Delete all user cloud records in Firestore; abort before deleting Auth account on any error.
      val cloudDelete = CloudBackupRepository.deleteAllUserCloudData(context, user.uid)
      if (cloudDelete.isFailure) {
        val msg = cloudDelete.exceptionOrNull()?.localizedMessage ?: "Failed to delete cloud backup data."
        return@withContext AccountDeletionResult.Error(msg)
      }

      // 3. Delete Firebase Auth account and clear local credentials.
      try {
        user.delete().await()
        runCatching { FirebaseAuth.getInstance().signOut() }
        runCatching {
          CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
        AccountDeletionResult.Success
      } catch (e: FirebaseAuthRecentLoginRequiredException) {
        Log.w(TAG, "Account deletion requires recent sign-in", e)
        AccountDeletionResult.RequiresRecentLogin
      } catch (e: Exception) {
        Log.e(TAG, "Failed to delete Firebase Auth user", e)
        AccountDeletionResult.Error(e.localizedMessage ?: "Unable to delete account.")
      }
    }
  }
}

