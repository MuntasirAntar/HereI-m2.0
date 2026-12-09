package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CircleContact
import com.example.data.model.GeoPointPair
import com.example.data.model.LiveLocation
import com.example.data.model.LivePing
import com.example.data.model.ShareSettings
import com.example.data.model.UserProfile
import com.example.data.model.blockId
import com.example.data.model.connectionId
import com.example.data.model.distanceMeters
import com.example.data.model.isPingActive
import com.example.data.model.isShareActive
import com.example.data.model.sharingId
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

class HereIamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(uid: String): Flow<UserProfile?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, OperationType.GET, path)
                }
                throw (firestoreError ?: error)
            }
    }

    fun observeContactUids(uid: String): Flow<List<String>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "connections"
        return db.collection("connections")
            .whereArrayContains("userIds", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val userIds = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    userIds.firstOrNull { it != uid }
                }.distinct().sorted()
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw (firestoreError ?: error)
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCircleContacts(myUid: String): Flow<List<CircleContact>> {
        if (myUid.isBlank()) return flowOf(emptyList())
        return observeContactUids(myUid)
            .distinctUntilChanged()
            .flatMapLatest { contactUids ->
                if (contactUids.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val perContactFlows = contactUids.map { contactUid ->
                        observeSingleContact(myUid, contactUid)
                    }
                    combine(perContactFlows) { array ->
                        array.sortedBy { (it.profile?.displayName ?: "").lowercase() }
                    }
                }
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSingleContact(myUid: String, contactUid: String): Flow<CircleContact> {
        val profileFlow = db.collection("users").document(contactUid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fe = unwrapFirestoreException(error)
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == myUid) {
                    handleFirestoreError(fe ?: error, OperationType.GET, "users/$contactUid")
                }
                emit(null)
            }

        val inboundShareFlow = db.collection("sharing").document(sharingId(contactUid, myUid))
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(ShareSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fe = unwrapFirestoreException(error)
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == myUid) {
                    handleFirestoreError(fe ?: error, OperationType.GET, "sharing/${sharingId(contactUid, myUid)}")
                }
                emit(null)
            }

        val outboundShareFlow = db.collection("sharing").document(sharingId(myUid, contactUid))
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(ShareSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fe = unwrapFirestoreException(error)
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == myUid) {
                    handleFirestoreError(fe ?: error, OperationType.GET, "sharing/${sharingId(myUid, contactUid)}")
                }
                emit(null)
            }

        val pingFlow = db.collection("pings").document(sharingId(contactUid, myUid))
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(LivePing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.takeIf { isPingActive(it) }
            }
            .catch { error ->
                val fe = unwrapFirestoreException(error)
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == myUid) {
                    handleFirestoreError(fe ?: error, OperationType.GET, "pings/${sharingId(contactUid, myUid)}")
                }
                emit(null)
            }

        val shouldListenLocationFlow: Flow<Boolean> =
            combine(profileFlow, inboundShareFlow) { contactProfile, inboundShare ->
                contactProfile to inboundShare
            }
                .flatMapLatest { (contactProfile, inboundShare) ->
                    val paused = contactProfile?.sharingPaused != false
                    val activeNow = isShareActive(inboundShare) && !paused
                    if (!activeNow) {
                        flowOf(false)
                    } else {
                        val expiryMs = inboundShare?.expiresAt?.toDate()?.time
                        if (expiryMs == null) {
                            flowOf(true)
                        } else {
                            flow {
                                emit(true)
                                val waitMs = (expiryMs - System.currentTimeMillis() - 1_500L).coerceAtLeast(0L)
                                if (waitMs > 0L) delay(waitMs)
                                emit(false)
                            }
                        }
                    }
                }
                .distinctUntilChanged()

        val locationAndTrailFlow: Flow<Pair<LiveLocation?, List<GeoPointPair>>> =
            shouldListenLocationFlow
                .flatMapLatest { shouldListen ->
                    if (!shouldListen) {
                        flowOf(null to emptyList())
                    } else {
                        db.collection("locations").document(contactUid)
                            .snapshots()
                            .map { snap ->
                                if (snap.exists()) snap.toObject(LiveLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                else null
                            }
                            .scan(null as LiveLocation? to emptyList<GeoPointPair>()) { (_, prevTrail), nextLoc ->
                                if (nextLoc == null) {
                                    null to emptyList()
                                } else {
                                    val last = prevTrail.lastOrNull()
                                    val moved = last != null && distanceMeters(last.lat, last.lng, nextLoc.lat, nextLoc.lng) >= 1.0
                                    val nextTrail = when {
                                        moved -> (prevTrail + GeoPointPair(nextLoc.lat, nextLoc.lng)).takeLast(10)
                                        prevTrail.isEmpty() -> listOf(GeoPointPair(nextLoc.lat, nextLoc.lng))
                                        else -> prevTrail
                                    }
                                    nextLoc to nextTrail
                                }
                            }
                            .catch { error ->
                                val fe = unwrapFirestoreException(error)
                                if (fe == null && error is CancellationException) throw error
                                if (auth.currentUser?.uid == myUid) {
                                    handleFirestoreError(fe ?: error, OperationType.GET, "locations/$contactUid")
                                }
                                emit(null to emptyList())
                            }
                    }
                }

        return combine(
            profileFlow,
            inboundShareFlow,
            outboundShareFlow,
            pingFlow,
            locationAndTrailFlow
        ) { profile, inbound, outbound, ping, (location, trail) ->
            CircleContact(
                uid = contactUid,
                profile = profile,
                sharingWithMe = inbound,
                sharingWithThem = outbound,
                location = location,
                ping = ping,
                trail = trail
            )
        }
    }

    suspend fun createProfile(
        displayName: String,
        username: String,
        photoUrl: String?
    ): Result<Unit> {
        val normalizedName = displayName.trim()
        val normalizedUsername = username.trim().lowercase()
        if (normalizedName.isEmpty() || normalizedName.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be between 1 and 60 characters."))
        }
        if (!Regex("^[a-z0-9_]{3,24}$").matches(normalizedUsername)) {
            return Result.failure(IllegalArgumentException("Username must be 3–24 characters and use only letters, numbers, or underscores."))
        }
        val safePhotoUrl = photoUrl?.takeIf { it.startsWith("https://") && it.length <= 501 }
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val usernameRef = db.collection("usernames").document(normalizedUsername)
            path = userRef.path
            db.runTransaction { transaction ->
                val currentProfile = transaction.get(userRef)
                if (currentProfile.exists()) return@runTransaction
                val existingUsername = transaction.get(usernameRef)
                if (existingUsername.exists()) {
                    throw IllegalStateException("That username is already taken. Try another one.")
                }
                transaction.set(
                    userRef,
                    mapOf(
                        "displayName" to normalizedName,
                        "username" to normalizedUsername,
                        "photoURL" to safePhotoUrl,
                        "sharingPaused" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    usernameRef,
                    mapOf(
                        "uid" to uid,
                        "username" to normalizedUsername
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(displayName: String): Result<Unit> {
        val trimmed = displayName.trim()
        if (trimmed.isEmpty() || trimmed.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be between 1 and 60 characters."))
        }
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setSharingPaused(paused: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val locationRef = db.collection("locations").document(uid)
            path = userRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "sharingPaused" to paused,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (paused) {
                batch.delete(locationRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyLocation(location: LiveLocation, expiresAt: Timestamp?): Result<Unit> {
        var path = "locations"
        return try {
            val uid = requireUserId()
            val ref = db.collection("locations").document(uid)
            path = ref.path
            ref.set(
                mapOf(
                    "lat" to location.lat.coerceIn(-90.0, 90.0),
                    "lng" to location.lng.coerceIn(-180.0, 180.0),
                    "accuracy" to location.accuracy.coerceAtLeast(0.0),
                    "speed" to location.speed?.takeIf { it >= 0.0 },
                    "heading" to location.heading?.takeIf { it in 0.0..360.0 },
                    "battery" to location.battery?.takeIf { it in 0.0..1.0 },
                    "expiresAt" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearMyLocation(): Result<Unit> {
        var path = "locations"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            val ref = db.collection("locations").document(uid)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setShareForContact(
        viewerUid: String,
        enabled: Boolean,
        expiresAt: Timestamp?,
        sos: Boolean = false
    ): Result<Unit> {
        if (viewerUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Contact ID is required."))
        }
        var path = "sharing"
        return try {
            val uid = requireUserId()
            val ref = db.collection("sharing").document(sharingId(uid, viewerUid))
            path = ref.path
            ref.set(
                mapOf(
                    "ownerUid" to uid,
                    "viewerUid" to viewerUid,
                    "enabled" to enabled,
                    "expiresAt" to if (enabled) expiresAt else null,
                    "sos" to if (enabled) sos else false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun triggerSosForCircle(contactUids: List<String>, currentlyPaused: Boolean): Result<Unit> {
        if (contactUids.isEmpty()) {
            return Result.failure(IllegalStateException("Add at least one contact before using SOS."))
        }
        var path = "sharing"
        return try {
            val uid = requireUserId()
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 60L * 60_000L - 10_000L))
            val batch = db.batch()
            if (currentlyPaused) {
                batch.update(
                    db.collection("users").document(uid),
                    mapOf("sharingPaused" to false, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            contactUids.forEach { contactUid ->
                val ref = db.collection("sharing").document(sharingId(uid, contactUid))
                path = ref.path
                batch.set(
                    ref,
                    mapOf(
                        "ownerUid" to uid,
                        "viewerUid" to contactUid,
                        "enabled" to true,
                        "expiresAt" to expiresAt,
                        "sos" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendPing(
        viewerUid: String,
        location: LiveLocation,
        durationMinutes: Int = 5
    ): Result<Unit> {
        var path = "pings"
        return try {
            val uid = requireUserId()
            val ref = db.collection("pings").document(sharingId(uid, viewerUid))
            path = ref.path
            val safeMinutes = durationMinutes.coerceIn(1, 480)
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + safeMinutes * 60_000L - 10_000L))
            ref.set(
                mapOf(
                    "ownerUid" to uid,
                    "viewerUid" to viewerUid,
                    "lat" to location.lat.coerceIn(-90.0, 90.0),
                    "lng" to location.lng.coerceIn(-180.0, 180.0),
                    "accuracy" to location.accuracy.coerceAtLeast(0.0),
                    "speed" to location.speed?.takeIf { it >= 0.0 },
                    "heading" to location.heading?.takeIf { it in 0.0..360.0 },
                    "battery" to location.battery?.takeIf { it in 0.0..1.0 },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiresAt
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createInvite(): Result<String> {
        var path = "invites"
        return try {
            val uid = requireUserId()
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val code = buildString(8) {
                repeat(8) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
            }
            val inviteRef = db.collection("invites").document(code)
            path = inviteRef.path
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60_000L - 60_000L))
            db.runTransaction { transaction ->
                val current = transaction.get(inviteRef)
                if (current.exists()) {
                    throw IllegalStateException("A rare code collision occurred. Please create another invite.")
                }
                transaction.set(
                    inviteRef,
                    mapOf(
                        "code" to code,
                        "fromUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to expiresAt,
                        "used" to false
                    )
                )
            }.await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCircleWithInvite(rawCode: String): Result<Unit> {
        val code = rawCode.trim().uppercase()
        if (!Regex("^[A-HJ-NP-Z2-9]{8}$").matches(code)) {
            return Result.failure(IllegalArgumentException("Enter the 8-character invite code."))
        }
        var path = "invites/$code"
        return try {
            val uid = requireUserId()
            val inviteRef = db.collection("invites").document(code)
            db.runTransaction { transaction ->
                val inviteSnapshot = transaction.get(inviteRef)
                if (!inviteSnapshot.exists()) {
                    throw IllegalStateException("That invite code doesn't exist or has expired.")
                }
                val used = inviteSnapshot.getBoolean("used") == true
                if (used) throw IllegalStateException("That invite has already been used.")
                val expiresAt = inviteSnapshot.getTimestamp("expiresAt")
                if (expiresAt == null || expiresAt.toDate().time <= System.currentTimeMillis()) {
                    throw IllegalStateException("That invite has expired.")
                }
                val fromUid = inviteSnapshot.getString("fromUid")
                    ?: throw IllegalStateException("Invalid invite record.")
                if (fromUid == uid) throw IllegalStateException("You can't join your own invite.")

                val connId = connectionId(uid, fromUid)
                val connectionRef = db.collection("connections").document(connId)
                val firstBlockRef = db.collection("blocks").document(blockId(uid, fromUid))

                path = connectionRef.path
                val connectionSnapshot = transaction.get(connectionRef)
                path = firstBlockRef.path
                val firstBlockSnap = transaction.get(firstBlockRef)
                if (connectionSnapshot.exists()) throw IllegalStateException("You're already connected.")
                if (firstBlockSnap.exists()) {
                    throw IllegalStateException("This invite can't be accepted.")
                }

                path = connectionRef.path
                transaction.set(
                    connectionRef,
                    mapOf(
                        "userIds" to listOf(uid, fromUid).sorted(),
                        "inviteCode" to code,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    inviteRef,
                    mapOf(
                        "used" to true,
                        "usedBy" to uid,
                        "usedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeOrBlockContact(contactUid: String, shouldBlock: Boolean): Result<Unit> {
        var path = "connections"
        return try {
            val uid = requireUserId()
            val connRef = db.collection("connections").document(connectionId(uid, contactUid))
            path = connRef.path
            val batch = db.batch()
            batch.delete(connRef)
            batch.delete(db.collection("sharing").document(sharingId(uid, contactUid)))
            batch.delete(db.collection("sharing").document(sharingId(contactUid, uid)))
            batch.delete(db.collection("pings").document(sharingId(uid, contactUid)))
            batch.delete(db.collection("pings").document(sharingId(contactUid, uid)))
            if (shouldBlock) {
                batch.set(
                    db.collection("blocks").document(blockId(uid, contactUid)),
                    mapOf(
                        "blockerUid" to uid,
                        "blockedUid" to contactUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(username: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val connectionSnap = db.collection("connections")
                .whereArrayContains("userIds", uid)
                .get()
                .await()

            for (connection in connectionSnap.documents) {
                val userIds = (connection.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                val otherUid = userIds.firstOrNull { it != uid } ?: continue
                val batch = db.batch()
                batch.delete(connection.reference)
                batch.delete(db.collection("sharing").document(sharingId(uid, otherUid)))
                batch.delete(db.collection("sharing").document(sharingId(otherUid, uid)))
                batch.delete(db.collection("pings").document(sharingId(uid, otherUid)))
                batch.delete(db.collection("pings").document(sharingId(otherUid, uid)))
                batch.commit().await()
            }

            val invites = db.collection("invites").whereEqualTo("fromUid", uid).get().await().documents
            val sharing = db.collection("sharing").whereEqualTo("ownerUid", uid).get().await().documents
            val blocks = db.collection("blocks").whereEqualTo("blockerUid", uid).get().await().documents
            val owned = invites + sharing + blocks
            owned.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            val finalBatch = db.batch()
            finalBatch.delete(db.collection("locations").document(uid))
            if (username.isNotBlank()) {
                finalBatch.delete(db.collection("usernames").document(username))
            }
            path = "users/$uid"
            finalBatch.delete(db.collection("users").document(uid))
            finalBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
