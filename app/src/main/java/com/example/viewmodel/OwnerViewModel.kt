package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BannedUser
import com.example.data.ChatRoom
import com.example.data.NicknameClaim
import com.example.data.PlatformConfig
import com.example.data.PublicProfile
import com.example.data.SafetyReport
import com.example.data.StaffRole
import com.example.data.TalkStageRepository
import com.example.data.UiState
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OwnerViewModel(
    private val repository: TalkStageRepository,
    val ownerUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val platformConfigState: StateFlow<UiState<PlatformConfig>> =
        repository.observePlatformConfig(ownerUserId)
            .map<PlatformConfig, UiState<PlatformConfig>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing platform config", root)
                emit(UiState.Error(root.message ?: "Unable to load platform config"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeAllProfilesForOwner(ownerUserId)
            .map<List<PublicProfile>, UiState<List<PublicProfile>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing all profiles", root)
                emit(UiState.Error(root.message ?: "Unable to load accounts"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val staffRolesState: StateFlow<UiState<List<StaffRole>>> =
        repository.observeAllStaffRoles(ownerUserId)
            .map<List<StaffRole>, UiState<List<StaffRole>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing staff roles", root)
                emit(UiState.Error(root.message ?: "Unable to load staff roles"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeAllRoomsForOwner(ownerUserId)
            .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing all rooms", root)
                emit(UiState.Error(root.message ?: "Unable to load rooms"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val bannedUsersState: StateFlow<UiState<List<BannedUser>>> =
        repository.observeBannedUsers(ownerUserId)
            .map<List<BannedUser>, UiState<List<BannedUser>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing banned users", root)
                emit(UiState.Error(root.message ?: "Unable to load banned list"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val reportsState: StateFlow<UiState<List<SafetyReport>>> =
        repository.observeAllReports(ownerUserId)
            .map<List<SafetyReport>, UiState<List<SafetyReport>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing reports", root)
                emit(UiState.Error(root.message ?: "Unable to load reports"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val nicknamesState: StateFlow<UiState<List<NicknameClaim>>> =
        repository.observeAllNicknames(ownerUserId)
            .map<List<NicknameClaim>, UiState<List<NicknameClaim>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing nicknames", root)
                emit(UiState.Error(root.message ?: "Unable to load nicknames"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun savePlatformConfig(
        announcementBanner: String,
        maintenanceMode: Boolean,
        allowRoomCreation: Boolean,
        globalChatEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePlatformConfig(
                announcementBanner = announcementBanner,
                maintenanceMode = maintenanceMode,
                allowRoomCreation = allowRoomCreation,
                globalChatEnabled = globalChatEnabled
            ).onSuccess {
                _feedbackMessage.value = "Global platform controls saved."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Could not save global settings."
            }
        }
    }

    fun assignStaffRole(
        target: PublicProfile,
        role: String,
        jobTitle: String,
        canMintShortNicks: Boolean,
        canCloseRooms: Boolean,
        canBanUsers: Boolean,
        canManageReports: Boolean
    ) {
        viewModelScope.launch {
            repository.assignStaffRole(
                target = target,
                role = role,
                jobTitle = jobTitle,
                canMintShortNicks = canMintShortNicks,
                canCloseRooms = canCloseRooms,
                canBanUsers = canBanUsers,
                canManageReports = canManageReports
            ).onSuccess {
                _feedbackMessage.value = "${target.effectiveNickname} appointed as RED $jobTitle."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Could not assign staff role."
            }
        }
    }

    fun mintRareNickname(rawNickname: String, targetUserId: String, targetLabel: String) {
        viewModelScope.launch {
            repository.mintAndAssignRareNickname(rawNickname, targetUserId)
                .onSuccess { nick ->
                    val suffix = if (targetUserId.isBlank()) "reserved in registry" else "assigned to $targetLabel"
                    _feedbackMessage.value = "Rare nickname \"$nick\" $suffix!"
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Could not mint nickname."
                }
        }
    }

    fun grantCoins(targetUserId: String, targetName: String, amount: Long) {
        viewModelScope.launch {
            repository.grantCoinsToUser(targetUserId, amount)
                .onSuccess { next ->
                    _feedbackMessage.value = "Granted +$amount coins to $targetName (Balance: $next)."
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Could not grant coins."
                }
        }
    }

    fun revokeStaffRole(targetUserId: String, displayName: String) {
        viewModelScope.launch {
            repository.revokeStaffRole(targetUserId)
                .onSuccess { _feedbackMessage.value = "Staff role revoked for $displayName." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not revoke staff role." }
        }
    }

    fun banUser(targetUserId: String, displayName: String, reason: String) {
        viewModelScope.launch {
            repository.banUserGlobally(targetUserId, displayName, reason)
                .onSuccess { _feedbackMessage.value = "$displayName globally banned." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not ban user." }
        }
    }

    fun unbanUser(targetUserId: String, displayName: String) {
        viewModelScope.launch {
            repository.unbanUserGlobally(targetUserId)
                .onSuccess { _feedbackMessage.value = "$displayName unbanned." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not unban user." }
        }
    }

    fun toggleRoomFeatured(room: ChatRoom) {
        viewModelScope.launch {
            val next = !room.featured
            repository.setRoomFeatured(room.id, next)
                .onSuccess {
                    _feedbackMessage.value = if (next) "\"${room.title}\" featured in Spotlight."
                    else "\"${room.title}\" unfeatured."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update room." }
        }
    }

    fun toggleRoomLiveStatus(room: ChatRoom) {
        viewModelScope.launch {
            val next = if (room.roomStatus == "live") "ended" else "live"
            repository.setRoomStatus(room.id, next)
                .onSuccess {
                    _feedbackMessage.value = if (next == "ended") "Force-closed \"${room.title}\"."
                    else "Reopened \"${room.title}\"."
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update room status." }
        }
    }

    fun deleteRoom(room: ChatRoom) {
        viewModelScope.launch {
            repository.deleteRoom(room.id)
                .onSuccess { _feedbackMessage.value = "Permanently deleted \"${room.title}\"." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not delete room." }
        }
    }

    fun resolveReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            repository.resolveReport(reportId, status, note)
                .onSuccess { _feedbackMessage.value = "Report marked as $status." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not update report." }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            repository.deleteReport(reportId)
                .onSuccess { _feedbackMessage.value = "Report deleted." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not delete report." }
        }
    }

    private companion object {
        const val TAG = "OwnerVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
