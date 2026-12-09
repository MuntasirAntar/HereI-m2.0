package com.example.data.firebase

import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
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

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = FirebaseAuth.getInstance().currentUser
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

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyError(error: Throwable): String {
    val causes = generateSequence(error) { it.cause }
    val firestoreException = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreException != null) {
        return when (firestoreException.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "This action isn't allowed. Check your connection and account permissions."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "You're offline or the service is unreachable. Please try again when connected."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Quota exceeded. Please try again later."
            else -> firestoreException.localizedMessage ?: "Something went wrong. Please try again."
        }
    }
    if (causes.any { it is FirebaseNetworkException }) {
        return "You're offline or the service is unreachable. Please try again when connected."
    }
    val authException = causes.filterIsInstance<FirebaseAuthException>().firstOrNull()
    if (authException != null) {
        return authException.localizedMessage ?: "Authentication failed. Please try again."
    }
    if (error is FirebaseException) {
        return error.localizedMessage ?: "Something went wrong. Please try again."
    }
    return error.message ?: "Something went wrong. Please try again."
}
