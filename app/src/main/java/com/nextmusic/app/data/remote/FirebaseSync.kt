package com.nextmusic.app.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.nextmusic.app.domain.model.UserProfile

/**
 * Optional Firebase integration. Every entry point is guarded so a project without
 * google-services.json still runs as a fully local demo application.
 */
class FirebaseSync {
    private val auth: FirebaseAuth?
        get() = runCatching { FirebaseAuth.getInstance() }.getOrNull()

    val isConfigured: Boolean get() = auth != null
    val currentUser: FirebaseUser? get() = auth?.currentUser

    fun signIn(email: String, password: String, onResult: (Boolean, String) -> Unit) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onResult(false, "Добавьте google-services.json для облачной авторизации")
            return
        }
        firebaseAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener { task ->
            if (task.isSuccessful) onResult(true, "Вход выполнен")
            else onResult(false, task.exception?.localizedMessage ?: "Не удалось выполнить вход")
        }
    }

    fun register(email: String, password: String, onResult: (Boolean, String) -> Unit) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onResult(false, "Добавьте google-services.json для регистрации")
            return
        }
        if (password.length < 6) {
            onResult(false, "Пароль должен содержать не менее 6 символов")
            return
        }
        firebaseAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task ->
            if (task.isSuccessful) onResult(true, "Аккаунт создан")
            else onResult(false, task.exception?.localizedMessage ?: "Не удалось создать аккаунт")
        }
    }

    fun fetchLikedTrackIds(onResult: (Boolean, String, List<String>) -> Unit) {
        val user = currentUser
        if (user == null) {
            onResult(false, "Войдите в аккаунт для восстановления", emptyList())
            return
        }
        runCatching { FirebaseFirestore.getInstance() }
            .onFailure { onResult(false, "Firestore недоступен: настройте Firebase", emptyList()) }
            .onSuccess { firestore ->
                firestore.collection("users").document(user.uid).get()
                    .addOnSuccessListener { document ->
                        val values = document.get("likedTrackIds") as? List<*>
                        val ids = values.orEmpty().mapNotNull { it as? String }
                        onResult(true, "Библиотека получена", ids)
                    }
                    .addOnFailureListener { error ->
                        onResult(false, error.localizedMessage ?: "Не удалось получить библиотеку", emptyList())
                    }
            }
    }

    fun signOut() {
        runCatching { auth?.signOut() }
    }

    fun syncLibrary(profile: UserProfile, likedTrackIds: List<String>, onResult: (Boolean, String) -> Unit) {
        val user = currentUser
        if (user == null) {
            onResult(false, "Войдите в аккаунт для синхронизации")
            return
        }
        val data = mapOf(
            "displayName" to profile.displayName,
            "nickname" to profile.nickname,
            "favoriteGenres" to profile.favoriteGenres,
            "totalPlays" to profile.totalPlays,
            "totalMinutes" to profile.totalMinutes,
            "likedTrackIds" to likedTrackIds,
            "updatedAt" to System.currentTimeMillis(),
        )
        runCatching { FirebaseFirestore.getInstance() }
            .onFailure { onResult(false, "Firestore недоступен: настройте Firebase") }
            .onSuccess { firestore ->
                firestore.collection("users").document(user.uid).set(data)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) onResult(true, "Библиотека синхронизирована")
                        else onResult(false, task.exception?.localizedMessage ?: "Ошибка синхронизации")
                    }
            }
    }
}
