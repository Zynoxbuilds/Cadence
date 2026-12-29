package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = if (com.example.BuildConfig.DEBUG) {
        try {
            FirebaseAuth.getInstance().currentUser
        } catch (_: Exception) {
            null
        }
    } else {
        null
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        if (com.example.BuildConfig.DEBUG) {
            val providerInfoList = currentUser?.providerData?.map { provider ->
                JSONObject().apply {
                    put("providerId", provider.providerId)
                    put("email", provider.email)
                }
            } ?: emptyList()
            val authInfoJson = JSONObject().apply {
                put("userId", currentUser?.uid)
                put("email", currentUser?.email)
                put("emailVerified", currentUser?.isEmailVerified)
                put("tenantId", currentUser?.tenantId)
                put("providerInfo", JSONArray(providerInfoList))
            }
            put("authInfo", authInfoJson)
        } else {
            put("authenticated", try { FirebaseAuth.getInstance().currentUser != null } catch (_: Exception) { false })
        }
    }

    val jsonString = errorInfoJson.toString()
    if (com.example.BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    } else {
        Log.e("FirestoreError", "Firestore ${operationType.value} failed on ${path ?: "unknown"}")
    }
    return jsonString
}

fun friendlyFirestoreMessage(error: Throwable, fallback: String): String {
    val root = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull() ?: error
    val msg = root.message.orEmpty()
    return when {
        "PERMISSION_DENIED" in msg -> "Permission denied while syncing. Please try signing in again."
        "UNAVAILABLE" in msg || "offline" in msg.lowercase() -> "You appear to be offline. Changes will sync when reconnected."
        "Quota exceeded" in msg -> "Daily cloud sync quota reached. Try again tomorrow."
        else -> fallback
    }
}
