package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DirectThread
import com.example.data.PalEntry
import com.example.data.PublicProfile
import com.example.data.RoomParticipant
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PalGroupedContextMenuDialog
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.RoomAppointRedAdminDialog
import com.example.ui.components.RoomGlobalBanDialog
import com.example.ui.components.RoomRareNicknameDialog
import com.example.ui.components.SendCustomPointsDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatShortTime
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.viewmodel.MainViewModel

@Composable
fun PalsAndMessagesScreen(
    viewModel: MainViewModel,
    onOpenDirectThread: (String) -> Unit,
    isOwner: Boolean = false,
    modifier: Modifier = Modifier
) {
    val threadsState by viewModel.directThreadsState.collectAsStateWithLifecycle()
    val palsState by viewModel.palsState.collectAsStateWithLifecycle()
    val directoryState by viewModel.discoverableProfilesState.collectAsStateWithLifecycle()
    val blockedState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.palSearchQuery.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Whispers, 1 = Pals & Directory
    var contextMenuTarget by remember { mutableStateOf<Pair<RoomParticipant, Boolean>?>(null) }
    var appointAdminTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var rareNickTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var globalBanTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var customPointsTarget by remember { mutableStateOf<RoomParticipant?>(null) }

    val blockedIds = (blockedState as? UiState.Success)?.data
        ?.map { it.blockedUserId }?.toSet().orEmpty()
    val pals = (palsState as? UiState.Success)?.data.orEmpty()
    val palIdSet = remember(pals) { pals.map { it.palUserId }.toSet() }
    val profilesById = remember(directoryState) {
        (directoryState as? UiState.Success)?.data.orEmpty().associateBy { it.userId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pals_header") {
            Column {
                Text(
                    text = "Pals & Whispers",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Private 1-on-1 chats and community members",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "pals_segment") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_whispers")
                ) {
                    Text("Whispers")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_pals_directory")
                ) {
                    Text("Pals & Directory")
                }
            }
        }

        if (selectedTab == 0) {
            when (val state = threadsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Forum,
                            title = "Unable to load whispers",
                            subtitle = state.message
                        )
                    }
                }

                is UiState.Success -> {
                    val visibleThreads = state.data.filter {
                        it.partnerId(viewModel.currentUserId) !in blockedIds
                    }
                    if (visibleThreads.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.Forum,
                                title = stringResource(R.string.empty_dms_title),
                                subtitle = stringResource(R.string.empty_dms_subtitle),
                                actionLabel = "Browse Members",
                                onActionClick = { selectedTab = 1 }
                            )
                        }
                    } else {
                        items(visibleThreads, key = { it.id }) { thread ->
                            DirectThreadRow(
                                thread = thread,
                                currentUserId = viewModel.currentUserId,
                                onClick = { onOpenDirectThread(thread.id) }
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "pals_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::setPalSearchQuery,
                    placeholder = { Text(stringResource(R.string.search_pals_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setPalSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pal_search_input")
                )
            }

            if (pals.isNotEmpty()) {
                item(key = "my_pals_heading") {
                    Text(
                        text = "YOUR PALS (${pals.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                items(pals, key = { "pal_${it.palUserId}" }) { pal ->
                    val liveProf = profilesById[pal.palUserId]
                    val palParticipant = RoomParticipant(
                        userId = pal.palUserId,
                        displayName = liveProf?.effectiveNickname ?: pal.displayName,
                        photoUrl = liveProf?.photoUrl ?: pal.photoUrl,
                        role = if (liveProf?.authorityTier == "owner") "owner" else if (liveProf?.authorityTier == "admin") "admin" else "listener",
                        authorityTier = liveProf?.authorityTier ?: "member",
                        staffTitle = liveProf?.staffTitle.orEmpty(),
                        crownLevel = liveProf?.crownLevel ?: 0L,
                        nameColor = liveProf?.nameColor.orEmpty(),
                        flair = liveProf?.flair.orEmpty()
                    )
                    PalRowCard(
                        pal = pal,
                        liveProfile = liveProf,
                        onWhisper = {
                            viewModel.openDirectChat(pal.palUserId, palParticipant.displayName, onOpenDirectThread)
                        },
                        onOpenMenu = {
                            contextMenuTarget = palParticipant to true
                        }
                    )
                }
            }

            item(key = "directory_heading") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "COMMUNITY DIRECTORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (val dirState = directoryState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.PeopleOutline,
                            title = "Could not load directory",
                            subtitle = dirState.message
                        )
                    }
                }

                is UiState.Success -> {
                    val q = searchQuery.trim()
                    val members = dirState.data.filter { profile ->
                        profile.userId !in blockedIds &&
                            (q.isEmpty() ||
                                profile.displayName.contains(q, ignoreCase = true) ||
                                profile.handle.contains(q, ignoreCase = true))
                    }
                    if (members.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.PeopleOutline,
                                title = "No other members found",
                                subtitle = "Invite friends to sign in to TalkStage or join a live room together!"
                            )
                        }
                    } else {
                        items(members, key = { "dir_${it.userId}" }) { member ->
                            val memberParticipant = RoomParticipant(
                                userId = member.userId,
                                displayName = member.effectiveNickname,
                                photoUrl = member.photoUrl,
                                role = if (member.authorityTier == "owner") "owner" else if (member.authorityTier == "admin") "admin" else "listener",
                                authorityTier = member.authorityTier,
                                staffTitle = member.staffTitle,
                                crownLevel = member.crownLevel,
                                nameColor = member.nameColor,
                                flair = member.flair
                            )
                            DirectoryMemberCard(
                                profile = member,
                                isAlreadyPal = member.userId in palIdSet,
                                onTogglePal = {
                                    if (member.userId in palIdSet) {
                                        viewModel.removePal(member.userId)
                                    } else {
                                        viewModel.addPal(member)
                                    }
                                },
                                onWhisper = {
                                    viewModel.openDirectChat(member.userId, member.effectiveNickname, onOpenDirectThread)
                                },
                                onOpenMenu = {
                                    contextMenuTarget = memberParticipant to (member.userId in palIdSet)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val menuPair = contextMenuTarget
    val activeTarget = menuPair?.first?.let { target ->
        val live = profilesById[target.userId]
        if (live != null) {
            target.copy(
                displayName = live.effectiveNickname,
                photoUrl = live.photoUrl,
                authorityTier = live.authorityTier,
                staffTitle = live.staffTitle,
                crownLevel = live.crownLevel,
                nameColor = live.nameColor,
                flair = live.flair
            )
        } else target
    }
    if (activeTarget != null && menuPair != null) {
        val targetIsPal = activeTarget.userId in palIdSet
        val liveProfForPal = profilesById[activeTarget.userId]
        PalGroupedContextMenuDialog(
            displayName = activeTarget.displayName,
            photoUrl = activeTarget.photoUrl,
            authorityTier = activeTarget.authorityTier,
            staffTitle = activeTarget.staffTitle,
            crownLevel = activeTarget.crownLevel,
            nameColor = activeTarget.nameColor,
            flair = activeTarget.flair,
            isViewerOwner = isOwner,
            isAlreadyPal = targetIsPal,
            onDismiss = { contextMenuTarget = null },
            onWhisper = {
                contextMenuTarget = null
                viewModel.openDirectChat(activeTarget.userId, activeTarget.displayName, onOpenDirectThread)
            },
            onAddPal = if (!targetIsPal && liveProfForPal != null) {
                {
                    contextMenuTarget = null
                    viewModel.addPal(liveProfForPal)
                }
            } else null,
            onRemovePal = if (targetIsPal) {
                {
                    contextMenuTarget = null
                    viewModel.removePal(activeTarget.userId)
                }
            } else null,
            onBlockUser = {
                contextMenuTarget = null
                viewModel.blockUser(activeTarget.userId, activeTarget.displayName)
            },
            onAwardCrownLevel = if (isOwner) { lvl ->
                viewModel.ownerSetPalCrownLevel(activeTarget.userId, activeTarget.displayName, lvl)
            } else null,
            onSetNameColor = if (isOwner) { dye ->
                viewModel.ownerSetPalNameColor(activeTarget.userId, activeTarget.displayName, dye)
            } else null,
            onSetFlair = if (isOwner) { flair ->
                viewModel.ownerSetPalFlair(activeTarget.userId, flair)
            } else null,
            onSendPoints = if (isOwner) { pts ->
                contextMenuTarget = null
                viewModel.ownerSendPointsToPal(activeTarget.userId, activeTarget.displayName, pts)
            } else null,
            onSendCustomPoints = if (isOwner) {
                {
                    contextMenuTarget = null
                    customPointsTarget = activeTarget
                }
            } else null,
            onGrantCoins = if (isOwner) {
                {
                    contextMenuTarget = null
                    viewModel.ownerGrantCoinsToPal(activeTarget.userId, activeTarget.displayName)
                }
            } else null,
            onAssignRareNick = if (isOwner) {
                {
                    contextMenuTarget = null
                    rareNickTarget = activeTarget
                }
            } else null,
            onAppointRedAdmin = if (isOwner) {
                {
                    contextMenuTarget = null
                    appointAdminTarget = activeTarget
                }
            } else null,
            onRevokeRedAdmin = if (isOwner) {
                {
                    contextMenuTarget = null
                    viewModel.ownerRevokePalRedAdmin(activeTarget.userId, activeTarget.displayName)
                }
            } else null,
            onGlobalBan = if (isOwner) {
                {
                    contextMenuTarget = null
                    globalBanTarget = activeTarget
                }
            } else null
        )
    }

    val pointsTarget = customPointsTarget
    if (pointsTarget != null && isOwner) {
        SendCustomPointsDialog(
            targetName = pointsTarget.displayName,
            onDismiss = { customPointsTarget = null },
            onConfirm = { pts ->
                customPointsTarget = null
                viewModel.ownerSendPointsToPal(pointsTarget.userId, pointsTarget.displayName, pts)
            }
        )
    }

    val appointTarget = appointAdminTarget
    if (appointTarget != null && isOwner) {
        RoomAppointRedAdminDialog(
            target = appointTarget,
            onDismiss = { appointAdminTarget = null },
            onConfirm = { role, jobTitle, canMintShortNicks, canCloseRooms, canBanUsers, canManageReports ->
                appointAdminTarget = null
                viewModel.ownerAppointPalRedAdmin(
                    targetUserId = appointTarget.userId,
                    targetName = appointTarget.displayName,
                    role = role,
                    jobTitle = jobTitle,
                    canMintShortNicks = canMintShortNicks,
                    canCloseRooms = canCloseRooms,
                    canBanUsers = canBanUsers,
                    canManageReports = canManageReports
                )
            }
        )
    }

    val rareTarget = rareNickTarget
    if (rareTarget != null && isOwner) {
        RoomRareNicknameDialog(
            target = rareTarget,
            onDismiss = { rareNickTarget = null },
            onConfirm = { rareNick ->
                rareNickTarget = null
                viewModel.ownerAssignPalRareNick(rareTarget.userId, rareNick)
            }
        )
    }

    val banTarget = globalBanTarget
    if (banTarget != null && isOwner) {
        RoomGlobalBanDialog(
            target = banTarget,
            onDismiss = { globalBanTarget = null },
            onConfirm = { reason ->
                globalBanTarget = null
                viewModel.ownerBanPalGlobally(banTarget.userId, banTarget.displayName, reason)
            }
        )
    }
}

@Composable
private fun DirectThreadRow(
    thread: DirectThread,
    currentUserId: String,
    onClick: () -> Unit
) {
    val partnerName = thread.partnerName(currentUserId)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("dm_thread_${thread.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                displayName = partnerName,
                photoUrl = null,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = partnerName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatShortTime(thread.updatedAt ?: thread.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = thread.lastMessageText.ifBlank { "Tap to start whispering…" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PalRowCard(
    pal: PalEntry,
    liveProfile: PublicProfile?,
    onWhisper: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val tier = liveProfile?.authorityTier ?: "member"
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .pointerInput(pal.palUserId) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            onOpenMenu()
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onWhisper,
                onLongClick = onOpenMenu
            )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                displayName = liveProfile?.effectiveNickname ?: pal.displayName,
                photoUrl = liveProfile?.photoUrl ?: pal.photoUrl,
                size = 44.dp,
                status = liveProfile?.status ?: "online",
                isOwner = tier == "owner"
            )
            Column(modifier = Modifier.weight(1f)) {
                PaltalkNameplate(
                    name = liveProfile?.effectiveNickname ?: pal.displayName,
                    authorityTier = tier,
                    staffTitle = liveProfile?.staffTitle.orEmpty(),
                    role = if (tier == "owner") "owner" else if (tier == "admin") "admin" else "listener",
                    crownLevel = liveProfile?.crownLevel ?: 0L,
                    nameColor = liveProfile?.nameColor.orEmpty(),
                    flair = liveProfile?.flair.orEmpty(),
                    compact = true,
                    onDarkSurface = false
                )
                Text(
                    text = "@${pal.handle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onWhisper,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = stringResource(R.string.action_whisper),
                    tint = ElectricCyan
                )
            }
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pal_tab_menu_${pal.palUserId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DirectoryMemberCard(
    profile: PublicProfile,
    isAlreadyPal: Boolean,
    onTogglePal: () -> Unit,
    onWhisper: () -> Unit,
    onOpenMenu: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .pointerInput(profile.userId) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            onOpenMenu()
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onWhisper,
                onLongClick = onOpenMenu
            )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                displayName = profile.effectiveNickname,
                photoUrl = profile.photoUrl,
                size = 44.dp,
                status = profile.status,
                isOwner = profile.authorityTier == "owner"
            )
            Column(modifier = Modifier.weight(1f)) {
                PaltalkNameplate(
                    name = profile.effectiveNickname,
                    authorityTier = profile.authorityTier,
                    staffTitle = profile.staffTitle,
                    role = if (profile.authorityTier == "owner") "owner" else if (profile.authorityTier == "admin") "admin" else "listener",
                    crownLevel = profile.crownLevel,
                    nameColor = profile.nameColor,
                    flair = profile.flair,
                    compact = true,
                    onDarkSurface = false
                )
                Text(
                    text = "@${profile.handle} · ${profile.bio.ifBlank { "TalkStage member" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onTogglePal,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isAlreadyPal) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                    contentDescription = if (isAlreadyPal) stringResource(R.string.action_remove_pal)
                    else stringResource(R.string.action_add_pal),
                    tint = if (isAlreadyPal) CoralPulse else LiveEmerald
                )
            }
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dir_member_menu_${profile.userId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
