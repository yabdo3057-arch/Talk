package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.functions.functions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TalkStageRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing TalkStage.")

    private fun sanitizeDisplayName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return when {
            cleaned.length < 2 -> "TalkStage Member"
            cleaned.length > 40 -> cleaned.take(40)
            else -> cleaned
        }
    }

    private fun sanitizeHandle(raw: String?, uid: String): String {
        val base = raw.orEmpty()
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .take(24)
        return if (base.length >= 2) base else "pal_${uid.take(8).lowercase()}"
    }

    private fun sanitizeOptionalUrl(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }?.take(45000)

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // -------------------------------------------------------------------------
    // 1. PUBLIC PROFILES
    // -------------------------------------------------------------------------

    /**
     * Creates / refreshes the signed-in user's public profile.
     * Never blocks sign-in for more than 10 seconds: if Firestore is unreachable the UI opens
     * with a temporary local profile (nothing is written, the rules stay authoritative).
     */
    suspend fun ensureUserProfile(
        displayName: String?,
        photoUrl: String?,
        isPlatformOwner: Boolean = false
    ): Result<PublicProfile> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            kotlinx.coroutines.withTimeout(10_000L) {
                ensureUserProfileInternal(displayName, photoUrl, isPlatformOwner)
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            Result.success(temporaryProfile(uid, displayName, photoUrl, isPlatformOwner))
        }
    }

    private fun temporaryProfile(
        uid: String,
        displayName: String?,
        photoUrl: String?,
        isPlatformOwner: Boolean
    ): PublicProfile {
        val name = if (isPlatformOwner) OWNER_NICKNAME
            else sanitizeDisplayName(displayName).let { if (isReservedNickname(it)) "Member" else it }
        val handle = if (isPlatformOwner) OWNER_NICKNAME.lowercase()
            else sanitizeHandle(displayName, uid).let { if (isReservedNickname(it)) "member_${uid.take(6)}" else it }
        return PublicProfile(
            id = uid,
            userId = uid,
            displayName = name,
            handle = handle,
            nickname = "",
            nicknameRegistered = false,
            authorityTier = if (isPlatformOwner) "owner" else "member",
            staffTitle = if (isPlatformOwner) OWNER_DEFAULT_TITLE else "",
            crownLevel = 0L,
            crownPoints = 0L,
            coinBalance = if (isPlatformOwner) 100000L else 500L,
            bio = if (isPlatformOwner) "Platform Owner & Founder of TalkStage." else "Hanging out on TalkStage live rooms.",
            photoUrl = sanitizeOptionalUrl(photoUrl),
            status = UserStatus.ONLINE.key,
            discoverable = true,
            roomsHostedCount = 0L
        )
    }

    private suspend fun ensureUserProfileInternal(
        displayName: String?,
        photoUrl: String?,
        isPlatformOwner: Boolean = false
    ): Result<PublicProfile> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "publicProfiles/$uid"
        return try {
            val docRef = db.collection("publicProfiles").document(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    PublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    val updates = mutableMapOf<String, Any>(
                        "status" to UserStatus.ONLINE.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isPlatformOwner) {
                        updates["authorityTier"] = "owner"
                        if (existing.displayName != OWNER_NICKNAME) {
                            updates["displayName"] = OWNER_NICKNAME
                            updates["handle"] = OWNER_NICKNAME.lowercase()
                        }
                        if (existing.staffTitle.isBlank()) {
                            updates["staffTitle"] = OWNER_DEFAULT_TITLE
                        }
                        if (existing.coinBalance < 50000L) {
                            updates["coinBalance"] = 100000L
                        }
                    }
                    docRef.update(updates).await()
                    return Result.success(
                        existing.copy(
                            status = UserStatus.ONLINE.key,
                            authorityTier = if (isPlatformOwner) "owner" else existing.authorityTier,
                            staffTitle = if (isPlatformOwner && existing.staffTitle.isBlank()) OWNER_DEFAULT_TITLE else existing.staffTitle,
                            coinBalance = if (isPlatformOwner && existing.coinBalance < 50000L) 100000L else existing.coinBalance
                        )
                    )
                }
            }

            val cleanName = if (isPlatformOwner) OWNER_NICKNAME
                else sanitizeDisplayName(displayName).let { if (isReservedNickname(it)) "Member" else it }
            val cleanHandle = if (isPlatformOwner) OWNER_NICKNAME.lowercase()
                else sanitizeHandle(displayName, uid).let { if (isReservedNickname(it)) "member_${uid.take(6)}" else it }
            val cleanPhoto = sanitizeOptionalUrl(photoUrl)

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "nickname" to "",
                "nicknameRegistered" to false,
                "authorityTier" to if (isPlatformOwner) "owner" else "member",
                "staffTitle" to if (isPlatformOwner) OWNER_DEFAULT_TITLE else "",
                "crownLevel" to 0L,
                "crownPoints" to 0L,
                "coinBalance" to if (isPlatformOwner) 100000L else 500L,
                "bio" to if (isPlatformOwner) "Platform Owner & Founder of TalkStage." else "Hanging out on TalkStage live rooms.",
                "photoUrl" to cleanPhoto,
                "status" to UserStatus.ONLINE.key,
                "discoverable" to true,
                "roomsHostedCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                PublicProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: PublicProfile(
                id = uid,
                userId = uid,
                displayName = cleanName,
                handle = cleanHandle,
                nickname = "",
                nicknameRegistered = false,
                authorityTier = if (isPlatformOwner) "owner" else "member",
                staffTitle = if (isPlatformOwner) OWNER_DEFAULT_TITLE else "",
                crownLevel = 0L,
                crownPoints = 0L,
                coinBalance = if (isPlatformOwner) 100000L else 500L,
                bio = if (isPlatformOwner) "Platform Owner & Founder of TalkStage." else "Hanging out on TalkStage live rooms.",
                photoUrl = cleanPhoto,
                status = UserStatus.ONLINE.key,
                discoverable = true,
                roomsHostedCount = 0L
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun registerMyNickname(
        rawNickname: String,
        allowShortRare: Boolean
    ): Result<String> {
        val trimmed = rawNickname.trim()
        val errorMsg = NicknameValidator.validateMessage(trimmed, allowShortRare)
        if (errorMsg != null) return Result.failure(IllegalArgumentException(errorMsg))

        val lower = trimmed.lowercase()
        val path = "nicknames/$lower"
        return try {
            val uid = requireUserId()
            val nickRef = db.collection("nicknames").document(lower)
            val existing = nickRef.get().await()
            if (existing.exists()) {
                val holder = existing.getString("ownerUid").orEmpty()
                if (holder.isNotEmpty() && holder != uid) {
                    return Result.failure(IllegalStateException("Nickname \"$trimmed\" is already taken. Try another English nickname."))
                }
            } else {
                nickRef.set(
                    mapOf(
                        "nickname" to trimmed,
                        "lowerNickname" to lower,
                        "ownerUid" to uid,
                        "isRareShort" to (trimmed.length <= 3),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("publicProfiles").document(uid).update(
                mapOf(
                    "nickname" to trimmed,
                    "displayName" to trimmed,
                    "handle" to lower,
                    "nicknameRegistered" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(trimmed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun mintAndAssignRareNickname(
        rawNickname: String,
        targetUserId: String
    ): Result<String> {
        val trimmed = rawNickname.trim()
        val errorMsg = NicknameValidator.validateMessage(trimmed, allowShortRare = true)
        if (errorMsg != null) return Result.failure(IllegalArgumentException(errorMsg))

        val lower = trimmed.lowercase()
        val path = "nicknames/$lower"
        return try {
            val uid = requireUserId()
            val nickRef = db.collection("nicknames").document(lower)
            val existing = nickRef.get().await()
            if (existing.exists()) {
                nickRef.update(
                    mapOf(
                        "nickname" to trimmed,
                        "ownerUid" to targetUserId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                nickRef.set(
                    mapOf(
                        "nickname" to trimmed,
                        "lowerNickname" to lower,
                        "ownerUid" to targetUserId,
                        "isRareShort" to (trimmed.length <= 3),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (targetUserId.isNotBlank()) {
                db.collection("publicProfiles").document(targetUserId).update(
                    mapOf(
                        "nickname" to trimmed,
                        "displayName" to trimmed,
                        "handle" to lower,
                        "nicknameRegistered" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(trimmed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllNicknames(currentUserId: String): Flow<List<NicknameClaim>> = flow {
        val path = "nicknames"
        emitAll(
            db.collection("nicknames")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NicknameClaim::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<NicknameClaim> { it.isRareShort }
                            .thenBy { it.nickname.length }
                            .thenBy { it.lowerNickname }
                    )
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    /**
     * Coins can no longer be minted by the client (Firestore rules block it).
     * TODO: implement Google Play Billing, then verify the purchase token in a Cloud Function
     * that credits the coins server-side.
     */
    @Suppress("UNUSED_PARAMETER")
    suspend fun rechargeMyCoins(amount: Long): Result<Long> =
        Result.failure(IllegalStateException("Coin purchases are not available yet."))

    suspend fun grantCoinsToUser(targetUserId: String, amount: Long): Result<Long> {
        val path = "publicProfiles/$targetUserId"
        return try {
            requireUserId()
            require(amount in 1L..1_000_000L) { "Invalid coin grant amount." }
            val ref = db.collection("publicProfiles").document(targetUserId)
            val snap = ref.get().await()
            val current = snap.getLong("coinBalance") ?: 500L
            val next = (current + amount).coerceAtMost(100_000_000L)
            ref.update(
                mapOf(
                    "coinBalance" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(userId: String): Flow<PublicProfile?> = flow {
        val path = "publicProfiles/$userId"
        emitAll(
            db.collection("publicProfiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PublicProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeDiscoverableProfiles(currentUserId: String): Flow<List<PublicProfile>> = flow {
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    suspend fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        status: UserStatus
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "publicProfiles/$uid"
        return try {
            val cleanName = displayName.trim()
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            val cleanBio = bio.trim()
            require(cleanName.length in 2..40) { "Display name must be 2 to 40 characters." }
            require(cleanHandle.length in 2..30) { "Handle must be 2 to 30 letters, numbers, or underscores." }
            require(cleanBio.length <= 180) { "Bio must be 180 characters or fewer." }

            db.collection("publicProfiles").document(uid)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "status" to status.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyStatus(status: UserStatus): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "publicProfiles/$uid"
        return try {
            db.collection("publicProfiles").document(uid)
                .update(
                    mapOf(
                        "status" to status.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyDiscoverable(discoverable: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "publicProfiles/$uid"
        return try {
            db.collection("publicProfiles").document(uid)
                .update(
                    mapOf(
                        "discoverable" to discoverable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyPhotoUrl(photoUrl: String?, activeRoomId: String? = null): Result<Unit> {
        var path = "publicProfiles"
        return try {
            val uid = requireUserId()
            val cleanPhoto = sanitizeOptionalUrl(photoUrl) ?: ""
            path = "publicProfiles/$uid"
            db.collection("publicProfiles").document(uid)
                .update(
                    mapOf(
                        "photoUrl" to cleanPhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            if (!activeRoomId.isNullOrBlank()) {
                val participantRef = db.collection("rooms").document(activeRoomId)
                    .collection("participants").document(uid)
                if (participantRef.get().await().exists()) {
                    path = "rooms/$activeRoomId/participants/$uid"
                    participantRef.update(
                        mapOf(
                            "photoUrl" to cleanPhoto,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // 2. PALS & BLOCKED USERS
    // -------------------------------------------------------------------------

    fun observePals(userId: String): Flow<List<PalEntry>> = flow {
        val path = "users/$userId/pals"
        emitAll(
            db.collection("users").document(userId).collection("pals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PalEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addPal(target: PublicProfile): Result<Unit> {
        var path = "users/unknown/pals/${target.userId}"
        return try {
            val uid = requireUserId()
            require(target.userId.isNotBlank() && target.userId != uid) { "Cannot add yourself as a Pal." }
            val docRef = db.collection("users").document(uid).collection("pals").document(target.userId)
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "palUserId" to target.userId,
                "displayName" to sanitizeDisplayName(target.displayName),
                "handle" to sanitizeHandle(target.handle, target.userId),
                "photoUrl" to sanitizeOptionalUrl(target.photoUrl),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPalFromParticipant(participant: RoomParticipant): Result<Unit> {
        val profile = PublicProfile(
            id = participant.userId,
            userId = participant.userId,
            displayName = participant.displayName,
            handle = sanitizeHandle(participant.displayName, participant.userId),
            photoUrl = participant.photoUrl
        )
        return addPal(profile)
    }

    suspend fun removePal(palUserId: String): Result<Unit> {
        var path = "users/unknown/pals/$palUserId"
        return try {
            val uid = requireUserId()
            require(palUserId.isNotBlank()) { "Invalid Pal ID." }
            val docRef = db.collection("users").document(uid).collection("pals").document(palUserId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val path = "users/$userId/blockedUsers"
        emitAll(
            db.collection("users").document(userId).collection("blockedUsers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlockedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun blockUser(targetUserId: String, targetDisplayName: String): Result<Unit> {
        var path = "users/unknown/blockedUsers/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Cannot block yourself." }
            val docRef = db.collection("users").document(uid)
                .collection("blockedUsers").document(targetUserId)
            path = docRef.path
            val payload = mapOf(
                "blockedUserId" to targetUserId,
                "displayName" to sanitizeDisplayName(targetDisplayName),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        var path = "users/unknown/blockedUsers/$blockedUserId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("blockedUsers").document(blockedUserId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            require(targetType in listOf("room", "user", "message")) { "Invalid report target." }
            require(targetId.isNotBlank() && targetId.length <= 128) { "Invalid target ID." }
            require(cleanReason.length in 3..200) { "Please enter a brief reason (3-200 chars)." }

            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "reason" to cleanReason,
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // 3. LIVE CHAT ROOMS
    // -------------------------------------------------------------------------

    fun observePublicRooms(currentUserId: String): Flow<List<ChatRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.roomStatus == "live" }
                        .sortedWith(
                            compareByDescending<ChatRoom> { it.featured }
                                .thenByDescending { it.memberCount }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeMyHostedRooms(currentUserId: String): Flow<List<ChatRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("hostId", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeRoom(roomId: String, currentUserId: String): Flow<ChatRoom?> = flow {
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ChatRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(currentUserId, OperationType.GET, path)
        )
    }

    suspend fun createRoom(
        hostProfile: PublicProfile?,
        title: String,
        topic: String,
        category: RoomCategory,
        country: PaltalkCountry = PaltalkCountry.GLOBAL,
        ageRating: RoomAgeRating = RoomAgeRating.G,
        visibility: String,
        roomCode: String?,
        maxStageSeats: Long,
        isPlatformOwner: Boolean = false
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanTopic = topic.trim()
            val cleanVis = if (visibility == "private") "private" else "public"
            val cleanCode = if (cleanVis == "private") roomCode?.trim()?.take(12)?.takeIf { it.isNotEmpty() } else null
            val seats = maxStageSeats.coerceIn(2L, 8L)

            require(cleanTitle.length in 3..60) { "Room title must be 3 to 60 characters." }
            require(cleanTopic.length <= 140) { "Room topic must be 140 characters or fewer." }

            val hostName = sanitizeDisplayName(hostProfile?.effectiveNickname ?: auth.currentUser?.displayName)
            val hostPhoto = sanitizeOptionalUrl(hostProfile?.photoUrl ?: auth.currentUser?.photoUrl?.toString())
            val effectiveTier = when {
                isPlatformOwner || hostProfile?.authorityTier == "owner" -> "owner"
                hostProfile?.authorityTier == "admin" -> "admin"
                else -> "member"
            }
            val effectiveTitle = when (effectiveTier) {
                "owner" -> hostProfile?.staffTitle?.ifBlank { OWNER_DEFAULT_TITLE } ?: OWNER_DEFAULT_TITLE
                "admin" -> hostProfile?.staffTitle?.ifBlank { "ADMIN" } ?: "ADMIN"
                else -> ""
            }
            val effectiveRole = if (effectiveTier == "owner") "owner" else "host"

            val roomRef = db.collection("rooms").document()
            path = roomRef.path
            val roomId = roomRef.id

            val roomPayload = mutableMapOf<String, Any?>(
                "hostId" to uid,
                "hostName" to hostName,
                "hostPhotoUrl" to hostPhoto,
                "title" to cleanTitle,
                "topic" to cleanTopic,
                "category" to category.label,
                "country" to country.label,
                "ageRating" to ageRating.code,
                "bannerKey" to category.defaultBanner,
                "visibility" to cleanVis,
                "roomCode" to cleanCode,
                "roomStatus" to "live",
                "maxStageSeats" to seats,
                "memberCount" to 1L,
                "stageCount" to 1L,
                "camCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            roomRef.set(roomPayload).await()

            // Place host onto Stage Seat 1 immediately with full Paltalk identity
            val participantRef = roomRef.collection("participants").document(uid)
            val participantPayload = mutableMapOf<String, Any?>(
                "roomId" to roomId,
                "roomHostId" to uid,
                "userId" to uid,
                "displayName" to hostName,
                "photoUrl" to hostPhoto,
                "role" to effectiveRole,
                "authorityTier" to effectiveTier,
                "staffTitle" to effectiveTitle,
                "nameColor" to NameDyeColor.fromKey(hostProfile?.nameColor).key,
                "flair" to (hostProfile?.flair?.trim()?.take(16) ?: ""),
                "crownLevel" to (hostProfile?.crownLevel ?: 0L).coerceIn(0L, 5L),
                "crownPoints" to (hostProfile?.crownPoints ?: 0L).coerceAtLeast(0L),
                "onStage" to true,
                "micActive" to false,
                "camActive" to false,
                "handRaised" to false,
                "micQueueOrder" to 0L,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            participantRef.set(participantPayload).await()

            // Welcome system message
            val msgRef = roomRef.collection("messages").document()
            val msgPayload = mapOf(
                "roomId" to roomId,
                "senderId" to uid,
                "senderName" to hostName,
                "senderRole" to effectiveRole,
                "messageType" to "system",
                "text" to "$hostName opened the live stage. Welcome to $cleanTitle!",
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            // Increment hosted count on profile if it exists
            runCatching {
                db.collection("publicProfiles").document(uid)
                    .update(
                        mapOf(
                            "roomsHostedCount" to FieldValue.increment(1L),
                            "status" to UserStatus.ON_AIR.key,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun endRoom(roomId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "roomStatus" to "ended",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // 4. ROOM PARTICIPANTS & STAGE MANAGEMENT
    // -------------------------------------------------------------------------

    fun observeRoomParticipants(roomId: String, currentUserId: String): Flow<List<RoomParticipant>> = flow {
        val path = "rooms/$roomId/participants"
        emitAll(
            db.collection("rooms").document(roomId).collection("participants")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomParticipant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        // Classic Paltalk strict hierarchy:
                        // 1. Sovereign Owner -> 2. Red Paltalk Management/Admins -> 3. Crown Level (Lv.5..1)
                        // -> 4. Name Dye Color (Purple > Blue > Green > Default) -> 5. Crown Points -> 6. Host / Stage -> 7. Join time
                        compareByDescending<RoomParticipant> { it.authorityTier == "owner" || it.role == "owner" }
                            .thenByDescending { it.authorityTier == "admin" || it.role == "admin" }
                            .thenByDescending { it.crownLevel }
                            .thenByDescending { NameDyeColor.fromKey(it.nameColor).sortPriority }
                            .thenByDescending { it.crownPoints }
                            .thenByDescending { it.role == "host" }
                            .thenByDescending { it.onStage }
                            .thenByDescending { it.handRaised }
                            .thenBy { it.joinedAt ?: Timestamp(0, 0) }
                    )
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeRoomStaff(roomId: String, currentUserId: String): Flow<List<RoomStaffEntry>> = flow {
        val path = "rooms/$roomId/staff"
        emitAll(
            db.collection("rooms").document(roomId).collection("staff")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomStaffEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeRoomRestrictions(roomId: String, currentUserId: String): Flow<List<RoomRestriction>> = flow {
        val path = "rooms/$roomId/restrictions"
        emitAll(
            db.collection("rooms").document(roomId).collection("restrictions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomRestriction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    /** Sets a member's room rank: "admin", "superAdmin", or "" to remove. Host / owner only. */
    suspend fun setRoomRank(roomId: String, targetUserId: String, rank: String): Result<Unit> {
        val path = "rooms/$roomId/staff/$targetUserId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomId)
                .collection("staff").document(targetUserId)
            if (rank.isBlank()) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to targetUserId,
                        "rank" to rank,
                        "assignedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /** Red dot: restrict voice / video / text for a member. All false removes the red dot. */
    suspend fun setRestriction(
        roomId: String,
        targetUserId: String,
        voice: Boolean,
        video: Boolean,
        text: Boolean
    ): Result<Unit> {
        val path = "rooms/$roomId/restrictions/$targetUserId"
        return try {
            val uid = requireUserId()
            val room = db.collection("rooms").document(roomId)
            val ref = room.collection("restrictions").document(targetUserId)
            if (!voice && !video && !text) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to targetUserId,
                        "voice" to voice,
                        "video" to video,
                        "text" to text,
                        "byUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                // Switch off whatever was just restricted (best effort; the rules also block turning it on).
                val cutOff = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (voice) cutOff["micActive"] = false
                if (video) cutOff["camActive"] = false
                if (cutOff.size > 1) {
                    try {
                        room.collection("participants").document(targetUserId).update(cutOff).await()
                    } catch (_: Exception) {
                        // not on stage or no permission: nothing to switch off
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /** Bounce: remove the member and block them from rejoining for 24 hours. */
    suspend fun bounceParticipant(roomId: String, targetUserId: String): Result<Unit> {
        val path = "rooms/$roomId/bounces/$targetUserId"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(roomId)
                .collection("bounces").document(targetUserId)
                .set(
                    mapOf(
                        "userId" to targetUserId,
                        "byUid" to uid,
                        // Under 24h so the rules' server-time limit holds even with clock skew.
                        "expiresAt" to Timestamp(java.util.Date(System.currentTimeMillis() + 23L * 60L * 60L * 1000L)),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            kickParticipantFromRoom(roomId, targetUserId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /** Paltalk "remove all hands": lowers every raised hand, one by one so one failure cannot block the rest. */
    suspend fun lowerAllHands(roomId: String): Result<Unit> {
        val path = "rooms/$roomId/participants"
        return try {
            requireUserId()
            val snapshot = db.collection("rooms").document(roomId)
                .collection("participants")
                .whereEqualTo("roomId", roomId)
                .whereEqualTo("handRaised", true)
                .get()
                .await()
            for (doc in snapshot.documents) {
                try {
                    doc.reference.update(
                        mapOf(
                            "handRaised" to false,
                            "micQueueOrder" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // skip members we may not moderate
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        room: ChatRoom,
        profile: PublicProfile?,
        isPlatformOwner: Boolean = false,
        myStaffRole: StaffRole? = null,
        entryNicknameOverride: String? = null,
        disguiseAsMember: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/${room.id}/participants/$uid"
        return try {
            val roomRef = db.collection("rooms").document(room.id)
            val participantRef = roomRef.collection("participants").document(uid)
            val existing = participantRef.get().await()

            val useDisguise = isPlatformOwner && disguiseAsMember
            val customAlias = entryNicknameOverride?.trim()?.take(40).orEmpty()
            val myName = when {
                isPlatformOwner && customAlias.isNotEmpty() -> customAlias
                else -> (profile?.effectiveNickname ?: auth.currentUser?.displayName ?: "Member")
                    .trim().take(40).ifEmpty { "Member" }
            }
            val myPhoto = if (profile != null) {
                sanitizeOptionalUrl(profile.photoUrl)
            } else {
                sanitizeOptionalUrl(auth.currentUser?.photoUrl?.toString())
            }
            val isHost = room.hostId == uid
            val effectiveTier = when {
                useDisguise -> "member"
                isPlatformOwner -> "owner"
                myStaffRole != null || profile?.authorityTier == "admin" -> "admin"
                else -> "member"
            }
            val effectiveStaffTitle = when {
                useDisguise -> ""
                isPlatformOwner -> profile?.staffTitle?.ifBlank { OWNER_DEFAULT_TITLE } ?: OWNER_DEFAULT_TITLE
                myStaffRole != null -> myStaffRole.jobTitle.ifBlank { myStaffRole.role.uppercase() }
                profile?.authorityTier == "admin" -> profile.staffTitle.ifBlank { "ADMIN" }
                else -> ""
            }
            val effectiveRole = when {
                useDisguise -> if (isHost) "host" else "listener"
                isPlatformOwner -> "owner"
                isHost -> "host"
                else -> "listener"
            }
            val crownLevel = if (useDisguise) 0L else (profile?.crownLevel ?: 0L)
            val crownPoints = profile?.crownPoints ?: 0L
            val nameColor = NameDyeColor.fromKey(profile?.nameColor).key
            val flair = if (useDisguise) "" else (profile?.flair?.trim()?.take(16) ?: "")

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to myName,
                    "photoUrl" to myPhoto,
                    "role" to effectiveRole,
                    "authorityTier" to effectiveTier,
                    "staffTitle" to effectiveStaffTitle,
                    "nameColor" to nameColor,
                    "flair" to flair,
                    "crownLevel" to crownLevel,
                    "crownPoints" to crownPoints,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.toMutableMap()
                participantRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "roomId" to room.id,
                    "roomHostId" to room.hostId,
                    "userId" to uid,
                    "displayName" to myName,
                    "photoUrl" to myPhoto,
                    "role" to effectiveRole,
                    "authorityTier" to effectiveTier,
                    "staffTitle" to effectiveStaffTitle,
                    "nameColor" to nameColor,
                    "flair" to flair,
                    "crownLevel" to crownLevel,
                    "crownPoints" to crownPoints,
                    "onStage" to isHost,
                    "micActive" to false,
                    "camActive" to false,
                    "handRaised" to false,
                    "micQueueOrder" to 0L,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                participantRef.set(payload).await()

                // Sync room live counts safely
                syncRoomCounters(room.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/$roomId/participants/$uid"
        return try {
            db.collection("rooms").document(roomId)
                .collection("participants").document(uid)
                .delete()
                .await()
            syncRoomCounters(roomId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyStageState(
        roomId: String,
        currentParticipant: RoomParticipant,
        onStage: Boolean,
        micActive: Boolean,
        camActive: Boolean,
        handRaised: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/$roomId/participants/$uid"
        return try {
            val nextRole = when {
                currentParticipant.role == "owner" || currentParticipant.authorityTier == "owner" -> "owner"
                currentParticipant.role == "host" -> "host"
                onStage -> "speaker"
                else -> "listener"
            }
            val effectiveMic = if (onStage) micActive else false
            val effectiveCam = if (onStage) camActive else false
            val effectiveHand = if (onStage) false else handRaised

            db.collection("rooms").document(roomId)
                .collection("participants").document(uid)
                .update(
                    mapOf(
                        "role" to nextRole,
                        "onStage" to onStage,
                        "micActive" to effectiveMic,
                        "camActive" to effectiveCam,
                        "handRaised" to effectiveHand,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            syncRoomCounters(roomId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderateParticipant(
        roomId: String,
        targetUserId: String,
        onStage: Boolean,
        micActive: Boolean = false
    ): Result<Unit> {
        val path = "rooms/$roomId/participants/$targetUserId"
        return try {
            requireUserId()
            val role = if (onStage) "speaker" else "listener"
            db.collection("rooms").document(roomId)
                .collection("participants").document(targetUserId)
                .update(
                    mapOf(
                        "role" to role,
                        "onStage" to onStage,
                        "micActive" to (if (onStage) micActive else false),
                        "camActive" to false,
                        "handRaised" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            syncRoomCounters(roomId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMicQueueOrder(
        roomId: String,
        targetUserId: String,
        handRaised: Boolean,
        micQueueOrder: Long
    ): Result<Unit> {
        val path = "rooms/$roomId/participants/$targetUserId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .collection("participants").document(targetUserId)
                .update(
                    mapOf(
                        "handRaised" to handRaised,
                        "micQueueOrder" to micQueueOrder.coerceIn(0L, 1_000_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncRoomCounters(roomId: String) {
        runCatching {
            val roomRef = db.collection("rooms").document(roomId)
            val snap = roomRef.collection("participants")
                .whereEqualTo("roomId", roomId)
                .get()
                .await()
            val members = snap.documents.size.toLong().coerceIn(0L, 10000L)
            val onStage = snap.documents.count { it.getBoolean("onStage") == true }
                .toLong().coerceIn(0L, 8L)
            val cams = snap.documents.count { it.getBoolean("camActive") == true }
                .toLong().coerceIn(0L, 8L)
            roomRef.update(
                mapOf(
                    "memberCount" to members,
                    "stageCount" to onStage,
                    "camCount" to cams,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // -------------------------------------------------------------------------
    // 5. ROOM CHAT MESSAGES & VIRTUAL GIFTS
    // -------------------------------------------------------------------------

    fun observeRoomMessages(roomId: String, currentUserId: String): Flow<List<RoomMessage>> = flow {
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        senderPhotoUrl: String?,
        senderRole: String,
        senderAuthorityTier: String = "member",
        senderStaffTitle: String = "",
        senderNameColor: String = "",
        senderFlair: String = "",
        senderCrownLevel: Long = 0L,
        text: String,
        messageType: String = "text",
        recipientId: String? = null,
        recipientName: String? = null
    ): Result<Unit> {
        var path = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "Message must be 1 to 500 characters." }

            val msgRef = db.collection("rooms").document(roomId).collection("messages").document()
            path = msgRef.path
            val safeType = if (messageType in listOf("text", "whisper", "system")) messageType else "text"
            val payload = mutableMapOf<String, Any?>(
                "roomId" to roomId,
                "senderId" to uid,
                "senderName" to senderName.trim().take(40).ifEmpty { "Member" },
                "senderPhotoUrl" to sanitizeOptionalUrl(senderPhotoUrl),
                "senderRole" to (if (senderRole in listOf("owner", "admin", "host", "speaker", "listener")) senderRole else "listener"),
                "senderAuthorityTier" to (if (senderAuthorityTier in listOf("owner", "admin", "member")) senderAuthorityTier else "member"),
                "senderStaffTitle" to senderStaffTitle.trim().take(32),
                "senderNameColor" to NameDyeColor.fromKey(senderNameColor).key,
                "senderFlair" to senderFlair.trim().take(16),
                "senderCrownLevel" to senderCrownLevel.coerceIn(0L, 5L),
                "messageType" to safeType,
                "text" to cleanText,
                "recipientId" to recipientId?.take(128),
                "recipientName" to recipientName?.trim()?.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Persists a live reply from an active participant inside the room directly to Firestore
     * (`rooms/{roomId}/messages`) so it appears in real time across the app and web dashboard.
     */
    suspend fun sendCommunityParticipantMessage(
        roomId: String,
        participant: RoomParticipant,
        text: String
    ): Result<Unit> {
        var path = "rooms/$roomId/messages"
        return try {
            val cleanText = text.trim().take(480)
            require(cleanText.isNotEmpty()) { "Reply text is empty." }

            val msgRef = db.collection("rooms").document(roomId).collection("messages").document()
            path = msgRef.path
            val safeRole = if (participant.role in listOf("admin", "host", "speaker", "listener")) {
                participant.role
            } else {
                "listener"
            }
            val safeTier = if (participant.authorityTier in listOf("admin", "member")) {
                participant.authorityTier
            } else {
                "member"
            }
            val payload = mutableMapOf<String, Any?>(
                "roomId" to roomId,
                "senderId" to participant.userId,
                "senderName" to participant.displayName.trim().take(40).ifEmpty { "Member" },
                "senderPhotoUrl" to sanitizeOptionalUrl(participant.photoUrl),
                "senderRole" to safeRole,
                "senderAuthorityTier" to safeTier,
                "senderStaffTitle" to participant.staffTitle.trim().take(32),
                "senderNameColor" to NameDyeColor.fromKey(participant.nameColor).key,
                "senderFlair" to participant.flair.trim().take(16),
                "senderCrownLevel" to participant.crownLevel.coerceIn(0L, 5L),
                "messageType" to "text",
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendVirtualGiftToUser(
        roomId: String,
        senderName: String,
        senderPhotoUrl: String?,
        senderRole: String,
        senderAuthorityTier: String,
        senderStaffTitle: String,
        senderNameColor: String = "",
        senderCrownLevel: Long,
        isPlatformOwner: Boolean,
        recipientId: String,
        recipientName: String,
        gift: VirtualGift
    ): Result<Long> {
        return try {
            requireUserId()
            val result = Firebase.functions
                .getHttpsCallable("sendGift")
                .call(
                    mapOf(
                        "roomId" to roomId,
                        "recipientId" to recipientId,
                        "giftCode" to gift.code
                    )
                )
                .await()
            val data = result.data as? Map<*, *>
            Result.success((data?.get("crownLevel") as? Number)?.toLong() ?: 0L)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rooms/$roomId/messages")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // 6. DIRECT MESSAGE THREADS (WHISPERS)
    // -------------------------------------------------------------------------

    fun observeDirectThreads(currentUserId: String): Flow<List<DirectThread>> = flow {
        val path = "directThreads"
        emitAll(
            db.collection("directThreads")
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DirectThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    fun observeDirectMessages(threadId: String, currentUserId: String): Flow<List<DirectMessage>> = flow {
        val path = "directThreads/$threadId/messages"
        emitAll(
            db.collection("directThreads").document(threadId).collection("messages")
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DirectMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(currentUserId, OperationType.LIST, path)
        )
    }

    suspend fun openOrCreateDirectThread(
        myName: String,
        partnerId: String,
        partnerName: String
    ): Result<String> {
        var path = "directThreads"
        return try {
            val uid = requireUserId()
            require(partnerId.isNotBlank() && partnerId != uid) { "Cannot whisper to yourself." }
            val sorted = listOf(uid, partnerId).sorted()
            val threadId = "${sorted[0]}_${sorted[1]}"
            val docRef = db.collection("directThreads").document(threadId)
            path = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val userAId = sorted[0]
                val userBId = sorted[1]
                val userAName = sanitizeDisplayName(if (userAId == uid) myName else partnerName)
                val userBName = sanitizeDisplayName(if (userBId == uid) myName else partnerName)

                val payload = mapOf(
                    "participantIds" to sorted,
                    "userAId" to userAId,
                    "userAName" to userAName,
                    "userBId" to userBId,
                    "userBName" to userBName,
                    "lastMessageText" to "",
                    "lastSenderId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        thread: DirectThread,
        senderName: String,
        text: String
    ): Result<Unit> {
        var path = "directThreads/${thread.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "Message must be 1 to 500 characters." }
            require(uid in thread.participantIds) { "You are not a participant in this thread." }

            val threadRef = db.collection("directThreads").document(thread.id)
            val msgRef = threadRef.collection("messages").document()
            path = msgRef.path

            val msgPayload = mapOf(
                "threadId" to thread.id,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to sanitizeDisplayName(senderName),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            threadRef.update(
                mapOf(
                    "lastMessageText" to cleanText,
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // 7. OWNER GOVERNANCE, STAFF ROLES, PLATFORM CONFIG & GLOBAL MODERATION
    // -------------------------------------------------------------------------

    fun observePlatformConfig(currentUserId: String): Flow<PlatformConfig> = flow {
        val path = "platformConfig/global"
        emitAll(
            db.collection("platformConfig").document("global")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlatformConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: PlatformConfig()
                    } else {
                        PlatformConfig()
                    }
                }
                .logFirestoreErrors(currentUserId, OperationType.GET, path)
        )
    }

    suspend fun updatePlatformConfig(
        announcementBanner: String,
        maintenanceMode: Boolean,
        allowRoomCreation: Boolean,
        globalChatEnabled: Boolean
    ): Result<Unit> {
        val path = "platformConfig/global"
        return try {
            val uid = requireUserId()
            val cleanBanner = announcementBanner.trim()
            require(cleanBanner.length <= 180) { "Announcement banner must be 180 characters or fewer." }
            val payload = mapOf(
                "announcementBanner" to cleanBanner,
                "maintenanceMode" to maintenanceMode,
                "allowRoomCreation" to allowRoomCreation,
                "globalChatEnabled" to globalChatEnabled,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("platformConfig").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyBanRecord(userId: String): Flow<BannedUser?> = flow {
        val path = "bannedUsers/$userId"
        emitAll(
            db.collection("bannedUsers").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BannedUser::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeMyStaffRole(userId: String): Flow<StaffRole?> = flow {
        val path = "staffRoles/$userId"
        emitAll(
            db.collection("staffRoles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StaffRole::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAllStaffRoles(ownerUid: String): Flow<List<StaffRole>> = flow {
        val path = "staffRoles"
        emitAll(
            db.collection("staffRoles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffRole::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerUid, OperationType.LIST, path)
        )
    }

    suspend fun assignStaffRole(
        target: PublicProfile,
        role: String,
        jobTitle: String,
        canMintShortNicks: Boolean,
        canCloseRooms: Boolean,
        canBanUsers: Boolean,
        canManageReports: Boolean
    ): Result<Unit> {
        val path = "staffRoles/${target.userId}"
        return try {
            val uid = requireUserId()
            require(target.userId.isNotBlank() && target.userId != uid) {
                "Cannot assign staff role to your own Owner account."
            }
            require(role in listOf("admin", "moderator")) { "Role must be admin or moderator." }
            val cleanJobTitle = jobTitle.trim().uppercase().take(32).ifBlank {
                if (role == "admin") "ADMIN" else "MODERATOR"
            }
            val docRef = db.collection("staffRoles").document(target.userId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to target.effectiveNickname.take(40),
                        "handle" to sanitizeHandle(target.handle, target.userId),
                        "role" to role,
                        "jobTitle" to cleanJobTitle,
                        "canMintShortNicks" to canMintShortNicks,
                        "canCloseRooms" to canCloseRooms,
                        "canBanUsers" to canBanUsers,
                        "canManageReports" to canManageReports,
                        "assignedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to target.userId,
                        "displayName" to target.effectiveNickname.take(40),
                        "handle" to sanitizeHandle(target.handle, target.userId),
                        "role" to role,
                        "jobTitle" to cleanJobTitle,
                        "canMintShortNicks" to canMintShortNicks,
                        "canCloseRooms" to canCloseRooms,
                        "canBanUsers" to canBanUsers,
                        "canManageReports" to canManageReports,
                        "assignedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Sync Red Admin status & Job Title directly onto their PublicProfile so EVERY room & list renders them in Paltalk Red!
            db.collection("publicProfiles").document(target.userId).update(
                mapOf(
                    "authorityTier" to "admin",
                    "staffTitle" to cleanJobTitle,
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

    suspend fun revokeStaffRole(targetUserId: String): Result<Unit> {
        val path = "staffRoles/$targetUserId"
        return try {
            requireUserId()
            db.collection("staffRoles").document(targetUserId).delete().await()
            runCatching {
                db.collection("publicProfiles").document(targetUserId).update(
                    mapOf(
                        "authorityTier" to "member",
                        "staffTitle" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllProfilesForOwner(ownerUid: String): Flow<List<PublicProfile>> = flow {
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerUid, OperationType.LIST, path)
        )
    }

    fun observeAllRoomsForOwner(ownerUid: String): Flow<List<ChatRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<ChatRoom> { it.roomStatus == "live" }
                            .thenByDescending { it.featured }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .logFirestoreErrors(ownerUid, OperationType.LIST, path)
        )
    }

    suspend fun setRoomFeatured(roomId: String, featured: Boolean): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "featured" to featured,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setRoomStatus(roomId: String, status: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            require(status in listOf("live", "ended")) { "Invalid room status." }
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "roomStatus" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBannedUsers(ownerUid: String): Flow<List<BannedUser>> = flow {
        val path = "bannedUsers"
        emitAll(
            db.collection("bannedUsers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BannedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerUid, OperationType.LIST, path)
        )
    }

    suspend fun banUserGlobally(
        targetUserId: String,
        displayName: String,
        reason: String
    ): Result<Unit> {
        val path = "bannedUsers/$targetUserId"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Cannot ban your own Owner account." }
            require(cleanReason.length in 3..200) { "Please provide a ban reason (3-200 chars)." }
            db.collection("bannedUsers").document(targetUserId)
                .set(
                    mapOf(
                        "userId" to targetUserId,
                        "displayName" to sanitizeDisplayName(displayName),
                        "reason" to cleanReason,
                        "bannedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unbanUserGlobally(targetUserId: String): Result<Unit> {
        val path = "bannedUsers/$targetUserId"
        return try {
            requireUserId()
            db.collection("bannedUsers").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllReports(ownerUid: String): Flow<List<SafetyReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SafetyReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SafetyReport> { it.status == "open" }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .logFirestoreErrors(ownerUid, OperationType.LIST, path)
        )
    }

    suspend fun resolveReport(
        reportId: String,
        status: String,
        resolutionNote: String
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUserId()
            require(status in listOf("resolved", "dismissed")) { "Invalid resolution status." }
            val updates = mutableMapOf<String, Any?>(
                "status" to status,
                "resolutionNote" to resolutionNote.trim().take(200).takeIf { it.isNotEmpty() },
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("reports").document(reportId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoomMessage(roomId: String, messageId: String): Result<Unit> {
        val path = "rooms/$roomId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun kickParticipantFromRoom(roomId: String, targetUserId: String): Result<Unit> {
        val path = "rooms/$roomId/participants/$targetUserId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .collection("participants").document(targetUserId)
                .delete()
                .await()
            syncRoomCounters(roomId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerSetUserCrownLevel(
        roomId: String,
        targetUserId: String,
        targetName: String,
        newCrownLevel: Long,
        ownerName: String,
        ownerPhotoUrl: String?
    ): Result<Long> {
        val hasRoom = roomId.isNotBlank()
        val path = if (hasRoom) "rooms/$roomId/participants/$targetUserId" else "publicProfiles/$targetUserId"
        return try {
            val uid = requireUserId()
            val clampedLevel = newCrownLevel.coerceIn(0L, 5L)
            val profileRef = db.collection("publicProfiles").document(targetUserId)
            val partRef = if (hasRoom) {
                db.collection("rooms").document(roomId)
                    .collection("participants").document(targetUserId)
            } else null

            val profileSnap = runCatching { profileRef.get().await() }.getOrNull()
            val partSnap = partRef?.let { runCatching { it.get().await() }.getOrNull() }
            val existingPoints = maxOf(
                profileSnap?.getLong("crownPoints") ?: 0L,
                partSnap?.getLong("crownPoints") ?: 0L
            )
            val targetThreshold = CrownProgression.currentThreshold(clampedLevel)
            val nextPoints = if (clampedLevel == 0L) 0L
            else if (existingPoints >= targetThreshold && CrownProgression.levelForPoints(existingPoints) == clampedLevel) {
                existingPoints
            } else {
                targetThreshold
            }

            val batch = db.batch()
            val crownUpdate = mapOf(
                "crownLevel" to clampedLevel,
                "crownPoints" to nextPoints,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (partRef != null && partSnap?.exists() == true) {
                batch.update(partRef, crownUpdate)
            }
            if (profileSnap?.exists() == true) {
                batch.update(profileRef, crownUpdate)
            }

            // Broadcast royal 24k Gold Crown award in room chat when triggered inside a live room
            if (hasRoom) {
                val msgRef = db.collection("rooms").document(roomId).collection("messages").document()
                val text = if (clampedLevel > 0L) {
                    "$ownerName gifted ${CrownProgression.label(clampedLevel)} to $targetName ✨"
                } else {
                    "$ownerName updated crown status for $targetName."
                }
                val payload = mutableMapOf<String, Any?>(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to ownerName.trim().take(40).ifEmpty { "OWNER" },
                    "senderPhotoUrl" to sanitizeOptionalUrl(ownerPhotoUrl),
                    "senderRole" to "owner",
                    "senderAuthorityTier" to "owner",
                    "senderStaffTitle" to OWNER_DEFAULT_TITLE,
                    "senderCrownLevel" to 5L,
                    "messageType" to "gift",
                    "giftCode" to VirtualGift.ROYAL_CROWN.code,
                    "recipientId" to targetUserId,
                    "recipientName" to targetName.trim().take(40).ifEmpty { "Member" },
                    "giftCost" to 0L,
                    "giftCrownPoints" to targetThreshold.coerceAtMost(100000L),
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(msgRef, payload)
            }
            batch.commit().await()

            Result.success(clampedLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerMuteParticipant(
        roomId: String,
        targetUserId: String,
        micActive: Boolean
    ): Result<Unit> {
        val path = "rooms/$roomId/participants/$targetUserId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId)
                .collection("participants").document(targetUserId)
                .update(
                    mapOf(
                        "micActive" to micActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerSetUserNameColor(
        roomId: String,
        targetUserId: String,
        targetName: String,
        dyeColor: NameDyeColor,
        ownerName: String,
        ownerPhotoUrl: String?
    ): Result<NameDyeColor> {
        val hasRoom = roomId.isNotBlank()
        val path = if (hasRoom) "rooms/$roomId/participants/$targetUserId" else "publicProfiles/$targetUserId"
        return try {
            val uid = requireUserId()
            val profileRef = db.collection("publicProfiles").document(targetUserId)
            val partRef = if (hasRoom) {
                db.collection("rooms").document(roomId)
                    .collection("participants").document(targetUserId)
            } else null

            val partSnap = partRef?.let { runCatching { it.get().await() }.getOrNull() }
            val profileExists = runCatching { profileRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            val colorUpdate = mapOf(
                "nameColor" to dyeColor.key,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (partRef != null && partSnap?.exists() == true) {
                batch.update(partRef, colorUpdate)
            }
            if (profileExists) {
                batch.update(profileRef, colorUpdate)
            }

            // Broadcast name dye announcement to the whole room when inside a live room
            if (hasRoom) {
                val msgRef = db.collection("rooms").document(roomId).collection("messages").document()
                val colorText = when (dyeColor) {
                    NameDyeColor.BLUE -> "\uD83D\uDD35 Blue (VIP)"
                    NameDyeColor.GREEN -> "\uD83D\uDFE2 Green (Extreme)"
                    NameDyeColor.PURPLE -> "\uD83D\uDFE3 Purple (Prime+)"
                    NameDyeColor.PINK -> "\uD83E\uDE77 Pink (Rose VIP)"
                    NameDyeColor.TEAL -> "\uD83E\uDDE3 Teal (Prime)"
                    NameDyeColor.NONE -> "Default"
                }
                val payload = mutableMapOf<String, Any?>(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to ownerName.trim().take(40).ifEmpty { "OWNER" },
                    "senderPhotoUrl" to sanitizeOptionalUrl(ownerPhotoUrl),
                    "senderRole" to "owner",
                    "senderAuthorityTier" to "owner",
                    "senderStaffTitle" to OWNER_DEFAULT_TITLE,
                    "senderCrownLevel" to 5L,
                    "messageType" to "system",
                    "text" to "\uD83C\uDFA8 $ownerName dyed $targetName's nickname to $colorText!",
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(msgRef, payload)
            }
            batch.commit().await()

            Result.success(dyeColor)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun ownerSetUserFlair(
        roomId: String,
        targetUserId: String,
        flair: String
    ): Result<String> {
        val cleanFlair = flair.trim().take(16)
        val hasRoom = roomId.isNotBlank()
        val path = if (hasRoom) "rooms/$roomId/participants/$targetUserId" else "publicProfiles/$targetUserId"
        return try {
            requireUserId()
            val profileRef = db.collection("publicProfiles").document(targetUserId)
            val partRef = if (hasRoom) {
                db.collection("rooms").document(roomId)
                    .collection("participants").document(targetUserId)
            } else null

            val partSnap = partRef?.let { runCatching { it.get().await() }.getOrNull() }
            val profileExists = runCatching { profileRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            val flairUpdate = mapOf(
                "flair" to cleanFlair,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (partRef != null && partSnap?.exists() == true) {
                batch.update(partRef, flairUpdate)
            }
            if (profileExists) {
                batch.update(profileRef, flairUpdate)
            }
            if ((partSnap?.exists() == true) || profileExists) {
                batch.commit().await()
            }
            Result.success(cleanFlair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Owner sends Crown Points directly to any user (inside a live room OR outside in Friends/Pals).
     * Automatically recalculates & upgrades crownLevel when points cross a tier threshold,
     * and writes immediately to both publicProfiles/{targetUserId} and rooms/{roomId}/participants/{targetUserId}.
     */
    suspend fun ownerSendPointsToUser(
        roomId: String,
        targetUserId: String,
        targetName: String,
        pointsAmount: Long,
        ownerName: String,
        ownerPhotoUrl: String?
    ): Result<Pair<Long, Long>> {
        val hasRoom = roomId.isNotBlank()
        val path = if (hasRoom) "rooms/$roomId/participants/$targetUserId" else "publicProfiles/$targetUserId"
        return try {
            val uid = requireUserId()
            require(pointsAmount in 1L..5_000_000L) { "Invalid points amount." }
            val profileRef = db.collection("publicProfiles").document(targetUserId)
            val partRef = if (hasRoom) {
                db.collection("rooms").document(roomId)
                    .collection("participants").document(targetUserId)
            } else null

            val profileSnap = runCatching { profileRef.get().await() }.getOrNull()
            val partSnap = partRef?.let { runCatching { it.get().await() }.getOrNull() }
            val currentPoints = maxOf(
                profileSnap?.getLong("crownPoints") ?: 0L,
                partSnap?.getLong("crownPoints") ?: 0L
            )
            val currentLevel = maxOf(
                profileSnap?.getLong("crownLevel") ?: 0L,
                partSnap?.getLong("crownLevel") ?: 0L
            )
            val nextPoints = (currentPoints + pointsAmount).coerceAtMost(100_000_000L)
            val nextLevel = maxOf(currentLevel, CrownProgression.levelForPoints(nextPoints)).coerceIn(0L, 5L)

            val batch = db.batch()
            val updates = mapOf(
                "crownPoints" to nextPoints,
                "crownLevel" to nextLevel,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profileSnap?.exists() == true) {
                batch.update(profileRef, updates)
            }
            if (partRef != null && partSnap?.exists() == true) {
                batch.update(partRef, updates)
            }
            if (hasRoom) {
                val msgRef = db.collection("rooms").document(roomId).collection("messages").document()
                val payload = mutableMapOf<String, Any?>(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to ownerName.trim().take(40).ifEmpty { "OWNER" },
                    "senderPhotoUrl" to sanitizeOptionalUrl(ownerPhotoUrl),
                    "senderRole" to "owner",
                    "senderAuthorityTier" to "owner",
                    "senderStaffTitle" to OWNER_DEFAULT_TITLE,
                    "senderCrownLevel" to 5L,
                    "messageType" to "gift",
                    "giftCode" to VirtualGift.ROYAL_CROWN.code,
                    "recipientId" to targetUserId,
                    "recipientName" to targetName.trim().take(40).ifEmpty { "Member" },
                    "giftCost" to 0L,
                    "giftCrownPoints" to pointsAmount.coerceAtMost(100_000L),
                    "text" to "$ownerName sent +$pointsAmount points to $targetName ✨",
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(msgRef, payload)
            }
            batch.commit().await()
            Result.success(nextPoints to nextLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Ensures multiple live regional/category Paltalk rooms AND every live room in Firestore
     * has real active members stored in both `publicProfiles/{uid}` and `rooms/{roomId}/participants/{uid}`
     * with accurately synced memberCount/stageCount/camCount so both the app AND any connected
     * external web dashboard see live users and populated rooms in real time.
     */
    suspend fun ensureOwnerPracticeRoom(ownerProfile: PublicProfile?): Result<String> {
        val primaryRoomId = "paltalk_demo_egypt_vip"
        return try {
            val uid = requireUserId()
            val ownerName = sanitizeDisplayName(ownerProfile?.effectiveNickname ?: auth.currentUser?.displayName ?: "OWNER")
            val ownerPhoto = sanitizeOptionalUrl(ownerProfile?.photoUrl ?: auth.currentUser?.photoUrl?.toString())

            data class SampleUserSeed(
                val uid: String,
                val nick: String,
                val tier: String,
                val staffTitle: String,
                val role: String,
                val crownLvl: Long,
                val crownPts: Long,
                val dye: String,
                val flair: String,
                val onStage: Boolean,
                val camActive: Boolean,
                val handRaised: Boolean,
                val queueOrder: Long,
                val status: String,
                val bio: String
            )

            val allCommunityUsers = listOf(
                SampleUserSeed("paltalk_test_karim", "KarimAdmin", "admin", "SUPERVISOR", "speaker", 2L, 2_400L, "", "\u26A1", true, true, false, 0L, "online", "Paltalk Room Supervisor · Cairo"),
                SampleUserSeed("paltalk_test_laila", "LailaMusic", "member", "", "speaker", 4L, 32_000L, "purple", "\uD83C\uDFB5", true, true, false, 0L, "on_air", "Music & Karaoke VIP · Alexandria"),
                SampleUserSeed("paltalk_test_omar", "OmarVip", "member", "", "speaker", 3L, 8_900L, "blue", "\uD83D\uDC8E", true, false, false, 0L, "online", "Cairo Live Talk"),
                SampleUserSeed("paltalk_test_sarah", "SarahStars", "member", "", "listener", 2L, 2_150L, "pink", "\uD83C\uDF39", false, false, true, 1L, "online", "Evening Lounge & Chat"),
                SampleUserSeed("paltalk_test_tarek", "TarekMix", "member", "", "listener", 1L, 620L, "teal", "\uD83C\uDFA7", false, false, true, 2L, "online", "DJ & Chill Beats"),
                SampleUserSeed("paltalk_test_nour", "NourLive", "member", "", "listener", 0L, 120L, "", "", false, false, false, 0L, "online", "New member in Cairo"),
                SampleUserSeed("paltalk_user_fahad", "FahadKSA", "member", "", "speaker", 5L, 68_000L, "blue", "\uD83D\uDC51", true, true, false, 0L, "on_air", "Riyadh Majlis Host"),
                SampleUserSeed("paltalk_user_reem", "ReemGulf", "member", "", "speaker", 3L, 11_200L, "pink", "\u2728", true, false, false, 0L, "online", "Gulf Coffee & Poetry"),
                SampleUserSeed("paltalk_user_khaled", "KhaledDXB", "admin", "HEAD ADMIN", "speaker", 4L, 36_500L, "", "\uD83D\uDD25", true, true, false, 0L, "online", "Dubai Night Lounge"),
                SampleUserSeed("paltalk_user_maya", "MayaVibes", "member", "", "listener", 2L, 2_900L, "purple", "\uD83C\uDFB6", false, false, true, 1L, "online", "Acoustic & Oud Nights"),
                SampleUserSeed("paltalk_user_youssef", "YoussefMA", "member", "", "speaker", 3L, 9_400L, "green", "\uD83C\uDF1F", true, false, false, 0L, "online", "Casablanca Culture Room"),
                SampleUserSeed("paltalk_user_salma", "SalmaAtlas", "member", "", "listener", 1L, 780L, "teal", "\uD83D\uDCAB", false, false, false, 0L, "away", "Languages & Travel"),
                SampleUserSeed("paltalk_user_adam", "AdamDev", "member", "", "speaker", 4L, 28_000L, "blue", "\u26A1", true, true, false, 0L, "online", "Full-Stack & Web Dashboard Sync"),
                SampleUserSeed("paltalk_user_sophia", "SophiaUK", "member", "", "speaker", 2L, 3_400L, "purple", "\uD83C\uDF0D", true, false, false, 0L, "online", "London English Practice"),
                SampleUserSeed("paltalk_user_hassan", "HassanKW", "member", "", "listener", 1L, 540L, "green", "", false, false, true, 2L, "online", "Kuwait Diwaniya"),
                SampleUserSeed("paltalk_user_dina", "DinaVoice", "member", "", "listener", 2L, 2_600L, "pink", "\uD83C\uDFA4", false, false, false, 0L, "online", "Live Singing & Talks"),
                SampleUserSeed("paltalk_user_ziad", "ZiadPro", "member", "", "listener", 3L, 12_500L, "teal", "\uD83D\uDC8E", false, false, false, 0L, "online", "Tech & Gaming Hub"),
                SampleUserSeed("paltalk_user_lina", "LinaStar", "member", "", "listener", 1L, 850L, "", "\u2B50", false, false, false, 0L, "online", "Friends & Good Vibes")
            )

            // 1. Ensure all 18 community profiles exist in Firestore `publicProfiles` (visible to web dashboard!)
            for (seed in allCommunityUsers) {
                val profRef = db.collection("publicProfiles").document(seed.uid)
                val existingProf = runCatching { profRef.get().await() }.getOrNull()
                if (existingProf == null || !existingProf.exists()) {
                    val profPayload = mapOf(
                        "userId" to seed.uid,
                        "displayName" to seed.nick,
                        "handle" to seed.nick.lowercase(),
                        "nickname" to seed.nick,
                        "nicknameRegistered" to true,
                        "authorityTier" to seed.tier,
                        "staffTitle" to seed.staffTitle,
                        "nameColor" to seed.dye,
                        "flair" to seed.flair,
                        "crownLevel" to seed.crownLvl,
                        "crownPoints" to seed.crownPts,
                        "coinBalance" to (1_500L + (seed.crownLvl * 1_000L)),
                        "bio" to seed.bio,
                        "status" to seed.status,
                        "discoverable" to true,
                        "roomsHostedCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    runCatching { profRef.set(profPayload).await() }
                }
            }

            // 2. Ensure 6 vibrant classic Paltalk rooms exist across countries & categories
            data class RoomSeedSpec(
                val roomId: String,
                val title: String,
                val topic: String,
                val category: String,
                val country: String,
                val ageRating: String,
                val bannerKey: String,
                val featured: Boolean,
                val memberIndices: List<Int>
            )

            val roomSpecs = listOf(
                RoomSeedSpec(
                    roomId = primaryRoomId,
                    title = "Egypt VIP Lounge · Paltalk Classic",
                    topic = "Live Music, Voice Chat, 24k Gold Crowns & Colored VIP Names",
                    category = "Music",
                    country = PaltalkCountry.EGYPT.label,
                    ageRating = "G",
                    bannerKey = "music",
                    featured = true,
                    memberIndices = listOf(0, 1, 2, 3, 4, 5)
                ),
                RoomSeedSpec(
                    roomId = "paltalk_saudi_majlis_live",
                    title = "Saudi Majlis · جلسة الرياض مباشر",
                    topic = "أهلاً بالجميع في مجلس الرياض الصوتي — حوار، شعر وطرب",
                    category = "Culture",
                    country = PaltalkCountry.SAUDI_ARABIA.label,
                    ageRating = "G",
                    bannerKey = "social",
                    featured = true,
                    memberIndices = listOf(6, 7, 14, 15, 17)
                ),
                RoomSeedSpec(
                    roomId = "paltalk_dubai_music_chill",
                    title = "Dubai Music & Chill VIP",
                    topic = "Late night Arabic & International music live stage",
                    category = "Music",
                    country = PaltalkCountry.UAE.label,
                    ageRating = "G",
                    bannerKey = "music",
                    featured = true,
                    memberIndices = listOf(8, 9, 1, 15)
                ),
                RoomSeedSpec(
                    roomId = "paltalk_morocco_atlas_chat",
                    title = "Morocco Atlas Friends · المغرب لايف",
                    topic = "دردشة مغربية وعربية مفتوحة — مرحباً بكل الأصدقاء",
                    category = "Social",
                    country = PaltalkCountry.MOROCCO.label,
                    ageRating = "G",
                    bannerKey = "social",
                    featured = false,
                    memberIndices = listOf(10, 11, 4, 17)
                ),
                RoomSeedSpec(
                    roomId = "paltalk_global_tech_dev",
                    title = "Global Tech, Web & Dev Lounge",
                    topic = "Developers, AI, Android & Web Dashboard builders hanging out live",
                    category = "Tech",
                    country = PaltalkCountry.GLOBAL.label,
                    ageRating = "G",
                    bannerKey = "hero",
                    featured = true,
                    memberIndices = listOf(12, 16, 2, 13)
                ),
                RoomSeedSpec(
                    roomId = "paltalk_english_practice_club",
                    title = "English Practice & World Friends",
                    topic = "Practice speaking English live on mic with friends worldwide",
                    category = "Languages",
                    country = PaltalkCountry.UK.label,
                    ageRating = "G",
                    bannerKey = "hero",
                    featured = true,
                    memberIndices = listOf(13, 3, 11, 16, 5)
                )
            )

            for (spec in roomSpecs) {
                val roomRef = db.collection("rooms").document(spec.roomId)
                val existingRoom = runCatching { roomRef.get().await() }.getOrNull()
                if (existingRoom == null || !existingRoom.exists()) {
                    val members = spec.memberIndices.map { allCommunityUsers[it] }
                    val roomPayload = mutableMapOf<String, Any?>(
                        "hostId" to uid,
                        "hostName" to ownerName,
                        "hostPhotoUrl" to ownerPhoto,
                        "title" to spec.title,
                        "topic" to spec.topic,
                        "category" to spec.category,
                        "country" to spec.country,
                        "ageRating" to spec.ageRating,
                        "bannerKey" to spec.bannerKey,
                        "visibility" to "public",
                        "roomStatus" to "live",
                        "featured" to spec.featured,
                        "maxStageSeats" to 8L,
                        "memberCount" to members.size.toLong(),
                        "stageCount" to members.count { it.onStage }.toLong(),
                        "camCount" to members.count { it.camActive }.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    runCatching { roomRef.set(roomPayload).await() }

                    val welcomeMsg = mapOf(
                        "roomId" to spec.roomId,
                        "senderId" to uid,
                        "senderName" to ownerName,
                        "senderRole" to "owner",
                        "senderAuthorityTier" to "owner",
                        "senderStaffTitle" to OWNER_DEFAULT_TITLE,
                        "senderCrownLevel" to 5L,
                        "messageType" to "system",
                        "text" to "Welcome to ${spec.title}!",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    runCatching { roomRef.collection("messages").document().set(welcomeMsg).await() }
                }

                val roomHostId = existingRoom?.getString("hostId") ?: uid
                for (idx in spec.memberIndices) {
                    val seed = allCommunityUsers[idx]
                    val partRef = roomRef.collection("participants").document(seed.uid)
                    val partExists = runCatching { partRef.get().await().exists() }.getOrDefault(false)
                    if (!partExists) {
                        val partPayload = mapOf(
                            "roomId" to spec.roomId,
                            "roomHostId" to roomHostId,
                            "userId" to seed.uid,
                            "displayName" to seed.nick,
                            "role" to seed.role,
                            "authorityTier" to seed.tier,
                            "staffTitle" to seed.staffTitle,
                            "nameColor" to seed.dye,
                            "flair" to seed.flair,
                            "crownLevel" to seed.crownLvl,
                            "crownPoints" to seed.crownPts,
                            "onStage" to seed.onStage,
                            "micActive" to false,
                            "camActive" to seed.camActive,
                            "handRaised" to seed.handRaised,
                            "micQueueOrder" to seed.queueOrder,
                            "joinedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        runCatching { partRef.set(partPayload).await() }
                    }
                }
                syncRoomCounters(spec.roomId)
            }

            // 3. Also populate ANY other existing live public room that currently has < 2 participants
            //    so EVERY room has real active members synced to Firestore for the website dashboard!
            runCatching {
                val liveRooms = db.collection("rooms")
                    .whereEqualTo("roomStatus", "live")
                    .limit(40)
                    .get()
                    .await()
                liveRooms.documents.forEachIndexed { roomIndex, doc ->
                    val rId = doc.id
                    val rHostId = doc.getString("hostId") ?: uid
                    val existingParts = runCatching {
                        doc.reference.collection("participants").limit(10).get().await()
                    }.getOrNull()
                    val currentCount = existingParts?.size() ?: 0
                    if (currentCount < 2) {
                        val startOffset = (roomIndex * 3) % allCommunityUsers.size
                        for (k in 0 until 4) {
                            val seed = allCommunityUsers[(startOffset + k) % allCommunityUsers.size]
                            val pRef = doc.reference.collection("participants").document(seed.uid)
                            val pExists = runCatching { pRef.get().await().exists() }.getOrDefault(false)
                            if (!pExists) {
                                val partPayload = mapOf(
                                    "roomId" to rId,
                                    "roomHostId" to rHostId,
                                    "userId" to seed.uid,
                                    "displayName" to seed.nick,
                                    "role" to seed.role,
                                    "authorityTier" to seed.tier,
                                    "staffTitle" to seed.staffTitle,
                                    "nameColor" to seed.dye,
                                    "flair" to seed.flair,
                                    "crownLevel" to seed.crownLvl,
                                    "crownPoints" to seed.crownPts,
                                    "onStage" to (k == 0),
                                    "micActive" to false,
                                    "camActive" to (k == 0 && seed.camActive),
                                    "handRaised" to (k == 1),
                                    "micQueueOrder" to if (k == 1) 1L else 0L,
                                    "joinedAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                runCatching { pRef.set(partPayload).await() }
                            }
                        }
                        syncRoomCounters(rId)
                    }
                }
            }

            // 4. Seed friendly starter Pals if Owner's Friends list is empty
            runCatching {
                val palsSnap = db.collection("users").document(uid).collection("pals").limit(1).get().await()
                if (palsSnap.isEmpty) {
                    listOf(allCommunityUsers[1], allCommunityUsers[2], allCommunityUsers[3], allCommunityUsers[6], allCommunityUsers[12]).forEach { palSeed ->
                        val palPayload = mapOf(
                            "palUserId" to palSeed.uid,
                            "displayName" to palSeed.nick,
                            "handle" to palSeed.nick.lowercase(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        db.collection("users").document(uid).collection("pals").document(palSeed.uid)
                            .set(palPayload).await()
                    }
                }
            }

            Result.success(primaryRoomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rooms/$primaryRoomId")
            Result.failure(e)
        }
    }

    suspend fun syncParticipantIdentityInRoom(
        roomId: String,
        targetUserId: String,
        authorityTier: String? = null,
        staffTitle: String? = null,
        displayName: String? = null,
        nameColor: String? = null
    ) {
        runCatching {
            val partRef = db.collection("rooms").document(roomId)
                .collection("participants").document(targetUserId)
            if (partRef.get().await().exists()) {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (authorityTier != null) updates["authorityTier"] = authorityTier
                if (staffTitle != null) updates["staffTitle"] = staffTitle.trim().take(32)
                if (!displayName.isNullOrBlank()) updates["displayName"] = displayName.trim().take(40)
                if (nameColor != null) updates["nameColor"] = NameDyeColor.fromKey(nameColor).key
                partRef.update(updates).await()
            }
        }
    }
}

