package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.rounded.Settings
import com.example.R
import com.example.data.ChatRoom
import com.example.data.CrownProgression
import com.example.data.LocalAppStrings
import com.example.data.PaltalkCountry
import com.example.data.PlatformConfig
import com.example.data.PublicProfile
import com.example.data.RoomAgeRating
import com.example.data.RoomCategory
import com.example.data.RoomParticipant
import com.example.data.UiState
import com.example.data.UserStatus
import com.example.ui.components.BespokeCrownEmblem
import com.example.ui.components.CoinRechargeDialog
import com.example.ui.components.CoinWalletPill
import com.example.ui.components.CreateRoomBottomSheet
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LivePillBadge
import com.example.ui.components.PalGroupedContextMenuDialog
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.RoomAppointRedAdminDialog
import com.example.ui.components.RoomBannerImage
import com.example.ui.components.RoomGlobalBanDialog
import com.example.ui.components.RoomRareNicknameDialog
import com.example.ui.components.SendCustomPointsDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.crownColorForLevel
import com.example.ui.components.encodeAvatarUriToDataUrl
import com.example.ui.components.nameDyeColorFor
import com.example.auth.PaltalkCommunityBubbleLogo
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkBlue
import com.example.ui.theme.PaltalkBlueDark
import com.example.ui.theme.PaltalkChatWhite
import com.example.ui.theme.PaltalkMessengerHeaderBottom
import com.example.ui.theme.PaltalkMessengerHeaderTop
import com.example.ui.theme.PaltalkRoomLinkBlue
import com.example.ui.theme.PaltalkSectionBar
import com.example.ui.theme.PaltalkUpgradeOrange
import com.example.ui.theme.StageAmber
import com.example.viewmodel.MainViewModel

