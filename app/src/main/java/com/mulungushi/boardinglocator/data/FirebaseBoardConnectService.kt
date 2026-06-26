package com.mulungushi.boardinglocator.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mulungushi.boardinglocator.model.AppUser
import com.mulungushi.boardinglocator.model.UserRole

object FirebaseBoardConnectService {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun signOut() {
        auth.signOut()
    }

    fun signInUser(
        email: String,
        password: String,
        onSuccess: (AppUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            onError("Enter an email address.")
            return
        }
        if (password.length < 6) {
            onError("Password must be at least 6 characters.")
            return
        }

        auth.signInWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onError("Firebase did not return a user ID.")
                } else {
                    loadProfile(uid, cleanEmail, onSuccess, onError)
                }
            }
            .addOnFailureListener {
                onError(it.localizedMessage ?: "Could not sign in. Check your email and password.")
            }
    }

    fun createUser(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        onSuccess: (AppUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            onError("Enter an email address.")
            return
        }
        if (password.length < 6) {
            onError("Password must be at least 6 characters.")
            return
        }

        auth.createUserWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onError("Firebase did not return a user ID.")
                } else {
                    saveProfile(uid, name, cleanEmail, phone, role, onSuccess, onError)
                }
            }
            .addOnFailureListener {
                onError(it.localizedMessage ?: "Could not create account.")
            }
    }

    fun signInOrCreateUser(
        name: String,
        email: String,
        phone: String,
        password: String? = null,
        role: UserRole,
        onSuccess: (AppUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        val cleanPassword = password?.takeIf { it.isNotBlank() } ?: defaultPasswordFor(cleanEmail)
        if (cleanEmail.isBlank()) {
            onError("Enter an email address.")
            return
        }

        auth.signInWithEmailAndPassword(cleanEmail, cleanPassword)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onError("Firebase did not return a user ID.")
                } else {
                    loadOrCreateProfile(uid, name, cleanEmail, phone, role, onSuccess, onError)
                }
            }
            .addOnFailureListener {
                auth.createUserWithEmailAndPassword(cleanEmail, cleanPassword)
                    .addOnSuccessListener { result ->
                        val uid = result.user?.uid
                        if (uid == null) {
                            onError("Firebase did not return a user ID.")
                        } else {
                            saveProfile(uid, name, cleanEmail, phone, role, onSuccess, onError)
                        }
                    }
                    .addOnFailureListener { createError ->
                        onError(createError.localizedMessage ?: "Could not sign in or create account.")
                    }
            }
    }

    private fun loadProfile(
        uid: String,
        email: String,
        onSuccess: (AppUser) -> Unit,
        onError: (String) -> Unit
    ) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (!document.exists()) {
                    onError("Account profile was not found. Create an account first.")
                    return@addOnSuccessListener
                }
                onSuccess(
                    AppUser(
                        id = uid,
                        name = document.getString("name").orEmpty().ifBlank { "BoardConnect User" },
                        email = document.getString("email").orEmpty().ifBlank { email },
                        phone = document.getString("phone").orEmpty(),
                        role = runCatching { UserRole.valueOf(document.getString("role").orEmpty()) }.getOrDefault(UserRole.STUDENT),
                        verified = document.getBoolean("verified") ?: true
                    )
                )
            }
            .addOnFailureListener { onError(it.localizedMessage ?: "Could not load user profile.") }
    }

    private fun loadOrCreateProfile(
        uid: String,
        name: String,
        email: String,
        phone: String,
        role: UserRole,
        onSuccess: (AppUser) -> Unit,
        onError: (String) -> Unit
    ) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    onSuccess(
                        AppUser(
                            id = uid,
                            name = document.getString("name").orEmpty().ifBlank { name.ifBlank { "BoardConnect User" } },
                            email = document.getString("email").orEmpty().ifBlank { email },
                            phone = document.getString("phone").orEmpty().ifBlank { phone },
                            role = runCatching { UserRole.valueOf(document.getString("role").orEmpty()) }.getOrDefault(role),
                            verified = document.getBoolean("verified") ?: role != UserRole.LANDLORD
                        )
                    )
                } else {
                    saveProfile(uid, name, email, phone, role, onSuccess, onError)
                }
            }
            .addOnFailureListener { onError(it.localizedMessage ?: "Could not load user profile.") }
    }

    private fun saveProfile(
        uid: String,
        name: String,
        email: String,
        phone: String,
        role: UserRole,
        onSuccess: (AppUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = AppUser(
            id = uid,
            name = name.ifBlank { "BoardConnect User" },
            email = email,
            phone = phone.ifBlank { "+260000000000" },
            role = role,
            verified = role != UserRole.LANDLORD
        )
        val profile = mapOf(
            "name" to user.name,
            "email" to user.email,
            "phone" to user.phone,
            "role" to user.role.name,
            "verified" to user.verified,
            "createdAt" to System.currentTimeMillis(),
            "updatedAt" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).set(profile)
            .addOnSuccessListener { onSuccess(user) }
            .addOnFailureListener { onError(it.localizedMessage ?: "Could not save user profile.") }
    }

    private fun defaultPasswordFor(email: String): String =
        "BoardConnect@${email.lowercase().hashCode().toUInt()}"
}
