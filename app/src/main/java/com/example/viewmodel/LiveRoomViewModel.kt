package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ChatRoom
import com.example.data.ChatTextFormatter
import com.example.data.CrownProgression
import com.example.data.NameDyeColor
import com.example.data.OWNER_DEFAULT_TITLE
import com.example.data.PublicProfile
import com.example.data.RoomConversationAiEngine
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.StaffRole
import com.example.data.TalkStageRepository
import com.example.data.UiState
import com.example.data.VirtualGift
import com.example.data.unwrapFirestoreError
import com.google.firebase.Timestamp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LiveRoomViewModel(
    private val repository: TalkStageRepository,
    val roomId: String,
    val currentUserId: String,
    val isPlatformOwner: Boolean = false
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _latestGiftBurst = MutableStateFlow<Triple<Long, VirtualGift, String>?>(null)
    val latestGiftBurst: StateFlow<Triple<Long, VirtualGift, String>?> = _latestGiftBurst.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private var hasJoined = false
    private var hasPostedAutoWelcome = false
    private var activeReplyJob: Job? = null

    private data class ParticipantIdentityOverride(
        val nameColor: String? = null,
        val crownLevel: Long? = null,
        val crownPoints: Long? = null,
        val flair: String? = null
    )

    private val _optimisticOverrides =
        MutableStateFlow<Map<String, ParticipantIdentityOverride>>(emptyMap())

    val roomState: StateFlow<UiState<ChatRoom?>> =
        repository.observeRoom(roomId, currentUserId)
            .map<ChatRoom?, UiState<ChatRoom?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing room", root)
                emit(UiState.Error(root.message ?: "Unable to load room"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Room ranks (Admin / Super Admin) and red dots live in their own collections; a failure
    // to read them must never hide the roster, so errors fall back to "none".
    private val roomStaffFlow = repository.observeRoomStaff(roomId, currentUserId)
        .map { list -> list.associate { it.userId to it.rank } }
        .catch { emit(emptyMap()) }

    private val restrictionsFlow = repository.observeRoomRestrictions(roomId, currentUserId)
        .map { list -> list.associateBy { it.userId } }
        .catch { emit(emptyMap()) }

    val participantsState: StateFlow<UiState<List<RoomParticipant>>> =
        combine(
            repository.observeRoomParticipants(roomId, currentUserId),
            _optimisticOverrides,
            roomStaffFlow,
            restrictionsFlow
        ) { remoteRoster, overrides, staffByUser, restrictionByUser ->
            val remoteParticipants = remoteRoster.map { participant ->
                val rank = staffByUser[participant.userId].orEmpty()
                val restriction = restrictionByUser[participant.userId]
                if (rank.isEmpty() && restriction == null) {
                    participant
                } else {
                    participant.copy(
                        roomRank = rank,
                        restrictVoice = restriction?.voice == true,
                        restrictVideo = restriction?.video == true,
                        restrictText = restriction?.text == true
                    )
                }
            }
            if (overrides.isEmpty()) {
                remoteParticipants
            } else {
                remoteParticipants.map { participant ->
                    val patch = overrides[participant.userId] ?: return@map participant
                    participant.copy(
                        nameColor = patch.nameColor ?: participant.nameColor,
                        crownLevel = patch.crownLevel ?: participant.crownLevel,
                        crownPoints = patch.crownPoints ?: participant.crownPoints,
                        flair = patch.flair ?: participant.flair
                    )
                }.sortedWith(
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
        }
            .map<List<RoomParticipant>, UiState<List<RoomParticipant>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing participants", root)
                emit(UiState.Error(root.message ?: "Unable to load stage"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val blockedIdsFlow = repository.observeBlockedUsers(currentUserId)
        .map { list -> list.map { it.blockedUserId }.toSet() }
        .catch { emit(emptySet()) }

    val messagesState: StateFlow<UiState<List<RoomMessage>>> =
        combine(
            repository.observeRoomMessages(roomId, currentUserId),
            blockedIdsFlow,
            participantsState
        ) { messages, blockedIds, rosterState ->
            val liveParticipantsById = (rosterState as? UiState.Success)
                ?.data
                ?.associateBy { it.userId }
                .orEmpty()

            messages.filter { msg ->
                msg.senderId !in blockedIds && (
                    msg.messageType != "whisper" ||
                        isPlatformOwner ||
                        msg.senderId == currentUserId ||
                        msg.recipientId == currentUserId
                )
            }.map { msg ->
                val liveSender = liveParticipantsById[msg.senderId] ?: return@map msg
                msg.copy(
                    senderName = liveSender.displayName.ifBlank { msg.senderName },
                    senderPhotoUrl = liveSender.photoUrl ?: msg.senderPhotoUrl,
                    senderRole = liveSender.role.ifBlank { msg.senderRole },
                    senderAuthorityTier = liveSender.authorityTier.ifBlank { msg.senderAuthorityTier },
                    senderStaffTitle = liveSender.staffTitle.ifBlank { msg.senderStaffTitle },
                    senderNameColor = liveSender.nameColor,
                    senderFlair = liveSender.flair,
                    senderCrownLevel = liveSender.crownLevel
                )
            }
        }
            .map<List<RoomMessage>, UiState<List<RoomMessage>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing messages", root)
                emit(UiState.Error(root.message ?: "Unable to load chat"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun joinIfNeeded(
        profile: PublicProfile?,
        myStaffRole: StaffRole? = null,
        appSettings: AppSettings = AppSettings()
    ) {
        if (hasJoined) return
        viewModelScope.launch {
            val room = (roomState.value as? UiState.Success)?.data
                ?: repository.observeRoom(roomId, currentUserId).firstOrNull()
            if (room != null && room.roomStatus == "live") {
                hasJoined = true
                val aliasOverride = if (isPlatformOwner && appSettings.ownerUseRoomAlias && appSettings.ownerRoomAliasNickname.isNotBlank()) {
                    appSettings.ownerRoomAliasNickname.trim()
                } else {
                    null
                }
                val disguiseAsMember = isPlatformOwner && appSettings.ownerUseRoomAlias && appSettings.ownerHideOwnerBadgeInRooms
                val joinResult = repository.joinRoom(
                    room = room,
                    profile = profile,
                    isPlatformOwner = isPlatformOwner,
                    myStaffRole = myStaffRole,
                    entryNicknameOverride = aliasOverride,
                    disguiseAsMember = disguiseAsMember
                )
                joinResult.onFailure { _feedbackMessage.value = it.message ?: "Failed to join room." }

                if (joinResult.isSuccess &&
                    isPlatformOwner &&
                    !hasPostedAutoWelcome &&
                    appSettings.ownerAutoWelcomeEnabled &&
                    appSettings.ownerWelcomeMessageEn.isNotBlank()
                ) {
                    hasPostedAutoWelcome = true
                    delay(650L)
                    val entryName = aliasOverride ?: profile?.effectiveNickname ?: "OWNER"
                    val entryTier = if (disguiseAsMember) "member" else "owner"
                    val entryRole = if (disguiseAsMember) {
                        if (room.hostId == currentUserId) "host" else "listener"
                    } else {
                        "owner"
                    }
                    val entryTitle = if (disguiseAsMember) "" else (profile?.staffTitle?.ifBlank { OWNER_DEFAULT_TITLE } ?: OWNER_DEFAULT_TITLE)
                    val entryCrown = if (disguiseAsMember) 0L else (profile?.crownLevel ?: 5L)
                    val entryFlair = if (disguiseAsMember) "" else profile?.flair.orEmpty()
                    val welcomeText = appSettings.ownerWelcomeMessageEn.trim()
                    repository.sendRoomMessage(
                        roomId = roomId,
                        senderName = entryName,
                        senderPhotoUrl = profile?.photoUrl,
                        senderRole = entryRole,
                        senderAuthorityTier = entryTier,
                        senderStaffTitle = entryTitle,
                        senderNameColor = profile?.nameColor.orEmpty(),
                        senderFlair = entryFlair,
                        senderCrownLevel = entryCrown,
                        text = welcomeText,
                        messageType = "text"
                    ).onSuccess {
                        if (appSettings.liveRoomMemberRepliesEnabled) {
                            triggerRoomMemberReplies(
                                speakerName = entryName,
                                speakerText = welcomeText,
                                spokenOnMic = false
                            )
                        }
                    }
                }
            }
        }
    }

    fun switchMyRoomIdentity(
        aliasNickname: String?,
        disguiseAsMember: Boolean,
        profile: PublicProfile?,
        myStaffRole: StaffRole? = null
    ) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            val room = (roomState.value as? UiState.Success)?.data ?: return@launch
            val cleanAlias = aliasNickname?.trim()?.take(40)?.ifBlank { null }
            repository.joinRoom(
                room = room,
                profile = profile,
                isPlatformOwner = true,
                myStaffRole = myStaffRole,
                entryNicknameOverride = cleanAlias,
                disguiseAsMember = disguiseAsMember && cleanAlias != null
            ).onSuccess {
                _feedbackMessage.value = if (cleanAlias != null) {
                    "Entered room as \"$cleanAlias\""
                } else {
                    "Switched back to your Owner identity"
                }
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Could not switch room identity."
            }
        }
    }

    fun postOwnerWelcomeNow(
        welcomeText: String,
        me: RoomParticipant?,
        profile: PublicProfile?,
        myStaffRole: StaffRole? = null,
        liveMemberRepliesEnabled: Boolean = true
    ) {
        val clean = welcomeText.trim()
        if (clean.isEmpty()) return
        sendMessage(
            text = clean,
            me = me,
            profile = profile,
            myStaffRole = myStaffRole,
            liveMemberRepliesEnabled = liveMemberRepliesEnabled
        )
    }

    fun onUserFinishedSpeakingOnMic(
        me: RoomParticipant?,
        profile: PublicProfile?,
        liveMemberRepliesEnabled: Boolean = true
    ) {
        if (!liveMemberRepliesEnabled || !isPlatformOwner) return
        val speakerName = me?.displayName?.ifBlank { null }
            ?: profile?.effectiveNickname
            ?: "Member"
        triggerRoomMemberReplies(
            speakerName = speakerName,
            speakerText = "Just spoke live on the voice microphone in the room.",
            spokenOnMic = true
        )
    }

    private fun triggerRoomMemberReplies(
        speakerName: String,
        speakerText: String,
        spokenOnMic: Boolean
    ) {
        if (!isPlatformOwner) return
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val roster = (participantsState.value as? UiState.Success)?.data.orEmpty()
        val otherMembers = roster.filter { it.userId != currentUserId }
        if (otherMembers.isEmpty()) return

        val recentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val cleanText = ChatTextFormatter.parse(speakerText).text

        activeReplyJob?.cancel()
        activeReplyJob = viewModelScope.launch {
            val result = RoomConversationAiEngine.generateMemberReplies(
                room = room,
                speakerName = speakerName,
                speakerText = cleanText,
                spokenOnMic = spokenOnMic,
                availableParticipants = otherMembers.shuffled(),
                recentMessages = recentMessages
            )
            result.onSuccess { replies ->
                val byId = otherMembers.associateBy { it.userId }
                replies.forEachIndexed { idx, reply ->
                    val participant = byId[reply.participantId] ?: return@forEachIndexed
                    delay(if (idx == 0) 900L else 1_700L)
                    repository.sendCommunityParticipantMessage(
                        roomId = roomId,
                        participant = participant,
                        text = reply.message
                    ).onFailure { err ->
                        Log.w(TAG, "Failed to post member reply", err)
                    }
                }
            }.onFailure { err ->
                Log.e(TAG, "Interactive room reply failed", err)
                _feedbackMessage.value = err.localizedMessage ?: "Room members could not reply right now."
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun flipCamera() {
        _useFrontCamera.value = !_useFrontCamera.value
    }

    fun toggleStageSeat(me: RoomParticipant?, room: ChatRoom?) {
        if (me == null || room == null) return
        viewModelScope.launch {
            val wantOnStage = !me.onStage
            if (wantOnStage) {
                val currentStageCount = (participantsState.value as? UiState.Success)
                    ?.data?.count { it.onStage } ?: 0
                if (currentStageCount >= room.maxStageSeats) {
                    _feedbackMessage.value = "Stage is full (${room.maxStageSeats} seats). Raise your hand to queue!"
                    return@launch
                }
            }
            repository.updateMyStageState(
                roomId = roomId,
                currentParticipant = me,
                onStage = wantOnStage,
                micActive = false,
                camActive = false,
                handRaised = false
            ).onFailure { _feedbackMessage.value = it.message ?: "Could not update stage seat." }
        }
    }

    fun toggleMic(me: RoomParticipant?) {
        if (me == null) return
        if (!me.onStage) {
            _feedbackMessage.value = "Take a stage seat first to turn on your mic."
            return
        }
        viewModelScope.launch {
            repository.updateMyStageState(
                roomId = roomId,
                currentParticipant = me,
                onStage = true,
                micActive = !me.micActive,
                camActive = me.camActive,
                handRaised = false
            ).onFailure { _feedbackMessage.value = it.message ?: "Could not toggle mic." }
        }
    }

    fun toggleCamera(me: RoomParticipant?) {
        if (me == null) return
        if (!me.onStage) {
            _feedbackMessage.value = "Take a stage seat first to turn on your camera."
            return
        }
        viewModelScope.launch {
            repository.updateMyStageState(
                roomId = roomId,
                currentParticipant = me,
                onStage = true,
                micActive = me.micActive,
                camActive = !me.camActive,
                handRaised = false
            ).onFailure { _feedbackMessage.value = it.message ?: "Could not toggle camera." }
        }
    }

    fun toggleHandRaised(me: RoomParticipant?) {
        if (me == null || me.onStage) return
        viewModelScope.launch {
            repository.updateMyStageState(
                roomId = roomId,
                currentParticipant = me,
                onStage = false,
                micActive = false,
                camActive = false,
                handRaised = !me.handRaised
            ).onFailure { _feedbackMessage.value = it.message ?: "Could not update hand queue." }
        }
    }

    fun setPushToTalkActive(active: Boolean, me: RoomParticipant?, room: ChatRoom?) {
        if (me == null || room == null || room.roomStatus != "live") return
        viewModelScope.launch {
            if (active) {
                if (me.onStage) {
                    if (!me.micActive) {
                        repository.updateMyStageState(
                            roomId = roomId,
                            currentParticipant = me,
                            onStage = true,
                            micActive = true,
                            camActive = me.camActive,
                            handRaised = false
                        ).onFailure { _feedbackMessage.value = it.message ?: "Could not activate PTT mic." }
                    }
                } else {
                    val currentStageCount = (participantsState.value as? UiState.Success)
                        ?.data?.count { it.onStage } ?: 0
                    if (currentStageCount < room.maxStageSeats) {
                        repository.updateMyStageState(
                            roomId = roomId,
                            currentParticipant = me,
                            onStage = true,
                            micActive = true,
                            camActive = false,
                            handRaised = false
                        ).onFailure { _feedbackMessage.value = it.message ?: "Could not take stage for PTT." }
                    } else if (!me.handRaised) {
                        repository.updateMyStageState(
                            roomId = roomId,
                            currentParticipant = me,
                            onStage = false,
                            micActive = false,
                            camActive = false,
                            handRaised = true
                        )
                        _feedbackMessage.value = "Stage full (${room.maxStageSeats}/${room.maxStageSeats}) — added you to Mic Queue!"
                    }
                }
            } else {
                if (me.onStage && me.micActive) {
                    repository.updateMyStageState(
                        roomId = roomId,
                        currentParticipant = me,
                        onStage = true,
                        micActive = false,
                        camActive = me.camActive,
                        handRaised = false
                    )
                }
            }
        }
    }

    fun moveUpInMicQueue(target: RoomParticipant, currentQueue: List<RoomParticipant>) {
        val idx = currentQueue.indexOfFirst { it.userId == target.userId }
        if (idx <= 0) return
        val reordered = currentQueue.toMutableList()
        reordered.removeAt(idx)
        reordered.add(idx - 1, target)
        viewModelScope.launch {
            reordered.forEachIndexed { pos, participant ->
                repository.updateMicQueueOrder(
                    roomId = roomId,
                    targetUserId = participant.userId,
                    handRaised = true,
                    micQueueOrder = (pos + 1L) * 10L
                )
            }
            _feedbackMessage.value = "Moved ${target.displayName} up in Mic Queue."
        }
    }

    fun lowerParticipantHand(target: RoomParticipant) {
        viewModelScope.launch {
            repository.updateMicQueueOrder(
                roomId = roomId,
                targetUserId = target.userId,
                handRaised = false,
                micQueueOrder = 0L
            ).onSuccess {
                _feedbackMessage.value = "Removed ${target.displayName} from Mic Queue."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Could not update Mic Queue."
            }
        }
    }

    fun moderateParticipant(targetUserId: String, putOnStage: Boolean) {
        viewModelScope.launch {
            repository.moderateParticipant(
                roomId = roomId,
                targetUserId = targetUserId,
                onStage = putOnStage,
                micActive = false
            ).onSuccess {
                _feedbackMessage.value = if (putOnStage) "Invited to the stage!" else "Moved to audience."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Moderation action failed."
            }
        }
    }

    fun kickParticipant(targetUserId: String, displayName: String) {
        viewModelScope.launch {
            repository.kickParticipantFromRoom(roomId, targetUserId)
                .onSuccess { _feedbackMessage.value = "$displayName removed from room." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not remove participant." }
        }
    }

    private fun applyOptimisticOverride(
        userId: String,
        transform: (ParticipantIdentityOverride) -> ParticipantIdentityOverride
    ) {
        _optimisticOverrides.update { current ->
            val updated = transform(current[userId] ?: ParticipantIdentityOverride())
            if (updated == ParticipantIdentityOverride()) {
                current - userId
            } else {
                current + (userId to updated)
            }
        }
    }

    fun ownerAwardCrown(
        target: RoomParticipant,
        crownLevel: Long,
        ownerProfile: PublicProfile?
    ) {
        val clampedLevel = crownLevel.coerceIn(0L, 5L)
        val optimisticPoints = if (clampedLevel == 0L) 0L else CrownProgression.currentThreshold(clampedLevel)
        applyOptimisticOverride(target.userId) {
            it.copy(crownLevel = clampedLevel, crownPoints = optimisticPoints)
        }
        viewModelScope.launch {
            val ownerName = ownerProfile?.effectiveNickname ?: "OWNER"
            repository.ownerSetUserCrownLevel(
                roomId = roomId,
                targetUserId = target.userId,
                targetName = target.displayName,
                newCrownLevel = clampedLevel,
                ownerName = ownerName,
                ownerPhotoUrl = ownerProfile?.photoUrl
            ).onSuccess { lvl ->
                applyOptimisticOverride(target.userId) { it.copy(crownLevel = null, crownPoints = null) }
                if (lvl > 0L) {
                    _latestGiftBurst.value = Triple(System.currentTimeMillis(), VirtualGift.ROYAL_CROWN, target.displayName)
                    _feedbackMessage.value = "Gifted ${CrownProgression.label(lvl)} to ${target.displayName} ✨"
                } else {
                    _feedbackMessage.value = "Updated crown for ${target.displayName}."
                }
            }.onFailure {
                applyOptimisticOverride(target.userId) { it.copy(crownLevel = null, crownPoints = null) }
                _feedbackMessage.value = it.message ?: "Could not award Crown."
            }
        }
    }

    fun ownerSendPoints(
        target: RoomParticipant,
        pointsAmount: Long,
        ownerProfile: PublicProfile?
    ) {
        if (pointsAmount <= 0L) return
        val predictedPoints = (target.crownPoints + pointsAmount).coerceAtMost(100_000_000L)
        val predictedLevel = maxOf(target.crownLevel, CrownProgression.levelForPoints(predictedPoints)).coerceIn(0L, 5L)
        applyOptimisticOverride(target.userId) {
            it.copy(crownLevel = predictedLevel, crownPoints = predictedPoints)
        }
        viewModelScope.launch {
            val ownerName = ownerProfile?.effectiveNickname ?: "OWNER"
            repository.ownerSendPointsToUser(
                roomId = roomId,
                targetUserId = target.userId,
                targetName = target.displayName,
                pointsAmount = pointsAmount,
                ownerName = ownerName,
                ownerPhotoUrl = ownerProfile?.photoUrl
            ).onSuccess { (nextPoints, _) ->
                applyOptimisticOverride(target.userId) { it.copy(crownLevel = null, crownPoints = null) }
                _feedbackMessage.value = "تم إرسال +$pointsAmount نقطة إلى ${target.displayName} (الإجمالي: $nextPoints)"
            }.onFailure {
                applyOptimisticOverride(target.userId) { it.copy(crownLevel = null, crownPoints = null) }
                _feedbackMessage.value = it.message ?: "Could not send points."
            }
        }
    }

    fun ownerSetNameColor(
        target: RoomParticipant,
        dyeColor: NameDyeColor,
        ownerProfile: PublicProfile?
    ) {
        applyOptimisticOverride(target.userId) { it.copy(nameColor = dyeColor.key) }
        viewModelScope.launch {
            val ownerName = ownerProfile?.effectiveNickname ?: "OWNER"
            repository.ownerSetUserNameColor(
                roomId = roomId,
                targetUserId = target.userId,
                targetName = target.displayName,
                dyeColor = dyeColor,
                ownerName = ownerName,
                ownerPhotoUrl = ownerProfile?.photoUrl
            ).onSuccess { applied ->
                applyOptimisticOverride(target.userId) { it.copy(nameColor = null) }
                _feedbackMessage.value = if (applied == NameDyeColor.NONE) {
                    "Reset nickname color for ${target.displayName}."
                } else {
                    "\uD83C\uDFA8 Dyed ${target.displayName}'s name to ${applied.label}!"
                }
            }.onFailure {
                applyOptimisticOverride(target.userId) { it.copy(nameColor = null) }
                _feedbackMessage.value = it.message ?: "Could not dye nickname color."
            }
        }
    }

    fun ownerSetFlair(target: RoomParticipant, flair: String) {
        val cleanFlair = flair.trim().take(16)
        applyOptimisticOverride(target.userId) { it.copy(flair = cleanFlair) }
        viewModelScope.launch {
            repository.ownerSetUserFlair(roomId, target.userId, cleanFlair)
                .onSuccess { applied ->
                    applyOptimisticOverride(target.userId) { it.copy(flair = null) }
                    _feedbackMessage.value = if (applied.isBlank()) {
                        "Cleared flair badge for ${target.displayName}."
                    } else {
                        "Updated ${target.displayName}'s flair to $applied"
                    }
                }
                .onFailure {
                    applyOptimisticOverride(target.userId) { it.copy(flair = null) }
                    _feedbackMessage.value = it.message ?: "Could not update flair badge."
                }
        }
    }

    fun updateMyPhoto(photoDataUrl: String?) {
        viewModelScope.launch {
            repository.updateMyPhotoUrl(photoDataUrl, activeRoomId = roomId)
                .onSuccess {
                    _feedbackMessage.value = if (photoDataUrl.isNullOrBlank()) {
                        "تمت إزالة الصورة الشخصية."
                    } else {
                        "تم تحديث صورتك الشخصية داخل الغرفة!"
                    }
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update photo." }
        }
    }

    fun ownerMuteParticipant(target: RoomParticipant) {
        viewModelScope.launch {
            val nextMic = !target.micActive
            repository.ownerMuteParticipant(roomId, target.userId, nextMic)
                .onSuccess {
                    _feedbackMessage.value = if (nextMic) "Unmuted ${target.displayName}." else "Muted ${target.displayName}'s mic."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not change mic state." }
        }
    }

    fun ownerGrantCoins(target: RoomParticipant, amount: Long) {
        viewModelScope.launch {
            repository.grantCoinsToUser(target.userId, amount)
                .onSuccess { next -> _feedbackMessage.value = "Granted +$amount Coins to ${target.displayName} (Balance: $next)." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not grant coins." }
        }
    }

    fun ownerAppointRedAdmin(
        target: RoomParticipant,
        role: String,
        jobTitle: String,
        canMintShortNicks: Boolean,
        canCloseRooms: Boolean,
        canBanUsers: Boolean,
        canManageReports: Boolean
    ) {
        viewModelScope.launch {
            val profileStub = PublicProfile(
                id = target.userId,
                userId = target.userId,
                displayName = target.displayName,
                nickname = target.displayName,
                handle = target.displayName.lowercase().replace(Regex("[^a-z0-9_]"), "").ifEmpty { "admin" }
            )
            repository.assignStaffRole(
                target = profileStub,
                role = role,
                jobTitle = jobTitle,
                canMintShortNicks = canMintShortNicks,
                canCloseRooms = canCloseRooms,
                canBanUsers = canBanUsers,
                canManageReports = canManageReports
            ).onSuccess {
                repository.syncParticipantIdentityInRoom(
                    roomId = roomId,
                    targetUserId = target.userId,
                    authorityTier = "admin",
                    staffTitle = jobTitle.trim().uppercase().ifBlank { "ADMIN" }
                )
                _feedbackMessage.value = "${target.displayName} appointed as Paltalk RED ${jobTitle.uppercase()}!"
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Could not appoint Red Admin."
            }
        }
    }

    fun ownerRevokeRedAdmin(target: RoomParticipant) {
        viewModelScope.launch {
            repository.revokeStaffRole(target.userId)
                .onSuccess {
                    repository.syncParticipantIdentityInRoom(
                        roomId = roomId,
                        targetUserId = target.userId,
                        authorityTier = "member",
                        staffTitle = ""
                    )
                    _feedbackMessage.value = "Revoked Red Admin role from ${target.displayName}."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not revoke admin role." }
        }
    }

    /** Host / platform owner: make a member a room Admin or Super Admin ("" removes the rank). */
    fun setRoomRank(target: RoomParticipant, rank: String) {
        viewModelScope.launch {
            repository.setRoomRank(roomId, target.userId, rank)
                .onSuccess {
                    _feedbackMessage.value = when (rank) {
                        "superAdmin" -> "${target.displayName} is now a Super Admin."
                        "admin" -> "${target.displayName} is now an Admin."
                        else -> "${target.displayName} is no longer room staff."
                    }
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not change the room rank." }
        }
    }

    /** Red dot: restrict / allow voice, video and text for a member. */
    fun setRestriction(target: RoomParticipant, voice: Boolean, video: Boolean, text: Boolean) {
        viewModelScope.launch {
            repository.setRestriction(roomId, target.userId, voice, video, text)
                .onSuccess {
                    _feedbackMessage.value =
                        if (!voice && !video && !text) "Red dot removed from ${target.displayName}."
                        else "Red dot set on ${target.displayName}."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not change the red dot." }
        }
    }

    /** Bounce: remove the member for 24 hours. */
    fun bounceParticipant(target: RoomParticipant) {
        viewModelScope.launch {
            repository.bounceParticipant(roomId, target.userId)
                .onSuccess { _feedbackMessage.value = "${target.displayName} was bounced for 24 hours." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not bounce the member." }
        }
    }

    /** Paltalk "remove all hands". */
    fun lowerAllHands() {
        viewModelScope.launch {
            repository.lowerAllHands(roomId)
                .onSuccess { _feedbackMessage.value = "All hands lowered." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not lower the hands." }
        }
    }

    fun ownerAssignRareNickname(target: RoomParticipant, rawNickname: String) {
        viewModelScope.launch {
            repository.mintAndAssignRareNickname(rawNickname, target.userId)
                .onSuccess { nick ->
                    repository.syncParticipantIdentityInRoom(
                        roomId = roomId,
                        targetUserId = target.userId,
                        displayName = nick
                    )
                    _feedbackMessage.value = "Assigned Rare Nickname \"$nick\" to ${target.displayName}!"
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not assign rare nickname." }
        }
    }

    fun ownerBanUser(target: RoomParticipant, reason: String) {
        viewModelScope.launch {
            repository.banUserGlobally(target.userId, target.displayName, reason)
                .onSuccess {
                    repository.kickParticipantFromRoom(roomId, target.userId)
                    _feedbackMessage.value = "${target.displayName} globally banned & removed from room."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not ban user." }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteRoomMessage(roomId, messageId)
                .onSuccess { _feedbackMessage.value = "Message removed." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not delete message." }
        }
    }

    fun toggleFeatureRoom(room: ChatRoom) {
        viewModelScope.launch {
            val next = !room.featured
            repository.setRoomFeatured(room.id, next)
                .onSuccess {
                    _feedbackMessage.value = if (next) "Room pinned to Featured Spotlight." else "Removed from Featured."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update featured status." }
        }
    }

    fun sendMessage(
        text: String,
        me: RoomParticipant?,
        profile: PublicProfile?,
        myStaffRole: StaffRole? = null,
        liveMemberRepliesEnabled: Boolean = true
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val isDisguisedOwner = isPlatformOwner && me != null && me.authorityTier == "member"
        val isStaff = myStaffRole != null || profile?.authorityTier == "admin"
        val effectiveTier = when {
            isDisguisedOwner -> "member"
            isPlatformOwner -> "owner"
            isStaff -> "admin"
            else -> "member"
        }
        val effectiveTitle = when {
            isDisguisedOwner -> ""
            isPlatformOwner -> profile?.staffTitle?.ifBlank { OWNER_DEFAULT_TITLE } ?: OWNER_DEFAULT_TITLE
            myStaffRole != null -> myStaffRole.jobTitle.ifBlank { myStaffRole.role.uppercase() }
            isStaff -> profile?.staffTitle?.ifBlank { "ADMIN" } ?: "ADMIN"
            else -> ""
        }
        val effectiveRole = when {
            isDisguisedOwner -> me?.role ?: "listener"
            isPlatformOwner -> "owner"
            isStaff -> "admin"
            else -> me?.role ?: "listener"
        }
        val effectiveSenderName = me?.displayName?.ifBlank { null }
            ?: profile?.effectiveNickname
            ?: "Member"
        val effectiveFlair = if (isDisguisedOwner) "" else (me?.flair ?: profile?.flair.orEmpty())
        val effectiveCrown = if (isDisguisedOwner) 0L else (me?.crownLevel ?: profile?.crownLevel ?: 0L)
        var messageType = "text"
        var bodyText = trimmed
        var whisperRecipientId: String? = null
        var whisperRecipientName: String? = null

        if (trimmed.startsWith("/") && trimmed.length > 2) {
            val spaceIdx = trimmed.indexOf(' ')
            if (spaceIdx > 1 && spaceIdx < trimmed.lastIndex) {
                val rawTarget = trimmed.substring(1, spaceIdx).trim()
                val whisperMsg = trimmed.substring(spaceIdx + 1).trim()
                val roster = (participantsState.value as? UiState.Success)?.data.orEmpty()
                val match = roster.firstOrNull { it.displayName.equals(rawTarget, ignoreCase = true) }
                    ?: roster.firstOrNull { it.displayName.startsWith(rawTarget, ignoreCase = true) }
                if (match == null) {
                    _feedbackMessage.value = "No user named \"$rawTarget\" in this room to whisper."
                    return
                }
                if (whisperMsg.isEmpty()) return
                messageType = "whisper"
                bodyText = whisperMsg
                whisperRecipientId = match.userId
                whisperRecipientName = match.displayName
            }
        }

        viewModelScope.launch {
            repository.sendRoomMessage(
                roomId = roomId,
                senderName = effectiveSenderName,
                senderPhotoUrl = me?.photoUrl ?: profile?.photoUrl,
                senderRole = effectiveRole,
                senderAuthorityTier = effectiveTier,
                senderStaffTitle = effectiveTitle,
                senderNameColor = me?.nameColor ?: profile?.nameColor.orEmpty(),
                senderFlair = effectiveFlair,
                senderCrownLevel = effectiveCrown,
                text = bodyText,
                messageType = messageType,
                recipientId = whisperRecipientId,
                recipientName = whisperRecipientName
            ).onSuccess {
                if (messageType == "text" && liveMemberRepliesEnabled && isPlatformOwner) {
                    triggerRoomMemberReplies(
                        speakerName = effectiveSenderName,
                        speakerText = bodyText,
                        spokenOnMic = false
                    )
                }
            }.onFailure { _feedbackMessage.value = it.message ?: "Message failed to send." }
        }
    }

    fun sendGiftToUser(
        recipient: RoomParticipant,
        gift: VirtualGift,
        me: RoomParticipant?,
        profile: PublicProfile?,
        myStaffRole: StaffRole? = null
    ) {
        val isStaff = myStaffRole != null || profile?.authorityTier == "admin"
        val effectiveTier = when {
            isPlatformOwner -> "owner"
            isStaff -> "admin"
            else -> "member"
        }
        val effectiveTitle = when {
            isPlatformOwner -> profile?.staffTitle?.ifBlank { OWNER_DEFAULT_TITLE } ?: OWNER_DEFAULT_TITLE
            myStaffRole != null -> myStaffRole.jobTitle.ifBlank { myStaffRole.role.uppercase() }
            isStaff -> profile?.staffTitle?.ifBlank { "ADMIN" } ?: "ADMIN"
            else -> ""
        }
        val effectiveRole = when {
            isPlatformOwner -> "owner"
            isStaff -> "admin"
            else -> me?.role ?: "listener"
        }
        viewModelScope.launch {
            repository.sendVirtualGiftToUser(
                roomId = roomId,
                senderName = profile?.effectiveNickname ?: me?.displayName ?: "Member",
                senderPhotoUrl = me?.photoUrl ?: profile?.photoUrl,
                senderRole = effectiveRole,
                senderAuthorityTier = effectiveTier,
                senderStaffTitle = effectiveTitle,
                senderNameColor = me?.nameColor ?: profile?.nameColor.orEmpty(),
                senderCrownLevel = me?.crownLevel ?: profile?.crownLevel ?: 0L,
                isPlatformOwner = isPlatformOwner,
                recipientId = recipient.userId,
                recipientName = recipient.displayName,
                gift = gift
            ).onSuccess {
                _latestGiftBurst.value = Triple(System.currentTimeMillis(), gift, recipient.displayName)
                _feedbackMessage.value = "Sent ${gift.emoji} ${gift.title} to ${recipient.displayName}"
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Could not send stage gift."
            }
        }
    }

    fun rechargeCoins(amount: Long) {
        viewModelScope.launch {
            repository.rechargeMyCoins(amount)
                .onSuccess { next -> _feedbackMessage.value = "+$amount coins recharged! Balance: $next coins." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not recharge coins." }
        }
    }

    fun addPal(participant: RoomParticipant) {
        viewModelScope.launch {
            repository.addPalFromParticipant(participant)
                .onSuccess { _feedbackMessage.value = "${participant.displayName} added to Pals!" }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not add Pal." }
        }
    }

    fun blockUser(targetUserId: String, targetName: String) {
        viewModelScope.launch {
            repository.blockUser(targetUserId, targetName)
                .onSuccess { _feedbackMessage.value = "$targetName blocked. Their messages are hidden." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not block user." }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, reason)
                .onSuccess { _feedbackMessage.value = "Safety report submitted. Thank you." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not submit report." }
        }
    }

    fun openWhisper(
        myName: String,
        targetUserId: String,
        targetName: String,
        onThreadReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.openOrCreateDirectThread(myName, targetUserId, targetName)
                .onSuccess { onThreadReady(it) }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not start whisper." }
        }
    }

    fun endBroadcast(onEnded: () -> Unit) {
        viewModelScope.launch {
            repository.leaveRoom(roomId)
            repository.endRoom(roomId)
                .onSuccess { onEnded() }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not end broadcast." }
        }
    }

    fun leaveRoom(onLeft: () -> Unit) {
        viewModelScope.launch {
            repository.leaveRoom(roomId)
            onLeft()
        }
    }

    private companion object {
        const val TAG = "LiveRoomVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
