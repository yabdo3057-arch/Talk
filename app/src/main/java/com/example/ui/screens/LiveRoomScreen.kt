package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatFontSize
import com.example.data.ChatFontStyle
import com.example.data.ChatTextColor
import com.example.data.ChatTextFormatter
import com.example.data.LocalAppSettings
import com.example.data.LocalAppStrings
import com.example.data.MicMode
import com.example.data.PaltalkCountry
import com.example.data.PublicProfile
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.StaffRole
import com.example.data.UiState
import com.example.data.VirtualGift
import com.example.media.rememberLiveMicAmplitude
import com.example.ui.components.CoinRechargeDialog
import com.example.ui.components.CoinWalletPill
import com.example.ui.components.LivePillBadge
import com.example.ui.components.OwnerUserContextMenuSheet
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.RoomAppointRedAdminDialog
import com.example.ui.components.RoomGlobalBanDialog
import com.example.ui.components.RoomRareNicknameDialog
import com.example.ui.components.SendCustomPointsDialog
import com.example.ui.components.SendGiftBottomSheet
import com.example.ui.components.UserAvatar
import com.example.ui.components.encodeAvatarUriToDataUrl
import com.example.ui.components.formatShortTime
import com.example.ui.components.nameDyeColorFor
import com.example.data.RoomAgeRating
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NameDyePurpleLight
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerGoldDeep
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkAdminRedBg
import com.example.ui.theme.PaltalkBlue
import com.example.ui.theme.PaltalkBlueDark
import com.example.ui.theme.PaltalkChatBlack
import com.example.ui.theme.PaltalkChatWhite
import com.example.ui.theme.PaltalkRoomCamBtnBottom
import com.example.ui.theme.PaltalkRoomCamBtnTop
import com.example.ui.theme.PaltalkRoomHeaderMid
import com.example.ui.theme.PaltalkRoomHeaderTop
import com.example.ui.theme.PaltalkRoomRosterDivider
import com.example.ui.theme.PaltalkRoomToolbarBg
import com.example.ui.theme.PaltalkRoomTopicBarBg
import com.example.ui.theme.PaltalkSignUpGreen
import com.example.ui.theme.PaltalkSystemGreen
import com.example.ui.theme.PaltalkSystemMaroon
import com.example.ui.theme.StageAmber
import com.example.viewmodel.LiveRoomViewModel
import kotlinx.coroutines.delay

