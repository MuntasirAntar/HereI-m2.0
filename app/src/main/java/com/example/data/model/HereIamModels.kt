package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val displayName: String = "",
    val username: String = "",
    val photoURL: String? = null,
    val sharingPaused: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShareSettings(
    val ownerUid: String = "",
    val viewerUid: String = "",
    val enabled: Boolean = false,
    val expiresAt: Timestamp? = null,
    val sos: Boolean = false,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveLocation(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val accuracy: Double = 0.0,
    val speed: Double? = null,
    val heading: Double? = null,
    val battery: Double? = null,
    val expiresAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LivePing(
    val ownerUid: String = "",
    val viewerUid: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val accuracy: Double = 0.0,
    val speed: Double? = null,
    val heading: Double? = null,
    val battery: Double? = null,
    val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
)

data class GeoPointPair(
    val lat: Double,
    val lng: Double
)

data class CircleContact(
    val uid: String,
    val profile: UserProfile? = null,
    val sharingWithMe: ShareSettings? = null,
    val sharingWithThem: ShareSettings? = null,
    val location: LiveLocation? = null,
    val ping: LivePing? = null,
    val trail: List<GeoPointPair> = emptyList()
)

data class SavedPlace(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val radius: Double = 100.0
)

enum class ShareDuration(val label: String, val hours: Int?) {
    UNTIL_OFF("Until I turn it off", null),
    ONE_HOUR("1 hour", 1),
    EIGHT_HOURS("8 hours", 8)
}

enum class PingDuration(val label: String, val minutes: Int) {
    FIVE_MINUTES("5 minutes", 5),
    FIFTEEN_MINUTES("15 minutes", 15),
    THIRTY_MINUTES("30 minutes", 30),
    ONE_HOUR("1 hour", 60),
    FOUR_HOURS("4 hours", 240),
    EIGHT_HOURS("8 hours", 480)
}

enum class AppScreen {
    MAP, CONTACTS, INVITE, SETTINGS, PRIVACY
}

sealed interface PendingIntent {
    data class Share(val contactUid: String) : PendingIntent
    data class Ping(val contactUid: String) : PendingIntent
    data object Locate : PendingIntent
    data object Sos : PendingIntent
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun connectionId(firstUid: String, secondUid: String): String =
    listOf(firstUid, secondUid).sorted().joinToString("__")

fun sharingId(ownerUid: String, viewerUid: String): String = "${ownerUid}__${viewerUid}"

fun blockId(blockerUid: String, blockedUid: String): String = "${blockerUid}__${blockedUid}"

fun isShareActive(share: ShareSettings?, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (share == null || !share.enabled) return false
    val expiry = share.expiresAt ?: return true
    return expiry.toDate().time > nowMs
}

fun isPingActive(ping: LivePing?, nowMs: Long = System.currentTimeMillis()): Boolean {
    val expiry = ping?.expiresAt ?: return false
    return expiry.toDate().time > nowMs
}

fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val latDelta = Math.toRadians(lat2 - lat1)
    val lngDelta = Math.toRadians(lng2 - lng1)
    val a = sin(latDelta / 2.0).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(lngDelta / 2.0).pow(2)
    return 6_371_000.0 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
}

fun formatDistance(meters: Double): String {
    if (meters < 1000.0) return "${meters.toInt()} m away"
    val km = meters / 1000.0
    return if (meters >= 10_000.0) "${km.toInt()} km away" else "${"%.1f".format(km)} km away"
}

fun formatLastSeen(updatedAt: Timestamp?, nowMs: Long = System.currentTimeMillis()): String {
    val updatedMs = updatedAt?.toDate()?.time ?: return "Waiting for update"
    val elapsed = (nowMs - updatedMs).coerceAtLeast(0L)
    if (elapsed < 30_000L) return "Live"
    val minutes = elapsed / 60_000L
    if (minutes < 1L) return "Last seen less than a minute ago"
    if (minutes < 60L) return "Last seen $minutes min ago"
    val hours = minutes / 60L
    if (hours < 24L) return "Last seen $hours hr ago"
    return "Last seen ${hours / 24L} days ago"
}
