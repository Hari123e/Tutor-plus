package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
    data class Error(val message: String) : AuthResult
}

class GoogleAuthManager(
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val credentialManager by lazy { CredentialManager.create(context.applicationContext) }

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun addAuthStateListener(listener: FirebaseAuth.AuthStateListener) {
        auth.addAuthStateListener(listener)
    }

    fun removeAuthStateListener(listener: FirebaseAuth.AuthStateListener) {
        auth.removeAuthStateListener(listener)
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    suspend fun attemptSilentSignIn(activityContext: Context = context): FirebaseUser? {
        auth.currentUser?.let { return it }
        val activity = activityContext.findActivity() ?: return null
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            signInWithGoogleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Silent sign-in skipped: ${e.message}")
            null
        }
    }

    suspend fun signInInteractive(activityContext: Context): AuthResult {
        val activity = activityContext.findActivity()
            ?: return AuthResult.Error("Unable to open Google sign-in prompt from this screen.")
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val user = signInWithGoogleCredential(result.credential)
                ?: return AuthResult.Error("Google sign-in returned an unexpected credential.")
            AuthResult.Success(user)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.errorMessage ?: e.message}", e)
            AuthResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            AuthResult.Error("No Google account found on this device. Add a Google account in device Settings and try again.")
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e("Auth", "Google Sign-In provider configuration error", e)
            AuthResult.Error(
                "Google Sign-In configuration error. Make sure Google Play Services is updated and this APK's SHA-1 fingerprint is registered in Firebase Console."
            )
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In failed (${e.type}): ${e.errorMessage ?: e.message}", e)
            val raw = e.errorMessage?.toString() ?: e.localizedMessage ?: "Google Sign-In failed."
            val needsShaHint = raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                raw.contains("10:", ignoreCase = true) ||
                raw.contains("16:", ignoreCase = true) ||
                raw.contains("Cannot find a matching credential", ignoreCase = true) ||
                raw.contains("not whitelisted", ignoreCase = true)
            if (needsShaHint) {
                AuthResult.Error(
                    "$raw — Verify this APK's SHA-1 fingerprint is added in Firebase Console -> Project Settings -> Your Android app, and Google Sign-In is enabled."
                )
            } else {
                AuthResult.Error(raw)
            }
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "Firebase auth exchange failed (${e.errorCode}): ${e.message}", e)
            AuthResult.Error("Firebase Sign-In failed (${e.errorCode}): ${e.localizedMessage ?: "Please check internet & Firebase Google Sign-In settings."}")
        } catch (e: Exception) {
            Log.e("Auth", "Sign-in failed unexpectedly", e)
            AuthResult.Error(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }

    private suspend fun signInWithGoogleCredential(credential: androidx.credentials.Credential): FirebaseUser? {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = withTimeout(25_000L) {
                auth.signInWithCredential(firebaseCredential).await()
            }
            return authResult.user
        }
        return null
    }

    suspend fun signOut() {
        withContext(NonCancellable + Dispatchers.IO) {
            try {
                auth.signOut()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Exception) {
                // Ignore credential clear errors during sign out
            }
        }
    }
}
