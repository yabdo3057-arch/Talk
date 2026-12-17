package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BannedUser
import com.example.data.BlockedUser
import com.example.data.ChatRoom
import com.example.data.DirectThread
import com.example.data.PalEntry
import com.example.data.PaltalkCountry
import com.example.data.PlatformConfig
import com.example.data.PublicProfile
import com.example.data.RoomAgeRating
import com.example.data.RoomCategory
import com.example.data.StaffRole
import com.example.data.TalkStageRepository
import com.example.data.UiState
import com.example.data.UserStatus
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: TalkStageRepository,
    val currentUserId: String,
    initialDisplayName: String?,
    initialPhotoUrl: String?,
    val isPlatformOwner: Boolean = false
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String>("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedCountry = MutableStateFlow<String>("All")
    val selectedCountry: StateFlow<String> = _selectedCountry.asStateFlow()

    private val _roomSearchQuery = MutableStateFlow("")
    val roomSearchQuery: StateFlow<String> = _roomSearchQuery.asStateFlow()

    private val _palSearchQuery = MutableStateFlow("")
    val palSearchQuery: StateFlow<String> = _palSearchQuery.asStateFlow()

    val myProfileState: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyProfile(currentUserId)
            .map<PublicProfile?, UiState<PublicProfile?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing profile", root)
                emit(UiState.Error(root.message ?: "Unable to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observePublicRooms(currentUserId)
            .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing public rooms", root)
                emit(UiState.Error(root.message ?: "Unable to load live rooms"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myHostedRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeMyHostedRooms(currentUserId)
            .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing hosted rooms", root)
                emit(UiState.Error(root.message ?: "Unable to load your rooms"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val palsState: StateFlow<UiState<List<PalEntry>>> =
        repository.observePals(currentUserId)
            .map<List<PalEntry>, UiState<List<PalEntry>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing pals", root)
                emit(UiState.Error(root.message ?: "Unable to load Pals"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val discoverableProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeDiscoverableProfiles(currentUserId)
            .map<List<PublicProfile>, UiState<List<PublicProfile>>> { list ->
                UiState.Success(list.filter { it.userId != currentUserId })
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing member directory", root)
                emit(UiState.Error(root.message ?: "Unable to load members"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val blockedUsersState: StateFlow<UiState<List<BlockedUser>>> =
        repository.observeBlockedUsers(currentUserId)
            .map<List<BlockedUser>, UiState<List<BlockedUser>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing blocked users", root)
                emit(UiState.Error(root.message ?: "Unable to load blocked users"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val directThreadsState: StateFlow<UiState<List<DirectThread>>> =
        repository.observeDirectThreads(currentUserId)
            .map<List<DirectThread>, UiState<List<DirectThread>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing direct threads", root)
                emit(UiState.Error(root.message ?: "Unable to load whispers"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val platformConfigState: StateFlow<UiState<PlatformConfig>> =
        repository.observePlatformConfig(currentUserId)
            .map<PlatformConfig, UiState<PlatformConfig>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing platform config", root)
                emit(UiState.Success(PlatformConfig()))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(PlatformConfig()))

    val myBanState: StateFlow<UiState<BannedUser?>> =
        repository.observeMyBanRecord(currentUserId)
            .map<BannedUser?, UiState<BannedUser?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing ban record", root)
                emit(UiState.Success(null))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(null))

    val myStaffRoleState: StateFlow<UiState<StaffRole?>> =
        repository.observeMyStaffRole(currentUserId)
            .map<StaffRole?, UiState<StaffRole?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing staff role", root)
                emit(UiState.Success(null))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(null))

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName, initialPhotoUrl, isPlatformOwner)
                .onFailure { e ->
                    _feedbackMessage.value = e.message ?: "Could not initialize profile"
                }
            if (isPlatformOwner) {
                repository.ensureOwnerPracticeRoom(null)
            }
        }
    }

    fun ensurePracticeRoom(onReady: (String) -> Unit = {}) {
        viewModelScope.launch {
            val profile = (myProfileState.value as? UiState.Success)?.data
            repository.ensureOwnerPracticeRoom(profile)
                .onSuccess { roomId ->
                    onReady(roomId)
                }
                .onFailure { e ->
                    _feedbackMessage.value = e.message ?: "Could not prepare VIP practice room."
                }
        }
    }

    fun registerNickname(
        rawNickname: String,
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val isStaff = isPlatformOwner || ((myStaffRoleState.value as? UiState.Success)?.data != null)
            repository.registerMyNickname(rawNickname, allowShortRare = isStaff)
                .onSuccess { claimed ->
                    _feedbackMessage.value = "Nickname \"$claimed\" registered!"
                    onSuccess(claimed)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Could not register nickname."
                    onError(msg)
                }
        }
    }

    fun rechargeCoins(amount: Long) {
        viewModelScope.launch {
            repository.rechargeMyCoins(amount)
                .onSuccess { nextBalance ->
                    _feedbackMessage.value = "+$amount coins added! Wallet: $nextBalance coins."
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.message ?: "Could not recharge coins."
                }
        }
    }

    fun postFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectCountry(country: String) {
        _selectedCountry.value = country
    }

    fun setRoomSearchQuery(query: String) {
        _roomSearchQuery.value = query
    }

    fun setPalSearchQuery(query: String) {
        _palSearchQuery.value = query
    }

    fun createRoom(
        title: String,
        topic: String,
        category: RoomCategory,
        country: PaltalkCountry = PaltalkCountry.GLOBAL,
        ageRating: RoomAgeRating = RoomAgeRating.G,
        visibility: String,
        roomCode: String?,
        maxStageSeats: Long,
        onRoomCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val profile = (myProfileState.value as? UiState.Success)?.data
            repository.createRoom(
                hostProfile = profile,
                title = title,
                topic = topic,
                category = category,
                country = country,
                ageRating = ageRating,
                visibility = visibility,
                roomCode = roomCode,
                maxStageSeats = maxStageSeats,
                isPlatformOwner = isPlatformOwner
            ).onSuccess { roomId ->
                onRoomCreated(roomId)
            }.onFailure { error ->
                _feedbackMessage.value = error.message ?: "Could not create room."
            }
        }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch {
            repository.deleteRoom(roomId)
                .onSuccess { _feedbackMessage.value = "Room removed." }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to remove room." }
        }
    }

    fun addPal(profile: PublicProfile) {
        viewModelScope.launch {
            repository.addPal(profile)
                .onSuccess { _feedbackMessage.value = "${profile.displayName} added to your Pals!" }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not add Pal." }
        }
    }

    fun removePal(palUserId: String) {
        viewModelScope.launch {
            repository.removePal(palUserId)
                .onSuccess { _feedbackMessage.value = "Removed from Pals." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not remove Pal." }
        }
    }

    fun openDirectChat(
        partnerId: String,
        partnerName: String,
        onThreadReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val myName = (myProfileState.value as? UiState.Success)?.data?.displayName ?: "Member"
            repository.openOrCreateDirectThread(
                myName = myName,
                partnerId = partnerId,
                partnerName = partnerName
            ).onSuccess { threadId ->
                onThreadReady(threadId)
            }.onFailure { error ->
                _feedbackMessage.value = error.message ?: "Could not open whisper chat."
            }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        status: UserStatus
    ) {
        viewModelScope.launch {
            repository.updateMyProfile(displayName, handle, bio, status)
                .onSuccess { _feedbackMessage.value = "Studio profile updated!" }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update profile." }
        }
    }

    fun updateStatus(status: UserStatus) {
        viewModelScope.launch {
            repository.updateMyStatus(status)
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update status." }
        }
    }

    fun updateDiscoverable(discoverable: Boolean) {
        viewModelScope.launch {
            repository.updateMyDiscoverable(discoverable)
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update privacy." }
        }
    }

    fun updateMyPhoto(photoDataUrl: String?) {
        viewModelScope.launch {
            repository.updateMyPhotoUrl(photoDataUrl)
                .onSuccess {
                    _feedbackMessage.value = if (photoDataUrl.isNullOrBlank()) {
                        "تمت إزالة الصورة الشخصية."
                    } else {
                        "تم تحديث صورتك الشخصية بنجاح!"
                    }
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update profile photo." }
        }
    }

    fun unblockUser(blockedUserId: String) {
        viewModelScope.launch {
            repository.unblockUser(blockedUserId)
                .onSuccess { _feedbackMessage.value = "User unblocked." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not unblock user." }
        }
    }

    fun ownerSetPalCrownLevel(targetUserId: String, targetName: String, crownLevel: Long) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            val myProf = (myProfileState.value as? UiState.Success)?.data
            repository.ownerSetUserCrownLevel(
                roomId = "",
                targetUserId = targetUserId,
                targetName = targetName,
                newCrownLevel = crownLevel,
                ownerName = myProf?.effectiveNickname ?: "OWNER",
                ownerPhotoUrl = myProf?.photoUrl
            ).onSuccess {
                _feedbackMessage.value = if (crownLevel > 0L) "تم تحديث تاج $targetName بنجاح 👑"
                else "تم سحب التاج من $targetName."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not update crown."
            }
        }
    }

    fun ownerSetPalNameColor(targetUserId: String, targetName: String, dyeColor: com.example.data.NameDyeColor) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            val myProf = (myProfileState.value as? UiState.Success)?.data
            repository.ownerSetUserNameColor(
                roomId = "",
                targetUserId = targetUserId,
                targetName = targetName,
                dyeColor = dyeColor,
                ownerName = myProf?.effectiveNickname ?: "OWNER",
                ownerPhotoUrl = myProf?.photoUrl
            ).onSuccess {
                _feedbackMessage.value = "تم تغيير لون اسم $targetName بنجاح 🎨"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not update name color."
            }
        }
    }

    fun ownerSetPalFlair(targetUserId: String, flair: String) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            repository.ownerSetUserFlair(roomId = "", targetUserId = targetUserId, flair = flair)
                .onSuccess {
                    _feedbackMessage.value = if (flair.isBlank()) "تم إزالة الشارة." else "تم تحديث الشارة $flair"
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.message ?: "Could not update flair."
                }
        }
    }

    fun ownerSendPointsToPal(targetUserId: String, targetName: String, pointsAmount: Long) {
        if (!isPlatformOwner || pointsAmount <= 0L) return
        viewModelScope.launch {
            val myProf = (myProfileState.value as? UiState.Success)?.data
            repository.ownerSendPointsToUser(
                roomId = "",
                targetUserId = targetUserId,
                targetName = targetName,
                pointsAmount = pointsAmount,
                ownerName = myProf?.effectiveNickname ?: "OWNER",
                ownerPhotoUrl = myProf?.photoUrl
            ).onSuccess { (nextPoints, _) ->
                _feedbackMessage.value = "تم إرسال +$pointsAmount نقطة إلى $targetName (الإجمالي: $nextPoints) ✨"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not send points."
            }
        }
    }

    fun syncCommunityRoomsAndUsers(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val myProf = (myProfileState.value as? UiState.Success)?.data
            repository.ensureOwnerPracticeRoom(myProf)
                .onSuccess {
                    _feedbackMessage.value = "تمت مزامنة جميع الغرف والأعضاء مع قاعدة البيانات بنجاح!"
                    onDone(true)
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.message ?: "Sync failed."
                    onDone(false)
                }
        }
    }

    fun ownerGrantCoinsToPal(targetUserId: String, targetName: String, amount: Long = 5000L) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            repository.grantCoinsToUser(targetUserId, amount)
                .onSuccess { _feedbackMessage.value = "تم شحن +$amount كوينز لحساب $targetName 💎" }
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Could not grant coins." }
        }
    }

    fun ownerAppointPalRedAdmin(
        targetUserId: String,
        targetName: String,
        role: String,
        jobTitle: String,
        canMintShortNicks: Boolean = true,
        canCloseRooms: Boolean = true,
        canBanUsers: Boolean = true,
        canManageReports: Boolean = true
    ) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            val targetProfile = (discoverableProfilesState.value as? UiState.Success)
                ?.data
                ?.firstOrNull { it.userId == targetUserId }
                ?: PublicProfile(
                    userId = targetUserId,
                    displayName = targetName,
                    handle = targetName
                )
            repository.assignStaffRole(
                target = targetProfile,
                role = role,
                jobTitle = jobTitle,
                canMintShortNicks = canMintShortNicks,
                canCloseRooms = canCloseRooms,
                canBanUsers = canBanUsers,
                canManageReports = canManageReports
            ).onSuccess {
                _feedbackMessage.value = "تم تعيين $targetName ($jobTitle) بالإدارة الحمراء 🛡️"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not appoint admin."
            }
        }
    }

    fun ownerRevokePalRedAdmin(targetUserId: String, targetName: String) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            repository.revokeStaffRole(targetUserId)
                .onSuccess { _feedbackMessage.value = "تم سحب صلاحيات الإدارة من $targetName." }
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Could not revoke admin." }
        }
    }

    fun ownerAssignPalRareNick(targetUserId: String, rawRareNick: String) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            repository.mintAndAssignRareNickname(rawRareNick, targetUserId)
                .onSuccess { nick -> _feedbackMessage.value = "تم تعيين النيك النادر ($nick) بنجاح!" }
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Could not assign rare nick." }
        }
    }

    fun ownerBanPalGlobally(targetUserId: String, targetName: String, reason: String) {
        if (!isPlatformOwner) return
        viewModelScope.launch {
            repository.banUserGlobally(targetUserId, targetName, reason)
                .onSuccess { _feedbackMessage.value = "تم حظر $targetName نهائياً." }
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Could not ban user." }
        }
    }

    fun blockUser(targetUserId: String, displayName: String) {
        viewModelScope.launch {
            repository.blockUser(targetUserId, displayName)
                .onSuccess { _feedbackMessage.value = "Blocked $displayName." }
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Could not block user." }
        }
    }

    suspend fun markAwayBeforeSignOut() {
        runCatching { repository.updateMyStatus(UserStatus.AWAY) }
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