@Composable
fun LiveRoomScreen(
    viewModel: LiveRoomViewModel,
    myProfile: PublicProfile?,
    myStaffRole: StaffRole? = null,
    onNavigateBack: () -> Unit,
    onOpenDirectThread: (String) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val appStrings = LocalAppStrings.current
    val roomState by viewModel.roomState.collectAsStateWithLifecycle()
    val participantsState by viewModel.participantsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val latestGiftBurst by viewModel.latestGiftBurst.collectAsStateWithLifecycle()
    val useFrontCamera by viewModel.useFrontCamera.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val chatListState = rememberLazyListState()

    var messageInput by remember { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showFontBar by remember { mutableStateOf(false) }
    var chatFontStyle by remember(appSettings.chatFontStyle) { mutableStateOf(appSettings.chatFontStyle) }
    var chatFontSize by remember(appSettings.chatFontSize) { mutableStateOf(appSettings.chatFontSize) }
    var chatBold by remember(appSettings.chatTextBold) { mutableStateOf(appSettings.chatTextBold) }
    var chatItalic by remember(appSettings.chatTextItalic) { mutableStateOf(appSettings.chatTextItalic) }
    var chatTextColor by remember(appSettings.chatTextColor) { mutableStateOf(appSettings.chatTextColor) }
    var clearedBeforeCount by remember { mutableIntStateOf(0) }
    var isPttPressed by remember { mutableStateOf(false) }
    // Default FALSE so nothing blocks or pops up in your face upon entering any room!
    var showStageExpanded by remember { mutableStateOf(appSettings.autoExpandVideoStage) }
    var showRosterSidebar by remember { mutableStateOf(true) } // Paltalk Users list VISIBLE by default!
    var showMembersSheet by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var giftRecipientTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var ownerContextTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var customPointsTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var appointAdminTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var rareNickTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var globalBanTarget by remember { mutableStateOf<RoomParticipant?>(null) }
    var showRechargeDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSwitchAliasDialog by remember { mutableStateOf(false) }
    var micStartedAtMs by remember { mutableStateOf(0L) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var showGiftBurstVisible by remember { mutableStateOf(false) }
    var activeFullScreenSplash by remember { mutableStateOf<Triple<VirtualGift, String, String>?>(null) }
    var hasInitializedGiftWatcher by remember { mutableStateOf(false) }
    var lastSeenGiftMsgId by remember { mutableStateOf<String?>(null) }

    val room = (roomState as? UiState.Success)?.data
    val participants = (participantsState as? UiState.Success)?.data.orEmpty()
    val otherParticipants = remember(participants, viewModel.currentUserId) {
        participants.filter { it.userId != viewModel.currentUserId }
    }
    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val messages = remember(allMessages, appSettings.showJoinLeaveMessages, clearedBeforeCount) {
        val visible = if (clearedBeforeCount in 1..allMessages.size) {
            allMessages.drop(clearedBeforeCount)
        } else {
            allMessages
        }
        if (appSettings.showJoinLeaveMessages) visible
        else visible.filter { it.messageType != "system" }
    }
    val myParticipant = participants.firstOrNull { it.userId == viewModel.currentUserId }
    val stageParticipants = participants.filter { it.onStage }
    val isHost = room?.hostId == viewModel.currentUserId
    val isPlatformOwner = viewModel.isPlatformOwner
    val isStaff = myStaffRole != null || myProfile?.authorityTier == "admin"
    val canModerate = isHost || isPlatformOwner || isStaff

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleMic(myParticipant)
    }

    val camPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleCamera(myParticipant)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeAvatarUriToDataUrl(context, uri)
            if (encoded != null) {
                viewModel.updateMyPhoto(encoded)
            }
        }
    }

    val localMicAmplitude by rememberLiveMicAmplitude(
        micActive = myParticipant?.onStage == true && myParticipant.micActive
    )

    // Join room automatically once room snapshot is ready (applying Owner alias & English auto-welcome)
    LaunchedEffect(room?.id, myProfile?.userId, myStaffRole?.role) {
        if (room != null) {
            viewModel.joinIfNeeded(myProfile, myStaffRole, appSettings)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Keep Screen On while inside Live Room if enabled in Settings
    DisposableEffect(context, appSettings.keepScreenOnInRooms) {
        val window = (context as? Activity)?.window
        if (appSettings.keepScreenOnInRooms) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(latestGiftBurst, appSettings.giftSplashEnabled, appSettings.soundEffectsEnabled) {
        val burst = latestGiftBurst
        if (burst != null) {
            if (appSettings.soundEffectsEnabled) {
                playClassicRoomChime()
            }
            if (burst.second.isSplashGift && appSettings.giftSplashEnabled) {
                activeFullScreenSplash = Triple(
                    burst.second,
                    myProfile?.effectiveNickname ?: myParticipant?.displayName ?: "VIP",
                    burst.third
                )
            } else {
                showGiftBurstVisible = true
                delay(2400L)
                showGiftBurstVisible = false
            }
        }
    }

    // Room-wide watcher: ANY high-value gift message triggers the full-screen splash banner for everyone!
    LaunchedEffect(allMessages, appSettings.giftSplashEnabled, appSettings.soundEffectsEnabled) {
        val latestGiftMsg = allMessages.lastOrNull { it.messageType == "gift" }
        if (!hasInitializedGiftWatcher) {
            hasInitializedGiftWatcher = true
            lastSeenGiftMsgId = latestGiftMsg?.id
            return@LaunchedEffect
        }
        if (latestGiftMsg != null && latestGiftMsg.id != lastSeenGiftMsgId) {
            lastSeenGiftMsgId = latestGiftMsg.id
            if (appSettings.soundEffectsEnabled) {
                playClassicRoomChime()
            }
            val gift = VirtualGift.fromCode(latestGiftMsg.giftCode)
            if (gift != null && gift.isSplashGift && appSettings.giftSplashEnabled) {
                activeFullScreenSplash = Triple(
                    gift,
                    latestGiftMsg.senderName,
                    latestGiftMsg.recipientName ?: "Room"
                )
            }
        }
    }

    LaunchedEffect(activeFullScreenSplash) {
        if (activeFullScreenSplash != null) {
            delay(3200L)
            activeFullScreenSplash = null
        }
    }

    val exitRoomAction = {
        viewModel.leaveRoom(onLeft = onNavigateBack)
    }

    BackHandler(onBack = exitRoomAction)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaltalkChatWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // CLASSIC PALTALK BLUE VOICE/VIDEO ROOM TOP HEADER (Image 2)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(PaltalkRoomHeaderTop, PaltalkRoomHeaderMid)
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = exitRoomAction,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("room_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White
                    )
                }

                // Iconic Bold White Room Age Rating Badge ("G / R / A" + "ROOM" — Image 2)
                val ageRating = RoomAgeRating.fromCode(room?.ageRating)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Text(
                        text = ageRating.code,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            lineHeight = 22.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "ROOM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp
                        ),
                        color = Color(0xFFBFE2FA)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room?.title ?: "Connecting…",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF9DE1FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val hostLabel = room?.hostName?.takeIf { it.isNotBlank() } ?: "Host"
                    Text(
                        text = "${appStrings.ownerPrefix}: $hostLabel | ${appStrings.membersLabel}: ${participants.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Classic Glossy Sky-Blue "Start My Cam" Button (Image 2)
                val myCamOn = myParticipant?.camActive == true
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (myCamOn) listOf(CoralPulse, Color(0xFFB91C3C))
                                else listOf(PaltalkRoomCamBtnTop, PaltalkRoomCamBtnBottom)
                            )
                        )
                        .border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .clickable {
                            if (myParticipant == null) return@clickable
                            if (!myParticipant.onStage) {
                                viewModel.toggleStageSeat(myParticipant, room)
                            } else if (!myCamOn) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) viewModel.toggleCamera(myParticipant)
                                else camPermissionLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                viewModel.toggleCamera(myParticipant)
                            }
                        }
                        .testTag("start_my_cam_header_button")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (myCamOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = appStrings.myCam,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (myCamOn) appStrings.camOn else appStrings.myCam,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }

                // Toggle Visible Users Roster Sidebar
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showRosterSidebar) Color.White.copy(alpha = 0.24f)
                    else Color.Black.copy(alpha = 0.18f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showRosterSidebar = !showRosterSidebar }
                        .testTag("room_roster_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = stringResource(R.string.cd_members),
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${participants.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("room_overflow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (showStageExpanded) "Collapse Video Stage" else "Expand Video Stage") },
                            onClick = {
                                showOverflowMenu = false
                                showStageExpanded = !showStageExpanded
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Manage All Members & Mic Queue") },
                            onClick = {
                                showOverflowMenu = false
                                showMembersSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📷 تغيير صورتي الشخصية") },
                            onClick = {
                                showOverflowMenu = false
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(appStrings.settingsTitle) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Recharge Gift Coins") },
                            onClick = {
                                showOverflowMenu = false
                                showRechargeDialog = true
                            }
                        )
                        if (!isHost && !isPlatformOwner && room != null) {
                            DropdownMenuItem(
                                text = { Text("Report Room") },
                                onClick = {
                                    showOverflowMenu = false
                                    reportTarget = Triple("room", room.id, "Report \"${room.title}\"")
                                }
                            )
                        }
                        if (isPlatformOwner && room != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (appStrings.isArabic) "إرسال رسالة الترحيب الإنجليزية الآن" else "Post English Welcome Now",
                                        color = PaltalkBlue
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.postOwnerWelcomeNow(
                                        welcomeText = appSettings.ownerWelcomeMessageEn,
                                        me = myParticipant,
                                        profile = myProfile,
                                        myStaffRole = myStaffRole,
                                        liveMemberRepliesEnabled = appSettings.liveRoomMemberRepliesEnabled
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (appStrings.isArabic) "تغيير اسم الدخول لهذه الغرفة" else "Switch Room Entry Nickname",
                                        color = PaltalkBlue
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showSwitchAliasDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (room.featured) "Remove from Featured" else "Pin to Featured Spotlight",
                                        color = StageAmber
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.toggleFeatureRoom(room)
                                }
                            )
                        }
                        if (canModerate) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isPlatformOwner && !isHost) "Force End Broadcast (Owner)"
                                        else stringResource(R.string.action_end_room),
                                        color = CoralPulse
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.endBroadcast(onEnded = onNavigateBack)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_leave_room)) },
                            onClick = {
                                showOverflowMenu = false
                                exitRoomAction()
                            }
                        )
                    }
                }
            }

            // Classic Light Silver Room Topic Banner + Collapsible Video Stage Toggle (Image 2)
            val countryFlag = room?.let { PaltalkCountry.fromLabel(it.country).flag }.orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaltalkRoomTopicBarBg)
                    .clickable { showStageExpanded = !showStageExpanded }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = listOfNotNull(
                        room?.country?.takeIf { it.isNotBlank() }?.let { "$countryFlag $it" },
                        room?.topic?.takeIf { it.isNotBlank() } ?: "Live Voice & Video Stage (${stageParticipants.size}/${room?.maxStageSeats ?: 4})"
                    ).joinToString(" — "),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFF2C3A4B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (showStageExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle stage",
                    tint = Color(0xFF4B5D73),
                    modifier = Modifier.size(18.dp)
                )
            }
            HorizontalDivider(color = PaltalkRoomRosterDivider, thickness = 0.8.dp)

            AnimatedVisibility(visible = showStageExpanded) {
                Box(modifier = Modifier.background(Color(0xFF1A2535))) {
                    LiveStageGrid(
                        stageParticipants = stageParticipants,
                        maxSeats = (room?.maxStageSeats ?: 4L).toInt(),
                        currentUserId = viewModel.currentUserId,
                        useFrontCamera = useFrontCamera,
                        localMicAmplitude = localMicAmplitude,
                        canHopOnStage = myParticipant != null && !myParticipant.onStage && room?.roomStatus == "live",
                        onTakeEmptySeat = { viewModel.toggleStageSeat(myParticipant, room) },
                        onParticipantClick = { member ->
                            if (isPlatformOwner) {
                                ownerContextTarget = member
                            } else if (member.userId != viewModel.currentUserId) {
                                giftRecipientTarget = member
                                showMembersSheet = true
                            } else {
                                showMembersSheet = true
                            }
                        },
                        onParticipantRightClick = { member ->
                            if (isPlatformOwner) {
                                ownerContextTarget = member
                            } else if (member.userId != viewModel.currentUserId) {
                                giftRecipientTarget = member
                                showGiftSheet = true
                            }
                        }
                    )
                }
            }

            HorizontalDivider(color = PaltalkRoomRosterDivider, thickness = 0.8.dp)

            // AUTHENTIC CLASSIC PALTALK 2-PANE SPLIT VIEW (Image 2):
            // Left: Crisp Pure White Live Text Chat | Right: Warm Cream Participant List + Raise Hand
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(PaltalkChatWhite)
            ) {
                // Pure White Classic Live Text Chat Feed
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier
                        .weight(if (showRosterSidebar) 1.42f else 1f)
                        .fillMaxHeight()
                        .background(PaltalkChatWhite),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        RoomChatMessageBubble(
                            message = msg,
                            isMine = msg.senderId == viewModel.currentUserId,
                            canDelete = isPlatformOwner || isStaff || isHost || msg.senderId == viewModel.currentUserId,
                            onDeleteMessage = { viewModel.deleteMessage(msg.id) },
                            onClickSender = {
                                val senderParticipant = participants.firstOrNull { it.userId == msg.senderId }
                                if (isPlatformOwner && senderParticipant != null) {
                                    ownerContextTarget = senderParticipant
                                } else if (msg.senderId != viewModel.currentUserId) {
                                    showMembersSheet = true
                                }
                            }
                        )
                    }
                }

                // Always-Visible Classic Cream Right Panel: Mic Queue + Colored Users + 24k Gold Crowns + Raise Hand
                if (showRosterSidebar) {
                    PaltalkRoomRosterPanel(
                        participants = participants,
                        currentUserId = viewModel.currentUserId,
                        isPlatformOwner = isPlatformOwner,
                        canModerate = canModerate,
                        isHandRaised = myParticipant?.handRaised == true,
                        isOnStage = myParticipant?.onStage == true,
                        onToggleRaiseHand = { viewModel.toggleHandRaised(myParticipant) },
                        onMemberClick = { member ->
                            if (isPlatformOwner) {
                                ownerContextTarget = member
                            } else if (member.userId != viewModel.currentUserId) {
                                giftRecipientTarget = member
                                showGiftSheet = true
                            }
                        },
                        onMemberRightClick = { member ->
                            if (isPlatformOwner) {
                                ownerContextTarget = member
                            } else if (member.userId != viewModel.currentUserId) {
                                giftRecipientTarget = member
                                showGiftSheet = true
                            }
                        },
                        onPromoteQueueMember = { member ->
                            viewModel.moderateParticipant(member.userId, true)
                        },
                        onMoveUpQueueMember = { member, queue ->
                            viewModel.moveUpInMicQueue(member, queue)
                        },
                        onDropQueueMember = { member ->
                            viewModel.lowerParticipantHand(member)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Classic Paltalk Silver Toolbar, White Message Input & Glossy Blue "Hold to Talk" Bar (Image 2)
            HorizontalDivider(color = PaltalkRoomRosterDivider, thickness = 1.dp)
            Surface(
                color = PaltalkRoomToolbarBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val onStage = myParticipant?.onStage == true
                        val micOn = myParticipant?.micActive == true
                        val camOn = myParticipant?.camActive == true
                        val handUp = myParticipant?.handRaised == true

                        // Classic Glossy Paltalk Blue "Hold to Talk" / "Tap to Talk" Mic Button
                        val isTapMode = appSettings.micMode == MicMode.TAP_TO_TOGGLE
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (isPttPressed || micOn) {
                                            listOf(PaltalkSignUpGreen, LiveEmerald)
                                        } else {
                                            listOf(PaltalkRoomCamBtnTop, PaltalkRoomCamBtnBottom)
                                        }
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isPttPressed || micOn) Color(0xFF0E7A3A) else PaltalkBlueDark,
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .pointerInput(
                                    myParticipant?.userId,
                                    myParticipant?.onStage,
                                    micOn,
                                    isTapMode,
                                    room?.id,
                                    room?.roomStatus
                                ) {
                                    detectTapGestures(
                                        onTap = {
                                            if (isTapMode) {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (!hasPerm) {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    return@detectTapGestures
                                                }
                                                if (!micOn) {
                                                    micStartedAtMs = System.currentTimeMillis()
                                                } else if (micStartedAtMs > 0L && System.currentTimeMillis() - micStartedAtMs >= 1_000L) {
                                                    micStartedAtMs = 0L
                                                    viewModel.onUserFinishedSpeakingOnMic(
                                                        me = myParticipant,
                                                        profile = myProfile,
                                                        liveMemberRepliesEnabled = appSettings.liveRoomMemberRepliesEnabled
                                                    )
                                                }
                                                viewModel.setPushToTalkActive(!micOn, myParticipant, room)
                                            }
                                        },
                                        onPress = {
                                            if (!isTapMode) {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (!hasPerm) {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    return@detectTapGestures
                                                }
                                                isPttPressed = true
                                                val pressStart = System.currentTimeMillis()
                                                viewModel.setPushToTalkActive(true, myParticipant, room)
                                                tryAwaitRelease()
                                                isPttPressed = false
                                                viewModel.setPushToTalkActive(false, myParticipant, room)
                                                if (System.currentTimeMillis() - pressStart >= 900L) {
                                                    viewModel.onUserFinishedSpeakingOnMic(
                                                        me = myParticipant,
                                                        profile = myProfile,
                                                        liveMemberRepliesEnabled = appSettings.liveRoomMemberRepliesEnabled
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("push_to_talk_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPttPressed || micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                    contentDescription = appStrings.holdToTalk,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isPttPressed || micOn -> appStrings.onAir
                                        isTapMode -> appStrings.tapToTalk
                                        else -> appStrings.holdToTalk
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                            }
                        }

                        // Stage Seat Toggle (Take Stage / Step Down)
                        FilledTonalIconButton(
                            onClick = {
                                if (room?.roomStatus == "live") {
                                    viewModel.toggleStageSeat(myParticipant, room)
                                }
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (onStage) CoralPulse.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (onStage) CoralPulse else ElectricCyan
                            ),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("toggle_stage_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Podcasts,
                                contentDescription = if (onStage) stringResource(R.string.action_step_down)
                                else stringResource(R.string.action_take_stage)
                            )
                        }

                        // Raise Hand Toggle (always accessible when in audience)
                        if (!onStage) {
                            FilledTonalIconButton(
                                onClick = { viewModel.toggleHandRaised(myParticipant) },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (handUp) StageAmber.copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (handUp) StageAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("raise_hand_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FrontHand,
                                    contentDescription = if (handUp) stringResource(R.string.action_lower_hand)
                                    else stringResource(R.string.action_raise_hand)
                                )
                            }
                        } else {
                            // Camera Toggle & Flip when on stage
                            FilledTonalIconButton(
                                onClick = {
                                    if (!camOn) {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) viewModel.toggleCamera(myParticipant)
                                        else camPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    } else {
                                        viewModel.toggleCamera(myParticipant)
                                    }
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (camOn) CoralPulse.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (camOn) CoralPulse else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("toggle_cam_button")
                            ) {
                                Icon(
                                    imageVector = if (camOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                    contentDescription = stringResource(R.string.cd_cam_toggle)
                                )
                            }
                            if (camOn) {
                                FilledTonalIconButton(
                                    onClick = viewModel::flipCamera,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("flip_cam_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = stringResource(R.string.cd_flip_cam)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Targeted User Gift Button (opens SendGiftBottomSheet!)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OwnerRoyalBg,
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, OwnerRoyalGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .clickable { showGiftSheet = true }
                                .testTag("open_gifts_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = stringResource(R.string.cd_gifts),
                                    tint = OwnerRoyalGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = appStrings.giftLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OwnerChampagne
                                )
                            }
                        }
                    }

                    // Classic Paltalk Writing & Font Toolbar (T Font · B · I · Size · Color · Clear · Emoji)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFE5EAF0), RoundedCornerShape(6.dp))
                            .border(0.7.dp, PaltalkRoomRosterDivider, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // T Font & Color Panel Toggle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (showFontBar) PaltalkBlue else PaltalkChatWhite)
                                .border(0.7.dp, if (showFontBar) PaltalkBlueDark else PaltalkRoomRosterDivider, RoundedCornerShape(4.dp))
                                .clickable {
                                    showFontBar = !showFontBar
                                    if (showFontBar) showEmojiBar = false
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("room_font_toolbar_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "T",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFamily = chatFontStyle.fontFamily
                                ),
                                color = if (showFontBar) Color.White else PaltalkChatBlack
                            )
                        }

                        // Bold Toggle (B)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (chatBold) PaltalkBlue else PaltalkChatWhite)
                                .border(0.7.dp, if (chatBold) PaltalkBlueDark else PaltalkRoomRosterDivider, RoundedCornerShape(4.dp))
                                .clickable { chatBold = !chatBold }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("room_text_bold_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "B",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = if (chatBold) Color.White else PaltalkChatBlack
                            )
                        }

                        // Italic Toggle (I)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (chatItalic) PaltalkBlue else PaltalkChatWhite)
                                .border(0.7.dp, if (chatItalic) PaltalkBlueDark else PaltalkRoomRosterDivider, RoundedCornerShape(4.dp))
                                .clickable { chatItalic = !chatItalic }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("room_text_italic_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "I",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = if (chatItalic) Color.White else PaltalkChatBlack
                            )
                        }

                        // Font Size Cycle (S / M / L)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(PaltalkChatWhite)
                                .border(0.7.dp, PaltalkRoomRosterDivider, RoundedCornerShape(4.dp))
                                .clickable {
                                    chatFontSize = when (chatFontSize) {
                                        ChatFontSize.SMALL -> ChatFontSize.MEDIUM
                                        ChatFontSize.MEDIUM -> ChatFontSize.LARGE
                                        ChatFontSize.LARGE -> ChatFontSize.SMALL
                                    }
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("room_text_size_cycle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (chatFontSize) {
                                    ChatFontSize.SMALL -> "A-"
                                    ChatFontSize.MEDIUM -> "Aa"
                                    ChatFontSize.LARGE -> "A+"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PaltalkChatBlack
                            )
                        }

                        // Active Text Color Indicator (opens font/color strip)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(PaltalkChatWhite)
                                .border(0.7.dp, PaltalkRoomRosterDivider, RoundedCornerShape(4.dp))
                                .clickable {
                                    showFontBar = !showFontBar
                                    if (showFontBar) showEmojiBar = false
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("room_text_color_indicator"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(chatTextColor.color)
                                )
                                Text(
                                    text = if (appStrings.isArabic) chatTextColor.labelAr else chatTextColor.labelEn,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = PaltalkChatBlack
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Clear Chat Screen (Classic Paltalk)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(PaltalkChatWhite)
                                .border(0.7.dp, PaltalkRoomRosterDivider, RoundedCornerShape(4.dp))
                                .clickable { clearedBeforeCount = allMessages.size }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("room_clear_chat_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (appStrings.isArabic) "مسح" else "Clear",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFF475569)
                            )
                        }
                    }

                    // Collapsible Font Family & Text Color Picker Strip
                    AnimatedVisibility(visible = showFontBar) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PaltalkChatWhite, RoundedCornerShape(6.dp))
                                .border(0.8.dp, PaltalkRoomRosterDivider, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Font Family Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(ChatFontStyle.entries, key = { "font_${it.key}" }) { styleOpt ->
                                    val selected = chatFontStyle == styleOpt
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (selected) PaltalkBlue else Color(0xFFF1F5F9))
                                            .border(
                                                0.8.dp,
                                                if (selected) PaltalkBlueDark else PaltalkRoomRosterDivider,
                                                RoundedCornerShape(5.dp)
                                            )
                                            .clickable { chatFontStyle = styleOpt }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .testTag("room_font_style_${styleOpt.key}")
                                    ) {
                                        Text(
                                            text = if (appStrings.isArabic) styleOpt.labelAr else styleOpt.labelEn,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = styleOpt.fontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (selected) Color.White else PaltalkChatBlack
                                        )
                                    }
                                }
                            }
                            // Text Color Swatches Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(ChatTextColor.entries, key = { "color_${it.key}" }) { colorOpt ->
                                    val selected = chatTextColor == colorOpt
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (selected) colorOpt.color.copy(alpha = 0.16f) else Color(0xFFF8FAFC))
                                            .border(
                                                width = if (selected) 1.4.dp else 0.7.dp,
                                                color = if (selected) colorOpt.color else PaltalkRoomRosterDivider,
                                                shape = RoundedCornerShape(5.dp)
                                            )
                                            .clickable { chatTextColor = colorOpt }
                                            .padding(horizontal = 7.dp, vertical = 4.dp)
                                            .testTag("room_text_color_${colorOpt.key}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(colorOpt.color)
                                        )
                                        Text(
                                            text = if (appStrings.isArabic) colorOpt.labelAr else colorOpt.labelEn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = colorOpt.color
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Quick Emoji & Mention Picker Bar
                    AnimatedVisibility(visible = showEmojiBar) {
                        val quickItems = remember {
                            listOf("@all ", "@here ", "\uD83D\uDD25", "\uD83D\uDC4F", "\u2764\uFE0F", "\uD83D\uDE02", "\uD83C\uDFA4", "\uD83D\uDC51", "\uD83D\uDC8E", "\uD83C\uDF89", "\uD83C\uDF39", "\u2728")
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_emoji_bar")
                        ) {
                            items(quickItems, key = { it }) { token ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (messageInput.length + token.length <= 500) {
                                                messageInput += token
                                            }
                                        }
                                ) {
                                    Text(
                                        text = token.trim(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (token.startsWith("@")) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Chat Input Row (with live WYSIWYG Font/Bold/Italic/Color + Emoji toggle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                showEmojiBar = !showEmojiBar
                                if (showEmojiBar) showFontBar = false
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (showEmojiBar) PaltalkBlue.copy(alpha = 0.28f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (showEmojiBar) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("toggle_emoji_bar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEmotions,
                                contentDescription = "Toggle emojis and mentions"
                            )
                        }

                        val activeInputColor = if (chatTextColor != ChatTextColor.AUTO) chatTextColor.color else PaltalkChatBlack
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { if (it.length <= 500) messageInput = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = chatFontStyle.fontFamily,
                                fontWeight = if (chatBold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (chatItalic) FontStyle.Italic else FontStyle.Normal,
                                fontSize = chatFontSize.bodySp.sp,
                                color = activeInputColor
                            ),
                            placeholder = {
                                Text(
                                    text = appStrings.roomChatHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color(0xFF64748B)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PaltalkChatWhite,
                                unfocusedContainerColor = PaltalkChatWhite,
                                focusedTextColor = activeInputColor,
                                unfocusedTextColor = activeInputColor,
                                focusedBorderColor = if (isPlatformOwner) OwnerGoldDeep else PaltalkBlue,
                                unfocusedBorderColor = PaltalkRoomRosterDivider
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_chat_input")
                        )

                        FilledTonalIconButton(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    val encoded = ChatTextFormatter.encode(
                                        rawText = messageInput,
                                        fontStyle = chatFontStyle,
                                        isBold = chatBold,
                                        isItalic = chatItalic,
                                        textColor = chatTextColor
                                    )
                                    viewModel.sendMessage(
                                        text = encoded,
                                        me = myParticipant,
                                        profile = myProfile,
                                        myStaffRole = myStaffRole,
                                        liveMemberRepliesEnabled = appSettings.liveRoomMemberRepliesEnabled
                                    )
                                    messageInput = ""
                                }
                            },
                            enabled = messageInput.isNotBlank() && room?.roomStatus == "live",
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isPlatformOwner) OwnerRoyalGold else MaterialTheme.colorScheme.primary,
                                contentColor = if (isPlatformOwner) Color.Black else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("room_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message)
                            )
                        }
                    }
                }
            }
        }

        // Compact Floating Gift Toast for small gifts (Rose / Heart)
        AnimatedVisibility(
            visible = showGiftBurstVisible && latestGiftBurst != null && activeFullScreenSplash == null,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 80.dp)
        ) {
            val burst = latestGiftBurst
            if (burst != null) {
                val (_, gift, recipientName) = burst
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = OwnerRoyalBg.copy(alpha = 0.96f),
                    modifier = Modifier.border(
                        width = 1.8.dp,
                        color = OwnerRoyalGold,
                        shape = RoundedCornerShape(24.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = gift.emoji, fontSize = 30.sp)
                        Column {
                            Text(
                                text = "${gift.title} → $recipientName",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OwnerRoyalGold
                            )
                            Text(
                                text = "Gift Delivered ✨",
                                style = MaterialTheme.typography.labelSmall,
                                color = OwnerChampagne
                            )
                        }
                    }
                }
            }
        }

        // FULL-SCREEN ANIMATED HIGH-VALUE GIFT SPLASH BANNER (Visible to Entire Room!)
        AnimatedVisibility(
            visible = activeFullScreenSplash != null,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(300)) + scaleOut(targetScale = 1.05f),
            modifier = Modifier.fillMaxSize()
        ) {
            val splash = activeFullScreenSplash
            if (splash != null) {
                FullScreenGiftSplashBanner(
                    gift = splash.first,
                    senderName = splash.second,
                    recipientName = splash.third,
                    onDismiss = { activeFullScreenSplash = null }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showMembersSheet) {
        RoomMembersSheet(
            participants = participants,
            currentUserId = viewModel.currentUserId,
            isCurrentUserHost = isHost,
            isPlatformOwner = isPlatformOwner,
            onDismiss = { showMembersSheet = false },
            onSendGiftTo = { target ->
                showMembersSheet = false
                giftRecipientTarget = target
                showGiftSheet = true
            },
            onPromoteToStage = { viewModel.moderateParticipant(it.userId, true) },
            onDemoteFromStage = { viewModel.moderateParticipant(it.userId, false) },
            onKick = if (isPlatformOwner) { target ->
                viewModel.kickParticipant(target.userId, target.displayName)
            } else null,
            onAddPal = { viewModel.addPal(it) },
            onWhisper = { target ->
                showMembersSheet = false
                viewModel.openWhisper(
                    myName = myProfile?.effectiveNickname ?: myParticipant?.displayName ?: "Member",
                    targetUserId = target.userId,
                    targetName = target.displayName,
                    onThreadReady = onOpenDirectThread
                )
            },
            onBlock = { viewModel.blockUser(it.userId, it.displayName) },
            onReport = { target ->
                showMembersSheet = false
                reportTarget = Triple("user", target.userId, "Report ${target.displayName}")
            }
        )
    }

    if (showGiftSheet) {
        val giftRecipients = if (isPlatformOwner) participants else otherParticipants
        SendGiftBottomSheet(
            recipients = giftRecipients,
            currentUserId = viewModel.currentUserId,
            initialRecipient = giftRecipientTarget,
            myCoinBalance = myProfile?.coinBalance ?: 500L,
            isOwner = isPlatformOwner,
            onDismiss = { showGiftSheet = false },
            onOpenRecharge = {
                showGiftSheet = false
                showRechargeDialog = true
            },
            onSendGift = { target, gift ->
                showGiftSheet = false
                viewModel.sendGiftToUser(
                    recipient = target,
                    gift = gift,
                    me = myParticipant,
                    profile = myProfile,
                    myStaffRole = myStaffRole
                )
            },
            onAwardCrownLevel = if (isPlatformOwner) { target, lvl ->
                showGiftSheet = false
                viewModel.ownerAwardCrown(target, lvl, myProfile)
            } else null
        )
    }

    // Sovereign Owner Right-Click / Long-Press Context Menu with ALL privileges
    val ctxTarget = ownerContextTarget
    if (ctxTarget != null && isPlatformOwner) {
        val liveTarget = participants.firstOrNull { it.userId == ctxTarget.userId } ?: ctxTarget
        OwnerUserContextMenuSheet(
            target = liveTarget,
            isTargetSelf = liveTarget.userId == viewModel.currentUserId,
            onDismiss = { ownerContextTarget = null },
            onSendGift = {
                ownerContextTarget = null
                giftRecipientTarget = liveTarget
                showGiftSheet = true
            },
            onAwardCrownLevel = { lvl ->
                ownerContextTarget = null
                viewModel.ownerAwardCrown(liveTarget, lvl, myProfile)
            },
            onSetNameColor = { dye ->
                ownerContextTarget = null
                viewModel.ownerSetNameColor(liveTarget, dye, myProfile)
            },
            onSetFlair = { flair ->
                ownerContextTarget = null
                viewModel.ownerSetFlair(liveTarget, flair)
            },
            onSendPoints = { pts ->
                ownerContextTarget = null
                viewModel.ownerSendPoints(liveTarget, pts, myProfile)
            },
            onSendCustomPoints = {
                ownerContextTarget = null
                customPointsTarget = liveTarget
            },
            onGrantCoins = {
                ownerContextTarget = null
                viewModel.ownerGrantCoins(liveTarget, 5000L)
            },
            onAssignRareNick = {
                ownerContextTarget = null
                rareNickTarget = liveTarget
            },
            onAppointRedAdmin = {
                ownerContextTarget = null
                appointAdminTarget = liveTarget
            },
            onRevokeRedAdmin = {
                ownerContextTarget = null
                viewModel.ownerRevokeRedAdmin(liveTarget)
            },
            onToggleStage = {
                ownerContextTarget = null
                viewModel.moderateParticipant(liveTarget.userId, !liveTarget.onStage)
            },
            onToggleMute = {
                ownerContextTarget = null
                viewModel.ownerMuteParticipant(liveTarget)
            },
            onKickFromRoom = {
                ownerContextTarget = null
                viewModel.kickParticipant(liveTarget.userId, liveTarget.displayName)
            },
            onSetRestriction = { voice, video, text ->
                ownerContextTarget = null
                viewModel.setRestriction(liveTarget, voice, video, text)
            },
            onBounce = {
                ownerContextTarget = null
                viewModel.bounceParticipant(liveTarget)
            },
            onSetRoomRank = { rank ->
                ownerContextTarget = null
                viewModel.setRoomRank(liveTarget, rank)
            },
            onLowerAllHands = {
                ownerContextTarget = null
                viewModel.lowerAllHands()
            },
            onGlobalBan = {
                ownerContextTarget = null
                globalBanTarget = liveTarget
            },
            onWhisper = {
                ownerContextTarget = null
                viewModel.openWhisper(
                    myName = myProfile?.effectiveNickname ?: myParticipant?.displayName ?: "OWNER",
                    targetUserId = liveTarget.userId,
                    targetName = liveTarget.displayName,
                    onThreadReady = onOpenDirectThread
                )
            },
            onAddPal = {
                ownerContextTarget = null
                viewModel.addPal(liveTarget)
            },
            onChangeMyPhoto = {
                ownerContextTarget = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClearMyPhoto = {
                ownerContextTarget = null
                viewModel.updateMyPhoto("")
            }
        )
    }

    val pendingPointsTarget = customPointsTarget
    if (pendingPointsTarget != null && isPlatformOwner) {
        SendCustomPointsDialog(
            targetName = pendingPointsTarget.displayName,
            onDismiss = { customPointsTarget = null },
            onConfirm = { pts ->
                customPointsTarget = null
                viewModel.ownerSendPoints(pendingPointsTarget, pts, myProfile)
            }
        )
    }

    val pendingAdmin = appointAdminTarget
    if (pendingAdmin != null && isPlatformOwner) {
        RoomAppointRedAdminDialog(
            target = pendingAdmin,
            onDismiss = { appointAdminTarget = null },
            onConfirm = { role, title, canMint, canClose, canBan, canReports ->
                appointAdminTarget = null
                viewModel.ownerAppointRedAdmin(
                    target = pendingAdmin,
                    role = role,
                    jobTitle = title,
                    canMintShortNicks = canMint,
                    canCloseRooms = canClose,
                    canBanUsers = canBan,
                    canManageReports = canReports
                )
            }
        )
    }

    val pendingNick = rareNickTarget
    if (pendingNick != null && isPlatformOwner) {
        RoomRareNicknameDialog(
            target = pendingNick,
            onDismiss = { rareNickTarget = null },
            onConfirm = { nick ->
                rareNickTarget = null
                viewModel.ownerAssignRareNickname(pendingNick, nick)
            }
        )
    }

    val pendingBan = globalBanTarget
    if (pendingBan != null && isPlatformOwner) {
        RoomGlobalBanDialog(
            target = pendingBan,
            onDismiss = { globalBanTarget = null },
            onConfirm = { reason ->
                globalBanTarget = null
                viewModel.ownerBanUser(pendingBan, reason)
            }
        )
    }

    if (showRechargeDialog) {
        CoinRechargeDialog(
            currentCoins = myProfile?.coinBalance ?: 500L,
            onDismiss = { showRechargeDialog = false },
            onSelectPack = { pack ->
                showRechargeDialog = false
                viewModel.rechargeCoins(pack.coins)
            }
        )
    }

    if (showSwitchAliasDialog && isPlatformOwner) {
        RoomSwitchAliasDialog(
            currentAlias = myParticipant?.displayName ?: appSettings.ownerRoomAliasNickname,
            isCurrentlyDisguised = myParticipant?.authorityTier == "member",
            isArabic = appStrings.isArabic,
            onDismiss = { showSwitchAliasDialog = false },
            onApplyAlias = { alias, hideBadge ->
                showSwitchAliasDialog = false
                viewModel.switchMyRoomIdentity(
                    aliasNickname = alias,
                    disguiseAsMember = hideBadge,
                    profile = myProfile,
                    myStaffRole = myStaffRole
                )
            },
            onRestoreOwnerIdentity = {
                showSwitchAliasDialog = false
                viewModel.switchMyRoomIdentity(
                    aliasNickname = null,
                    disguiseAsMember = false,
                    profile = myProfile,
                    myStaffRole = myStaffRole
                )
            }
        )
    }

    val pendingReport = reportTarget
    if (pendingReport != null) {
        ReportContentDialog(
            title = pendingReport.third,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                viewModel.reportContent(pendingReport.first, pendingReport.second, reason)
                reportTarget = null
            }
        )
    }
}

@Composable
private fun RoomChatMessageBubble(
    message: RoomMessage,
    isMine: Boolean,
    canDelete: Boolean,
    onDeleteMessage: () -> Unit,
    onClickSender: () -> Unit
) {
    when (message.messageType) {
        "system" -> {
            val isLeave = message.text.contains("left", ignoreCase = true) ||
                message.text.contains("removed", ignoreCase = true)
            Text(
                text = "*** ${message.text} ***",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = if (isLeave) PaltalkSystemMaroon else PaltalkSystemGreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            )
        }

        "gift" -> {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFF8E1),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.2.dp,
                        color = OwnerRoyalGold,
                        shape = RoundedCornerShape(10.dp)
                    )
            ) {
                val cleanedGiftText = remember(message.text) {
                    message.text
                        .replace(Regex("""\s*\([^)]*pts[^)]*\)""", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("""\s*·\s*👑\s*UPGRADED TO CROWN LV\.\d+!""", RegexOption.IGNORE_CASE), " · Crown Upgraded ✨")
                        .replace(Regex("""\bLv\.\s*\d+\b""", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("""\s{2,}"""), " ")
                        .trim()
                }
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (!message.recipientName.isNullOrBlank()) {
                            "\uD83C\uDF81 ${message.senderName} → ${message.recipientName}"
                        } else "\uD83C\uDF81 GIFT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = Color(0xFF9A6100)
                    )
                    Text(
                        text = cleanedGiftText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF3E2900)
                    )
                }
            }
        }

        "whisper" -> {
            val whisperShape = RoundedCornerShape(8.dp)
            Surface(
                shape = whisperShape,
                color = Color(0xFFF5ECFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NameDyePurpleLight.copy(alpha = 0.55f), whisperShape)
                    .clickable(onClick = onClickSender)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Private whisper",
                            tint = NameDyePurpleLight,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isMine) "Private Whisper → ${message.recipientName ?: "User"}"
                            else "Private Whisper from ${message.senderName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NameDyePurpleLight,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatShortTime(message.createdAt),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color(0xFF6B21A8)
                        )
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2E1065)
                    )
                }
            }
        }

        else -> {
            // Classic Crisp White Paltalk Inline Chat Line (Image 2 — zero heavy dark boxes!)
            val isOwnerMsg = message.senderAuthorityTier == "owner" || message.senderRole == "owner"
            val isAdminMsg = !isOwnerMsg && (message.senderAuthorityTier == "admin" || message.senderRole == "admin")
            val senderDyeColor = if (!isOwnerMsg && !isAdminMsg) {
                nameDyeColorFor(message.senderNameColor, onDarkSurface = false)
            } else null

            val parsed = remember(message.text) { ChatTextFormatter.parse(message.text) }
            val bodyColor = when {
                parsed.textColor != ChatTextColor.AUTO -> parsed.textColor.color
                isOwnerMsg -> Color(0xFF6B4200)
                isAdminMsg -> Color(0xFF8B1220)
                senderDyeColor != null -> senderDyeColor
                else -> PaltalkChatBlack
            }

            val styledMessage = remember(parsed.text, bodyColor) {
                buildAnnotatedString {
                    val mentionRegex = Regex("""@[A-Za-z0-9_]+""")
                    var cursor = 0
                    mentionRegex.findAll(parsed.text).forEach { match ->
                        if (match.range.first > cursor) {
                            withStyle(SpanStyle(color = bodyColor)) {
                                append(parsed.text.substring(cursor, match.range.first))
                            }
                        }
                        val token = match.value
                        val isGlobalMention = token.equals("@all", ignoreCase = true) ||
                            token.equals("@here", ignoreCase = true)
                        withStyle(
                            SpanStyle(
                                color = if (isGlobalMention) Color(0xFF9A5B00) else PaltalkBlueDark,
                                fontWeight = FontWeight.Black,
                                background = (if (isGlobalMention) OwnerRoyalGold else PaltalkBlue).copy(alpha = 0.22f)
                            )
                        ) {
                            append(token)
                        }
                        cursor = match.range.last + 1
                    }
                    if (cursor < parsed.text.length) {
                        withStyle(SpanStyle(color = bodyColor)) {
                            append(parsed.text.substring(cursor))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClickSender)
                    .padding(vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PaltalkNameplate(
                        name = "${message.senderName}:",
                        authorityTier = message.senderAuthorityTier,
                        staffTitle = message.senderStaffTitle,
                        role = message.senderRole,
                        crownLevel = message.senderCrownLevel,
                        nameColor = message.senderNameColor,
                        flair = message.senderFlair,
                        compact = true,
                        onDarkSurface = false,
                        animateCrownShimmer = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatShortTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color(0xFF8A94A3)
                    )
                    if (canDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete message",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onDeleteMessage)
                        )
                    }
                }
                val chatFontSp = LocalAppSettings.current.chatFontSize.bodySp.sp
                Text(
                    text = styledMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = parsed.fontStyle.fontFamily,
                        fontSize = chatFontSp,
                        lineHeight = (LocalAppSettings.current.chatFontSize.bodySp + 4.5f).sp,
                        fontWeight = when {
                            parsed.isBold -> FontWeight.Bold
                            isOwnerMsg -> FontWeight.SemiBold
                            else -> FontWeight.Normal
                        },
                        fontStyle = if (parsed.isItalic) FontStyle.Italic else FontStyle.Normal
                    ),
                    modifier = Modifier.padding(start = 2.dp, top = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun FullScreenGiftSplashBanner(
    gift: VirtualGift,
    senderName: String,
    recipientName: String,
    onDismiss: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "gift_splash_pulse")
    val iconScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_icon_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        OwnerRoyalGold.copy(alpha = 0.28f),
                        Color(0xD80A0F18),
                        Color(0xEE060A12)
                    )
                )
            )
            .clickable(onClick = onDismiss)
            .testTag("full_screen_gift_splash"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = OwnerRoyalBg.copy(alpha = 0.96f),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .border(
                    width = 2.2.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(OwnerRoyalGold, OwnerChampagne, OwnerRoyalGold)
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "✨ ROOM GIFT ANNOUNCEMENT ✨",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    ),
                    color = OwnerRoyalGold
                )
                Box(
                    modifier = Modifier
                        .size(94.dp)
                        .scale(iconScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    OwnerRoyalGold.copy(alpha = 0.45f),
                                    OwnerRoyalGold.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(1.5.dp, OwnerRoyalGold.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = gift.emoji, fontSize = 50.sp)
                }
                Text(
                    text = gift.title.uppercase(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = OwnerRoyalGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "$senderName  →  $recipientName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = OwnerChampagne,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Tap anywhere to dismiss",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}
