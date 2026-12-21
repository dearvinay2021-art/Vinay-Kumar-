package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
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

const val BOOTSTRAPPED_ADMIN_EMAIL = "dearvinay2021@gmail.com"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun isFirebaseConfigPlaceholder(context: Context): Boolean {
    return try {
        val options = com.google.firebase.FirebaseApp.getInstance().options
        val clientId = try { context.getString(R.string.default_web_client_id) } catch (_: Exception) { "" }
        options.projectId.isNullOrBlank() ||
            options.projectId == "placeholder-project-id" ||
            options.apiKey.isBlank() ||
            options.apiKey == "placeholder-api-key" ||
            clientId.isBlank() ||
            clientId.contains("placeholder", ignoreCase = true)
    } catch (_: Exception) {
        true
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (isFirebaseConfigPlaceholder(context)) {
        onUnauthenticated()
        return
    }
    val currentUser = try { Firebase.auth.currentUser } catch (_: Exception) { null }
    if (currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
            val cred = credentialManager.getCredential(activity, request).credential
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
    isHindi: Boolean = true,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {},
    scope: CoroutineScope
) {
    if (isFirebaseConfigPlaceholder(context)) {
        onAuthError(
            if (isHindi) {
                "यह APK बिना असली Firebase सेटिंग (GOOGLE_SERVICES_JSON) के बना है। कृपया AI Studio से APK डाउनलोड करें या GitHub Secrets में GOOGLE_SERVICES_JSON और DEBUG_KEYSTORE_BASE64 जोड़कर दोबारा बिल्ड करें।"
            } else {
                "This APK was built with placeholder Firebase config. Please download from AI Studio or add GOOGLE_SERVICES_JSON and DEBUG_KEYSTORE_BASE64 in GitHub Secrets and rebuild."
            }
        )
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(
            if (isHindi) "Google Sign-In कॉन्फ़िगरेशन गायब है (default_web_client_id नहीं मिला)।"
            else "Google Sign-In configuration missing: default_web_client_id not found"
        )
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
                onAuthError(
                    if (isHindi) "अमान्य लॉगिन क्रेडेंशियल प्राप्त हुआ।"
                    else "Unexpected credential type received"
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            val raw = e.localizedMessage ?: e.javaClass.simpleName
            val friendly = when {
                raw.contains("10") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                    raw.contains("SHA", ignoreCase = true) -> {
                    if (isHindi) "SHA-1 फिंगरप्रिंट मेल नहीं खा रहा। GitHub से बने APK के लिए सही DEBUG_KEYSTORE_BASE64 जोड़ें या AI Studio से APK बनाएँ। ($raw)"
                    else "App signing SHA-1 mismatch with Firebase Console. Add DEBUG_KEYSTORE_BASE64 in GitHub Secrets or build from AI Studio. ($raw)"
                }
                raw.contains("NoCredential", ignoreCase = true) || raw.contains("No credentials", ignoreCase = true) -> {
                    if (isHindi) "इस फोन पर कोई Google खाता उपलब्ध नहीं मिला या इंटरनेट कनेक्शन जाँचें।"
                    else "No Google account found on this device. Please sign into Google on your phone and retry."
                }
                raw.contains("API_KEY", ignoreCase = true) -> {
                    if (isHindi) "Firebase API Key अमान्य है। सही GOOGLE_SERVICES_JSON कॉन्फ़िगर करें।"
                    else "Invalid Firebase API key. Please rebuild with the real google-services.json."
                }
                else -> raw
            }
            onAuthError(friendly)
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