/**
 * Classic Paltalk Messenger Home Screen:
 * 1. Top Personal Identity Strip: Nickname + Earned/Recharged Crown RIGHT NEXT TO IT + Points + Coins.
 * 2. Friends / Pals List directly underneath (online pals with their Crown & Name Dye Color + Whisper).
 * 3. Rooms Entry Section underneath opening the sleek Countries & Rooms Directory (Arab World + International).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoverRoomsScreen(
    viewModel: MainViewModel,
    onOpenRoom: (String) -> Unit,
    onOpenDirectThread: (String) -> Unit = {},
    onOpenPalsTab: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    isOwner: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val myHostedRoomsState by viewModel.myHostedRoomsState.collectAsStateWithLifecycle()
    val palsState by viewModel.palsState.collectAsStateWithLifecycle()
    val discoverableProfilesState by viewModel.discoverableProfilesState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
    val searchQuery by viewModel.roomSearchQuery.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val myStaffRoleState by viewModel.myStaffRoleState.collectAsStateWithLifecycle()
    val platformConfigState by viewModel.platformConfigState.collectAsStateWithLifecycle()
    val myBanState by viewModel.myBanState.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    val platformConfig = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()
    val myBan = (myBanState as? UiState.Success)?.data
    val myStaffRole = (myStaffRoleState as? UiState.Success)?.data
    val pals = (palsState as? UiState.Success)?.data.orEmpty()
    val profilesById = remember(discoverableProfilesState) {
        (discoverableProfilesState as? UiState.Success)?.data.orEmpty().associateBy { it.userId }
    }
    val allPublicRooms = (publicRoomsState as? UiState.Success)?.data.orEmpty()

    val isRestricted = !isOwner && (myBan != null || platformConfig.maintenanceMode)
    val canCreateRooms = isOwner || (myBan == null && !platformConfig.maintenanceMode && platformConfig.allowRoomCreation)

    // Classic Paltalk flow: Start on Messenger Home (Nick+Crown -> Pals -> Rooms button),
    // tap Rooms to open the full Countries & Rooms Directory browser!
    var showRoomsBrowser by remember { mutableStateOf(false) }
    var friendsExpanded by remember { mutableStateOf(true) }
    // Split-pane fraction for the bottom Chat Rooms drawer (0f = docked at bottom so Friends fills entire screen; 0.46f = classic middle split)
    var chatRoomsFraction by remember { mutableFloatStateOf(0.46f) }
    var isDraggingRoomsDivider by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Live Lobby, 1 = My Rooms
    var directoryRegionTab by remember { mutableIntStateOf(0) } // 0 = Arab World, 1 = International
    var showCreateSheet by remember { mutableStateOf(false) }
    var showRechargeDialog by remember { mutableStateOf(false) }
    var pendingPrivateRoom by remember { mutableStateOf<ChatRoom?>(null) }
    var passcodeInput by remember { mutableStateOf("") }
    var passcodeError by remember { mutableStateOf<String?>(null) }
    var palMenuTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var palCustomPointsTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var palAppointAdminTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var palRareNickTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var palGlobalBanTarget by remember { mutableStateOf<RoomParticipant?>(null) }

    val activeState = if (selectedTab == 0) publicRoomsState else myHostedRoomsState
    val categories = remember { listOf("All") + RoomCategory.allLabels }

    val effectiveTier = when {
        isOwner || myProfile?.authorityTier == "owner" -> "owner"
        myStaffRole != null || myProfile?.authorityTier == "admin" -> "admin"
        else -> "member"
    }
    val effectiveTitle = when {
        effectiveTier == "owner" -> myProfile?.staffTitle?.ifBlank { "OWNER" } ?: "OWNER"
        myStaffRole != null -> myStaffRole.jobTitle.ifBlank { myStaffRole.role.uppercase() }
        else -> myProfile?.staffTitle.orEmpty()
    }

    val attemptJoinRoom: (ChatRoom) -> Unit = { room ->
        if (isRestricted) {
            viewModel.postFeedback(
                if (myBan != null) "Your account is suspended."
                else "Platform maintenance mode is active."
            )
        } else if (room.visibility == "private" &&
            !room.roomCode.isNullOrBlank() &&
            room.hostId != viewModel.currentUserId &&
            !isOwner
        ) {
            pendingPrivateRoom = room
            passcodeInput = ""
            passcodeError = null
        } else {
            onOpenRoom(room.id)
        }
    }

    val homePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeAvatarUriToDataUrl(context, uri)
            if (encoded != null) {
                viewModel.updateMyPhoto(encoded)
            }
        }
    }

    BackHandler(enabled = showRoomsBrowser) {
        showRoomsBrowser = false
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!showRoomsBrowser) {
            // =========================================================================
            // CLASSIC PALTALK MESSENGER HOME (TRUE VERTICAL SPLIT-PANE):
            // Top: Nickname + Crown -> Flexible Middle: Friends List ->
            // Bottom Draggable/Dockable Pane: Chat Rooms bar slides all the way down
            // to the bottom so the ENTIRE list above becomes Friends!
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PaltalkChatWhite)
            ) {
                // 1. CLASSIC PALTALK STEEL-BLUE MESSENGER TOP HEADER (Image 3)
                PaltalkTopIdentityCard(
                    profile = myProfile,
                    effectiveTier = effectiveTier,
                    effectiveTitle = effectiveTitle,
                    isOwner = isOwner,
                    onStatusSelected = { viewModel.updateStatus(it) },
                    onChangePhoto = {
                        homePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenRecharge = { showRechargeDialog = true },
                    onOpenSettings = onOpenSettings
                )

                // Global Owner Announcement Banner
                if (platformConfig.announcementBanner.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = StageAmber.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, StageAmber.copy(alpha = 0.45f), RoundedCornerShape(0.dp))
                            .testTag("platform_announcement_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = StageAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = platformConfig.announcementBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (myBan != null && !isOwner) {
                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = CoralPulse.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = CoralPulse)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Account Suspended", style = MaterialTheme.typography.titleSmall, color = CoralPulse)
                                Text(
                                    text = myBan.reason.ifBlank { "Suspended by platform governance." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (platformConfig.maintenanceMode) {
                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = CoralPulse.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = StageAmber)
                            Text(
                                text = if (isOwner) "Maintenance Mode ACTIVE (Owner bypass enabled)."
                                else "TalkStage is under maintenance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // 2. FLEXIBLE SPLIT-PANE AREA: Friends (Top, expands to 100%) + Chat Rooms (Bottom, slides down to bottom!)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val density = LocalDensity.current
                    val availableSplitHeight = maxHeight
                    val maxRoomsContentHeight = (availableSplitHeight - 88.dp).coerceAtLeast(0.dp)
                    val targetRoomsContentHeight = (availableSplitHeight * chatRoomsFraction)
                        .coerceIn(0.dp, maxRoomsContentHeight)
                    val animatedRoomsContentHeight by animateDpAsState(
                        targetValue = targetRoomsContentHeight,
                        animationSpec = tween(durationMillis = if (isDraggingRoomsDivider) 0 else 220),
                        label = "chat_rooms_pane_height"
                    )
                    val isChatRoomsOpen = chatRoomsFraction > 0.05f

                    Column(modifier = Modifier.fillMaxSize()) {
                        // TOP PANE: All Contacts / Friends (fills all remaining height above the Chat Rooms bar!)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("paltalk_home_friends_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PaltalkSectionBar)
                                    .clickable { friendsExpanded = !friendsExpanded }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                    .testTag("toggle_friends_list_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${appStrings.allContactsBar} (${pals.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Icon(
                                        imageVector = if (friendsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (friendsExpanded) "Collapse friends" else "Expand friends",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenPalsTab)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .testTag("home_manage_pals_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        tint = Color(0xFFBFE2FA),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (appStrings.isArabic) "إضافة صديق" else "Add New",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFBFE2FA)
                                    )
                                }
                            }

                            if (friendsExpanded) {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(PaltalkChatWhite),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    if (pals.isEmpty()) {
                                        item(key = "empty_pals_row") {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (appStrings.isArabic) "الأصدقاء (0) — أضف أصدقاء من أي غرفة أو من قائمة البحث."
                                                    else "Active Pals (0) — Add friends from any live room.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                OutlinedButton(onClick = onOpenPalsTab) {
                                                    Text(if (appStrings.isArabic) "بحث" else "Find Pals")
                                                }
                                            }
                                        }
                                    } else {
                                        items(pals, key = { "home_pal_${it.palUserId}" }) { pal ->
                                            val liveProf = profilesById[pal.palUserId]
                                            val palTier = liveProf?.authorityTier ?: "member"
                                            val palTitle = liveProf?.staffTitle.orEmpty()
                                            val palCrown = liveProf?.crownLevel ?: 0L
                                            val palColor = liveProf?.nameColor.orEmpty()
                                            val palFlair = liveProf?.flair.orEmpty()
                                            val palStatusEnum = UserStatus.fromKey(liveProf?.status ?: "online")
                                            val statusColor = when (palStatusEnum) {
                                                UserStatus.ONLINE -> LiveEmerald
                                                UserStatus.ON_AIR -> CoralPulse
                                                UserStatus.AWAY -> StageAmber
                                                UserStatus.BUSY -> CoralPulse
                                                UserStatus.INVISIBLE -> Color(0xFF94A3B8)
                                            }

                                            val palParticipant = RoomParticipant(
                                                userId = pal.palUserId,
                                                displayName = liveProf?.effectiveNickname ?: pal.displayName,
                                                photoUrl = liveProf?.photoUrl ?: pal.photoUrl,
                                                role = if (palTier == "owner") "owner" else if (palTier == "admin") "admin" else "listener",
                                                authorityTier = palTier,
                                                staffTitle = palTitle,
                                                crownLevel = palCrown,
                                                nameColor = palColor,
                                                flair = palFlair
                                            )

                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .pointerInput(pal.palUserId) {
                                                            awaitPointerEventScope {
                                                                while (true) {
                                                                    val event = awaitPointerEvent()
                                                                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                                                        palMenuTarget = palParticipant
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        .combinedClickable(
                                                            onClick = {
                                                                viewModel.openDirectChat(
                                                                    partnerId = pal.palUserId,
                                                                    partnerName = palParticipant.displayName,
                                                                    onThreadReady = onOpenDirectThread
                                                                )
                                                            },
                                                            onLongClick = {
                                                                palMenuTarget = palParticipant
                                                            }
                                                        )
                                                        .padding(horizontal = 2.dp, vertical = 7.dp)
                                                        .testTag("home_pal_row_${pal.palUserId}"),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                                ) {
                                                    UserAvatar(
                                                        displayName = palParticipant.displayName,
                                                        photoUrl = palParticipant.photoUrl,
                                                        size = 32.dp,
                                                        status = palStatusEnum.key,
                                                        isOwner = palTier == "owner",
                                                        borderColor = nameDyeColorFor(palColor, onDarkSurface = false)
                                                            ?: if (palCrown > 0L) OwnerRoyalGold
                                                            else statusColor
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        PaltalkNameplate(
                                                            name = palParticipant.displayName,
                                                            authorityTier = palTier,
                                                            staffTitle = palTitle,
                                                            role = palParticipant.role,
                                                            crownLevel = palCrown,
                                                            nameColor = palColor,
                                                            flair = palFlair,
                                                            compact = true,
                                                            onDarkSurface = false,
                                                            animateCrownShimmer = true
                                                        )
                                                        Text(
                                                            text = palStatusEnum.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = statusColor
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { palMenuTarget = palParticipant },
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .testTag("home_pal_menu_${pal.palUserId}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.MoreVert,
                                                            contentDescription = "Pal options",
                                                            tint = Color(0xFF526377),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                                        contentDescription = "Whisper",
                                                        tint = PaltalkBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                HorizontalDivider(
                                                    color = Color(0xFFE5EAF0),
                                                    thickness = 0.6.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(PaltalkChatWhite)
                                )
                            }
                        }

                        // BOTTOM PANE: Draggable & Bottom-Docking "Chat Rooms" Divider + Featured Rooms
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paltalk_rooms_entry_card")
                        ) {
                            // Drag down or tap to slide the ENTIRE Chat Rooms section down to the bottom!
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PaltalkSectionBar)
                                    .draggable(
                                        orientation = Orientation.Vertical,
                                        state = rememberDraggableState { deltaPx ->
                                            val totalPx = with(density) { availableSplitHeight.toPx() }.coerceAtLeast(1f)
                                            chatRoomsFraction = (chatRoomsFraction - (deltaPx / totalPx)).coerceIn(0f, 0.72f)
                                        },
                                        onDragStarted = { isDraggingRoomsDivider = true },
                                        onDragStopped = {
                                            isDraggingRoomsDivider = false
                                            if (chatRoomsFraction < 0.14f) {
                                                chatRoomsFraction = 0f
                                            }
                                        }
                                    )
                                    .clickable {
                                        chatRoomsFraction = if (isChatRoomsOpen) 0f else 0.46f
                                    }
                                    .testTag("toggle_chat_rooms_list_button")
                            ) {
                                // Subtle classic splitter handle bar so dragging down/up is unmistakable
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.35f))
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = Color(0xFFBFE2FA),
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = appStrings.chatRoomsBar,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Icon(
                                            imageVector = if (isChatRoomsOpen) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                            contentDescription = if (isChatRoomsOpen) "Dock chat rooms to bottom" else "Pull chat rooms up",
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showRoomsBrowser = true }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                            .testTag("open_rooms_directory_button")
                                    ) {
                                        Text(
                                            text = if (appStrings.isArabic) "الكل" else "All",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFBFE2FA)
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Open Rooms Directory",
                                            tint = Color(0xFFBFE2FA),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (animatedRoomsContentHeight > 1.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(animatedRoomsContentHeight)
                                        .background(PaltalkChatWhite)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${appStrings.featuredRoomsTitle} (${allPublicRooms.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF4B5D73)
                                    )

                                    if (allPublicRooms.isEmpty() && isOwner) {
                                        Button(
                                            onClick = { viewModel.ensurePracticeRoom(onReady = onOpenRoom) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PaltalkBlue,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("seed_practice_room_button")
                                        ) {
                                            Text(
                                                text = "Open Egypt VIP Practice Room (6 Users)",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            allPublicRooms.take(10).forEach { room ->
                                                val rating = RoomAgeRating.fromCode(room.ageRating)
                                                val ratingBg = when (rating) {
                                                    RoomAgeRating.G -> Color(0xFF2E9A38)
                                                    RoomAgeRating.R -> Color(0xFF1D69B3)
                                                    RoomAgeRating.A -> Color(0xFFD61F33)
                                                }
                                                val flag = PaltalkCountry.fromLabel(room.country).flag
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { attemptJoinRoom(room) }
                                                        .padding(horizontal = 4.dp, vertical = 7.dp)
                                                        .testTag(
                                                            if (room.id == "paltalk_demo_egypt_vip") "enter_practice_room_button"
                                                            else "featured_room_row_${room.id}"
                                                        ),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(19.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(ratingBg),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = rating.code,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 11.sp
                                                            ),
                                                            color = Color.White
                                                        )
                                                    }
                                                    Text(
                                                        text = "$flag ${room.title}",
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = PaltalkRoomLinkBlue,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (room.camCount > 0L) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Videocam,
                                                                    contentDescription = "Cameras",
                                                                    tint = PaltalkBlue,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Text(
                                                                    text = "${room.camCount}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = Color(0xFF526377)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "(${room.memberCount})",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = Color(0xFF526377)
                                                        )
                                                    }
                                                }
                                                HorizontalDivider(color = Color(0xFFEBF0F5), thickness = 0.6.dp)
                                            }
                                        }
                                    }

                                    // Quick Country Flags Row
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(
                                            listOf(
                                                PaltalkCountry.EGYPT,
                                                PaltalkCountry.SAUDI_ARABIA,
                                                PaltalkCountry.UAE,
                                                PaltalkCountry.KUWAIT,
                                                PaltalkCountry.MOROCCO,
                                                PaltalkCountry.GLOBAL
                                            ),
                                            key = { "quick_${it.name}" }
                                        ) { country ->
                                            val count = allPublicRooms.count { it.country.equals(country.label, ignoreCase = true) }
                                            PaltalkCountryDirectoryCard(
                                                flag = country.flag,
                                                label = country.label,
                                                liveCount = count,
                                                selected = false,
                                                onClick = {
                                                    viewModel.selectCountry(country.label)
                                                    showRoomsBrowser = true
                                                }
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { showRoomsBrowser = true },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PaltalkBlue,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (appStrings.isArabic) "تصفح جميع الدول والتصنيفات" else "Browse All Countries & Categories",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. CLASSIC PALTALK MESSENGER BOTTOM LIVE COMMUNITY COUNTER BAR (Always anchored at the bottom!)
                val totalMembersOnline = remember(allPublicRooms) {
                    allPublicRooms.sumOf { it.memberCount }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE4E9F0))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$totalMembersOnline members in ${allPublicRooms.size} live rooms now!",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1F2D3D)
                    )
                    Text(
                        text = "Live",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = LiveEmerald
                    )
                }
            }
        } else {
            // =========================================================================
            // PALTALK COUNTRIES & ROOMS DIRECTORY BROWSER (Opened from Rooms section)
            // =========================================================================
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Directory Back Bar
                item(key = "rooms_browser_topbar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { showRoomsBrowser = false },
                                modifier = Modifier.testTag("rooms_browser_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Paltalk Home",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Column {
                                Text(
                                    text = "Countries & Rooms",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Select a country or topic to join a live room",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                        }
                        if (myProfile != null) {
                            CoinWalletPill(
                                coins = myProfile.coinBalance,
                                isOwner = isOwner,
                                onClick = { showRechargeDialog = true }
                            )
                        }
                    }
                }

                // Search Field
                item(key = "search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::setRoomSearchQuery,
                        placeholder = { Text(stringResource(R.string.search_rooms_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setRoomSearchQuery("") }) {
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
                            .testTag("room_search_input")
                    )
                }

                // Live Lobby vs My Rooms Toggle
                item(key = "segment") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("tab_live_lobby")
                        ) {
                            Text("Live Lobby")
                        }
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("tab_my_rooms")
                        ) {
                            Text("My Rooms")
                        }
                    }
                }

                // Paltalk Countries & Topics Picker
                if (selectedTab == 0) {
                    item(key = "paltalk_country_directory") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                .testTag("paltalk_country_directory")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = PaltalkBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Paltalk Countries & Categories",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (selectedCountry != "All" || selectedCategory != "All") {
                                        Text(
                                            text = "Reset Filters",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ElectricCyan,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    viewModel.selectCountry("All")
                                                    viewModel.selectCategory("All")
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = directoryRegionTab == 0,
                                        onClick = { directoryRegionTab = 0 },
                                        label = { Text("\uD83C\uDF19 Arab World") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PaltalkBlue,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("region_tab_arab")
                                    )
                                    FilterChip(
                                        selected = directoryRegionTab == 1,
                                        onClick = { directoryRegionTab = 1 },
                                        label = { Text("\uD83C\uDF0E International") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCyan,
                                            selectedLabelColor = Color.Black
                                        ),
                                        modifier = Modifier.testTag("region_tab_intl")
                                    )
                                }

                                val countryList = if (directoryRegionTab == 0) {
                                    PaltalkCountry.arabCountries
                                } else {
                                    PaltalkCountry.internationalCountries
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "country_all") {
                                        val isSelected = selectedCountry == "All"
                                        PaltalkCountryDirectoryCard(
                                            flag = "\uD83C\uDF10",
                                            label = "All Countries",
                                            liveCount = allPublicRooms.size,
                                            selected = isSelected,
                                            onClick = { viewModel.selectCountry("All") }
                                        )
                                    }
                                    items(countryList, key = { it.name }) { country ->
                                        val isSelected = selectedCountry.equals(country.label, ignoreCase = true)
                                        val count = allPublicRooms.count {
                                            it.country.equals(country.label, ignoreCase = true)
                                        }
                                        PaltalkCountryDirectoryCard(
                                            flag = country.flag,
                                            label = country.label,
                                            liveCount = count,
                                            selected = isSelected,
                                            onClick = {
                                                if (isSelected) viewModel.selectCountry("All")
                                                else viewModel.selectCountry(country.label)
                                            }
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(categories, key = { it }) { cat ->
                                        val count = if (cat == "All") allPublicRooms.size
                                        else allPublicRooms.count { it.category.equals(cat, ignoreCase = true) }
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { viewModel.selectCategory(cat) },
                                            label = { Text(if (count > 0) "$cat ($count)" else cat) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.testTag("category_chip_${cat.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (val state = activeState) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            EmptyStateView(
                                icon = Icons.Rounded.Podcasts,
                                title = "Could not load rooms",
                                subtitle = state.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        val filtered = state.data.filter { room ->
                            val matchesCategory = selectedTab == 1 ||
                                selectedCategory == "All" ||
                                room.category.equals(selectedCategory, ignoreCase = true)
                            val matchesCountry = selectedTab == 1 ||
                                selectedCountry == "All" ||
                                room.country.equals(selectedCountry, ignoreCase = true)
                            val q = searchQuery.trim()
                            val matchesQuery = q.isEmpty() ||
                                room.title.contains(q, ignoreCase = true) ||
                                room.topic.contains(q, ignoreCase = true) ||
                                room.hostName.contains(q, ignoreCase = true) ||
                                room.category.contains(q, ignoreCase = true) ||
                                room.country.contains(q, ignoreCase = true)
                            matchesCategory && matchesCountry && matchesQuery
                        }

                        if (filtered.isEmpty()) {
                            item(key = "empty") {
                                EmptyStateView(
                                    icon = Icons.Rounded.Podcasts,
                                    title = if (selectedTab == 0) {
                                        if (selectedCountry != "All") "No live rooms in $selectedCountry yet"
                                        else stringResource(R.string.empty_rooms_title)
                                    } else "You haven't hosted a room yet",
                                    subtitle = if (selectedTab == 0) {
                                        if (selectedCountry != "All") "Be the first to open a room for $selectedCountry!"
                                        else stringResource(R.string.empty_rooms_subtitle)
                                    } else "Launch a public or private video/voice stage in seconds.",
                                    actionLabel = stringResource(R.string.action_create_room),
                                    onActionClick = { showCreateSheet = true }
                                )
                            }
                        } else {
                            if (selectedTab == 0 && searchQuery.isBlank() && selectedCategory == "All" && selectedCountry == "All") {
                                item(key = "spotlight_title") {
                                    Text(
                                        text = "On Air Spotlight",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                item(key = "spotlight_carousel") {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(filtered.take(4), key = { "spot_${it.id}" }) { room ->
                                            SpotlightRoomCard(
                                                room = room,
                                                onClick = { attemptJoinRoom(room) }
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "directory_title") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedCountry != "All") {
                                            "${PaltalkCountry.fromLabel(selectedCountry).flag} $selectedCountry Rooms"
                                        } else "Active Chat Rooms",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${filtered.size} LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                }
                            }

                            items(filtered, key = { it.id }) { room ->
                                RoomDirectoryCard(
                                    room = room,
                                    isOwnedByMe = room.hostId == viewModel.currentUserId,
                                    onJoinClick = { attemptJoinRoom(room) },
                                    onDeleteClick = if (room.hostId == viewModel.currentUserId || isOwner) {
                                        { viewModel.deleteRoom(room.id) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }

        // Go Live FAB
        if (myBan == null || isOwner) {
            ExtendedFloatingActionButton(
                onClick = {
                    if (canCreateRooms) {
                        showCreateSheet = true
                    } else {
                        viewModel.postFeedback(
                            if (platformConfig.maintenanceMode) "Platform is currently in maintenance mode."
                            else "Creating new rooms is temporarily paused by the Owner."
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = {
                    Text(
                        text = stringResource(R.string.action_create_room),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("go_live_fab")
            )
        }
    }

    if (showCreateSheet) {
        CreateRoomBottomSheet(
            onDismiss = { showCreateSheet = false },
            onCreate = { title, topic, category, country, ageRating, visibility, code, seats ->
                showCreateSheet = false
                viewModel.createRoom(
                    title = title,
                    topic = topic,
                    category = category,
                    country = country,
                    ageRating = ageRating,
                    visibility = visibility,
                    roomCode = code,
                    maxStageSeats = seats,
                    onRoomCreated = onOpenRoom
                )
            }
        )
    }

    val privateTarget = pendingPrivateRoom
    if (privateTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingPrivateRoom = null },
            title = { Text("Enter Room Passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "\"${privateTarget.title}\" is a private stage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passcodeInput,
                        onValueChange = {
                            passcodeInput = it
                            passcodeError = null
                        },
                        label = { Text("Passcode") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (passcodeError != null) {
                        Text(
                            text = passcodeError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (passcodeInput.trim() == privateTarget.roomCode) {
                            val id = privateTarget.id
                            pendingPrivateRoom = null
                            onOpenRoom(id)
                        } else {
                            passcodeError = "Incorrect passcode."
                        }
                    }
                ) {
                    Text(stringResource(R.string.action_join_room))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPrivateRoom = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showRechargeDialog) {
        CoinRechargeDialog(
            currentCoins = myProfile?.coinBalance ?: 0L,
            onDismiss = { showRechargeDialog = false },
            onSelectPack = { pack ->
                viewModel.rechargeCoins(pack.coins)
                showRechargeDialog = false
            }
        )
    }

    // Compact Grouped Arrow Context Menu for Friends / Pals outside Live Rooms
    val activePalTarget = palMenuTarget?.let { target ->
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
    if (activePalTarget != null) {
        PalGroupedContextMenuDialog(
            displayName = activePalTarget.displayName,
            photoUrl = activePalTarget.photoUrl,
            authorityTier = activePalTarget.authorityTier,
            staffTitle = activePalTarget.staffTitle,
            crownLevel = activePalTarget.crownLevel,
            nameColor = activePalTarget.nameColor,
            flair = activePalTarget.flair,
            isViewerOwner = isOwner,
            isAlreadyPal = true,
            onDismiss = { palMenuTarget = null },
            onWhisper = {
                palMenuTarget = null
                viewModel.openDirectChat(
                    partnerId = activePalTarget.userId,
                    partnerName = activePalTarget.displayName,
                    onThreadReady = onOpenDirectThread
                )
            },
            onRemovePal = {
                palMenuTarget = null
                viewModel.removePal(activePalTarget.userId)
            },
            onBlockUser = {
                palMenuTarget = null
                viewModel.blockUser(activePalTarget.userId, activePalTarget.displayName)
            },
            onAwardCrownLevel = if (isOwner) { lvl ->
                viewModel.ownerSetPalCrownLevel(activePalTarget.userId, activePalTarget.displayName, lvl)
            } else null,
            onSetNameColor = if (isOwner) { dye ->
                viewModel.ownerSetPalNameColor(activePalTarget.userId, activePalTarget.displayName, dye)
            } else null,
            onSetFlair = if (isOwner) { flair ->
                viewModel.ownerSetPalFlair(activePalTarget.userId, flair)
            } else null,
            onSendPoints = if (isOwner) { pts ->
                palMenuTarget = null
                viewModel.ownerSendPointsToPal(activePalTarget.userId, activePalTarget.displayName, pts)
            } else null,
            onSendCustomPoints = if (isOwner) {
                {
                    palMenuTarget = null
                    palCustomPointsTarget = activePalTarget
                }
            } else null,
            onGrantCoins = if (isOwner) {
                {
                    palMenuTarget = null
                    viewModel.ownerGrantCoinsToPal(activePalTarget.userId, activePalTarget.displayName)
                }
            } else null,
            onAssignRareNick = if (isOwner) {
                {
                    palMenuTarget = null
                    palRareNickTarget = activePalTarget
                }
            } else null,
            onAppointRedAdmin = if (isOwner) {
                {
                    palMenuTarget = null
                    palAppointAdminTarget = activePalTarget
                }
            } else null,
            onRevokeRedAdmin = if (isOwner) {
                {
                    palMenuTarget = null
                    viewModel.ownerRevokePalRedAdmin(activePalTarget.userId, activePalTarget.displayName)
                }
            } else null,
            onGlobalBan = if (isOwner) {
                {
                    palMenuTarget = null
                    palGlobalBanTarget = activePalTarget
                }
            } else null
        )
    }

    val pointsTarget = palCustomPointsTarget
    if (pointsTarget != null && isOwner) {
        SendCustomPointsDialog(
            targetName = pointsTarget.displayName,
            onDismiss = { palCustomPointsTarget = null },
            onConfirm = { pts ->
                palCustomPointsTarget = null
                viewModel.ownerSendPointsToPal(pointsTarget.userId, pointsTarget.displayName, pts)
            }
        )
    }

    val appointTarget = palAppointAdminTarget
    if (appointTarget != null && isOwner) {
        RoomAppointRedAdminDialog(
            target = appointTarget,
            onDismiss = { palAppointAdminTarget = null },
            onConfirm = { role, jobTitle, canMintShortNicks, canCloseRooms, canBanUsers, canManageReports ->
                palAppointAdminTarget = null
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

    val rareTarget = palRareNickTarget
    if (rareTarget != null && isOwner) {
        RoomRareNicknameDialog(
            target = rareTarget,
            onDismiss = { palRareNickTarget = null },
            onConfirm = { rareNick ->
                palRareNickTarget = null
                viewModel.ownerAssignPalRareNick(rareTarget.userId, rareNick)
            }
        )
    }

    val banTarget = palGlobalBanTarget
    if (banTarget != null && isOwner) {
        RoomGlobalBanDialog(
            target = banTarget,
            onDismiss = { palGlobalBanTarget = null },
            onConfirm = { reason ->
                palGlobalBanTarget = null
                viewModel.ownerBanPalGlobally(banTarget.userId, banTarget.displayName, reason)
            }
        )
    }
}

@Composable
private fun PaltalkTopIdentityCard(
    profile: PublicProfile?,
    effectiveTier: String,
    effectiveTitle: String,
    isOwner: Boolean,
    onStatusSelected: (UserStatus) -> Unit = {},
    onChangePhoto: () -> Unit = {},
    onOpenRecharge: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val isOwnerCard = effectiveTier == "owner"
    val currentStatus = UserStatus.fromKey(profile?.status ?: "online")
    val appStrings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PaltalkMessengerHeaderTop,
                        PaltalkMessengerHeaderBottom
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("paltalk_top_identity_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Classic Paltalk Messenger Title Row + Settings Gear + Glossy Upgrade/Coins Button (Image 3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PaltalkCommunityBubbleLogo(
                    tint = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(width = 26.dp, height = 22.dp)
                )
                Text(
                    text = "${stringResource(R.string.app_name)} Messenger",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isOwnerCard) OwnerRoyalGold else PaltalkUpgradeOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenRecharge)
                        .testTag("coin_wallet_pill")
                ) {
                    Text(
                        text = if (isOwnerCard) "✦ ROYAL" else "${profile?.coinBalance ?: 500} Coins",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = if (isOwnerCard) Color(0xFF211600) else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenSettings)
                        .testTag("home_settings_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = appStrings.settingsTitle,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Classic Paltalk Identity Row: Framed Avatar on Left + Online Dot + Nickname + 24k Gold Crown
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onChangePhoto)
                    .testTag("home_change_avatar_button")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatar(
                        displayName = profile?.effectiveNickname ?: "Member",
                        photoUrl = profile?.photoUrl,
                        size = 48.dp,
                        status = currentStatus.key,
                        borderColor = if (isOwnerCard) OwnerRoyalGold else PaltalkBlue,
                        isOwner = isOwnerCard
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (profile != null) {
                    PaltalkNameplate(
                        name = profile.effectiveNickname,
                        authorityTier = effectiveTier,
                        staffTitle = effectiveTitle,
                        role = if (isOwnerCard) "owner" else "listener",
                        crownLevel = profile.crownLevel,
                        nameColor = profile.nameColor,
                        flair = profile.flair,
                        onDarkSurface = true,
                        animateCrownShimmer = true
                    )
                    // Quick Presence Status Switcher right inside the Steel-Blue header
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple(UserStatus.ONLINE, appStrings.statusOnline, LiveEmerald),
                            Triple(UserStatus.AWAY, appStrings.statusAway, OwnerRoyalGold),
                            Triple(UserStatus.INVISIBLE, appStrings.statusInvisible, Color(0xFFCBD5E1))
                        ).forEach { (st, label, dotCol) ->
                            val selected = currentStatus == st
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) Color.White.copy(alpha = 0.22f)
                                else Color.Black.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(
                                        width = if (selected) 1.dp else 0.6.dp,
                                        color = if (selected) dotCol else Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onStatusSelected(st) }
                                    .testTag("quick_status_${st.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(dotCol)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightRoomCard(
    room: ChatRoom,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(276.dp)
            .height(172.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("spotlight_room_${room.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            RoomBannerImage(
                bannerKey = room.bannerKey,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x550B0F17),
                                Color(0xCC0B0F17),
                                Color(0xF50B0F17)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LivePillBadge(label = "LIVE · ${room.memberCount}")
                        if (room.featured) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StageAmber
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "FEATURED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                    val roomCountry = PaltalkCountry.fromLabel(room.country)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        RoomAgeRatingBadge(ageRating = room.ageRating)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xAA121826)
                        ) {
                            Text(
                                text = "${roomCountry.flag} ${room.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (room.topic.isNotBlank()) {
                        Text(
                            text = room.topic,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserAvatar(
                            displayName = room.hostName,
                            photoUrl = room.hostPhotoUrl,
                            size = 24.dp
                        )
                        Text(
                            text = room.hostName,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = StageAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${room.stageCount}/${room.maxStageSeats}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomDirectoryCard(
    room: ChatRoom,
    isOwnedByMe: Boolean,
    onJoinClick: () -> Unit,
    onDeleteClick: (() -> Unit)?
) {
    val isLive = room.roomStatus == "live"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = if (isLive) MaterialTheme.colorScheme.outlineVariant
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = isLive, onClick = onJoinClick)
            .testTag("room_card_${room.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                RoomBannerImage(
                    bannerKey = room.bannerKey,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x550B0F17))
                )
                if (room.visibility == "private") {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = StageAmber,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isLive) CoralPulse else Color.Gray)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                val roomCountry = PaltalkCountry.fromLabel(room.country)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoomAgeRatingBadge(ageRating = room.ageRating)
                    Text(
                        text = "${roomCountry.flag} ${roomCountry.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                    Text(
                        text = "· ${room.category.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PaltalkBlue
                    )
                    if (room.featured) {
                        Text(
                            text = "· FEATURED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StageAmber
                        )
                    }
                    if (!isLive) {
                        Text(
                            text = "· ENDED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (isOwnedByMe) {
                        Text(
                            text = "· YOUR STAGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageAmber
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (room.topic.isNotBlank()) {
                    Text(
                        text = room.topic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = "Active users",
                            tint = ElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${room.memberCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Active cameras",
                            tint = if (room.camCount > 0L) CoralPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${room.camCount} cams",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (room.camCount > 0L) CoralPulse else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "On stage",
                            tint = StageAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${room.stageCount}/${room.maxStageSeats}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageAmber
                        )
                    }
                }
            }

            if (onDeleteClick != null && !isLive) {
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ended room",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomAgeRatingBadge(ageRating: String) {
    val rating = RoomAgeRating.fromCode(ageRating)
    val badgeCol = when (rating) {
        RoomAgeRating.G -> LiveEmerald
        RoomAgeRating.R -> StageAmber
        RoomAgeRating.A -> CoralPulse
    }
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = badgeCol.copy(alpha = 0.2f),
        modifier = Modifier.border(0.8.dp, badgeCol.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
    ) {
        Text(
            text = rating.code,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                fontSize = 10.sp
            ),
            color = badgeCol,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun PaltalkCountryDirectoryCard(
    flag: String,
    label: String,
    liveCount: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PaltalkBlue.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PaltalkBlue else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("country_card_${label.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = flag, fontSize = 18.sp)
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (liveCount == 1) "1 live room" else "$liveCount live rooms",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (liveCount > 0) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
