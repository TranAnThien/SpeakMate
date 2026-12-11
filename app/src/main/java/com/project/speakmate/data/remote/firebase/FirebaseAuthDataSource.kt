package com.project.speakmate.data.remote.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseAuthDataSource @Inject constructor(
    private val auth: FirebaseAuth,
    private val credentialSessionProvider: CredentialSessionProvider
) {
    suspend fun signInWithGoogle(idToken: String): String {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = auth.signInWithCredential(credential).await()
        return authResult.user?.uid ?: throw Exception("Login failed: User is null")
    }

    suspend fun signOut() {
        credentialSessionProvider.clearSession()
        auth.signOut()
    }

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun requireCurrentUserId(): String = checkNotNull(auth.currentUser?.uid) { "User not logged in" }

    fun observeSignedInUserId(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }
}
