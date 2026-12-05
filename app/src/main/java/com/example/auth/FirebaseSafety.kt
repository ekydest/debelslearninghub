package com.example.auth

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Safely checks whether Firebase was initialized (e.g. via google-services.json)
 * so builds created without google-services.json never crash on startup.
 */
object FirebaseSafety {

    fun isFirebaseAvailable(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        if (runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)) {
            return true
        }
        return runCatching { FirebaseApp.initializeApp(appContext) != null }.getOrDefault(false)
    }

    fun safeAuth(context: Context): FirebaseAuth? {
        if (!isFirebaseAvailable(context)) return null
        return runCatching { Firebase.auth }.getOrNull()
    }

    fun safeFirestore(context: Context, databaseId: String): FirebaseFirestore? {
        if (!isFirebaseAvailable(context)) return null
        return runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
    }
}
