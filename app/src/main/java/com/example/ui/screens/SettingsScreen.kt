package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.AudioQualityPreset
import com.example.data.ChatFontSize
import com.example.data.ChatFontStyle
import com.example.data.ChatTextColor
import com.example.data.LocalAppStrings
import com.example.data.MicMode
import com.example.data.UiState
import com.example.data.UserStatus
import com.example.data.WhisperPrivacy
import com.example.ui.components.BespokeCrownEmblem
import com.example.ui.components.encodeAvatarUriToDataUrl
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.LightBg
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerGoldDeep
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkBlue
import com.example.ui.theme.PaltalkBlueContainer
import com.example.ui.theme.PaltalkChatBlack
import com.example.ui.theme.PaltalkChatWhite
import com.example.ui.theme.PaltalkMessengerHeaderBottom
import com.example.ui.theme.PaltalkMessengerHeaderTop
import com.example.ui.theme.PaltalkRoomRosterBg
import com.example.ui.theme.PaltalkRoomRosterDivider
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    userEmail: String?,
    settings: AppSettings,
    settingsStore: AppSettingsStore,
    isOwner: Boolean,
    onNavigateBack: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isArabic = strings.isArabic
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val profileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val blockedState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val roomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val directoryState by viewModel.discoverableProfilesState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val blockedUsers = (blockedState as? UiState.Success)?.data.orEmpty()
    val liveRooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val syncedUsersCount = ((directoryState as? UiState.Success)?.data?.size ?: 0) + (if (profile != null) 1 else 0)
    val totalRoomMembers = remember(liveRooms) { liveRooms.sumOf { it.memberCount.toInt().coerceAtLeast(0) } }

    var showEditAccountDialog by remember { mutableStateOf(false) }
    var showNicknameDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var isSyncingCloud by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeAvatarUriToDataUrl(context, uri)
                }
                if (encoded != null) {
                    viewModel.updateMyPhoto(encoded)
                    snackbarHostState.showSnackbar(
                        if (isArabic) "تم تحديث صورتك الشخصية بنجاح" else "Profile photo updated"
                    )
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = LightBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Classic Paltalk Executive Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(PaltalkMessengerHeaderTop, PaltalkMessengerHeaderBottom)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. ACCOUNT IDENTITY HERO CARD
                    item(key = "section_account_hero") {
                        AccountExecutiveHeroCard(
                            profile = profile,
                            userEmail = userEmail,
                            isOwner = isOwner,
                            isArabic = isArabic,
                            crownShimmerEnabled = settings.crownShimmerEnabled,
                            onPickPhoto = {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = {
                                viewModel.updateMyPhoto(null)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (isArabic) "تم حذف الصورة الشخصية" else "Profile photo removed"
                                    )
                                }
                            },
                            onSelectStatus = { nextStatus ->
                                viewModel.updateStatus(nextStatus)
                            },
                            onOpenEditAccount = { showEditAccountDialog = true },
                            onOpenNicknameDialog = { showNicknameDialog = true }
                        )
                    }

                    // 1b. OWNER AUTO-WELCOME (ENGLISH), CUSTOM ROOM ALIAS & LIVE INTERACTIVE MEMBERS
                    if (isOwner) {
                        item(key = "section_owner_welcome_alias") {
                            OwnerAutoWelcomeAndAliasCard(
                                autoWelcomeEnabled = settings.ownerAutoWelcomeEnabled,
                                welcomeMessageEn = settings.ownerWelcomeMessageEn,
                                useRoomAlias = settings.ownerUseRoomAlias,
                                roomAliasNickname = settings.ownerRoomAliasNickname,
                                hideOwnerBadgeInRooms = settings.ownerHideOwnerBadgeInRooms,
                                liveMemberRepliesEnabled = settings.liveRoomMemberRepliesEnabled,
                                isArabic = isArabic,
                                onToggleAutoWelcome = settingsStore::setOwnerAutoWelcomeEnabled,
                                onSaveWelcomeMessage = { msg ->
                                    settingsStore.setOwnerWelcomeMessageEn(msg)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (isArabic) "تم حفظ رسالة الترحيب الإنجليزية" else "English welcome message saved"
                                        )
                                    }
                                },
                                onToggleUseRoomAlias = settingsStore::setOwnerUseRoomAlias,
                                onSaveRoomAlias = { alias ->
                                    settingsStore.setOwnerRoomAliasNickname(alias)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (isArabic) "تم حفظ الاسم المستعار لدخول الغرف" else "Room entry alias saved"
                                        )
                                    }
                                },
                                onToggleHideOwnerBadge = settingsStore::setOwnerHideOwnerBadgeInRooms,
                                onToggleLiveMemberReplies = settingsStore::setLiveRoomMemberRepliesEnabled
                            )
                        }
                    }

                    // 2. LANGUAGE SWITCHER
                    item(key = "section_language") {
                        SettingsSectionCard(
                            title = strings.sectionLanguage,
                            icon = Icons.Rounded.Language
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    val selected = settings.language == lang
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) PaltalkBlueContainer else Color(0xFFF6F8FB),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 1.8.dp else 1.dp,
                                                color = if (selected) PaltalkBlue else LightOutlineVariant,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { settingsStore.setLanguage(lang) }
                                            .testTag("settings_lang_${lang.code}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (lang == AppLanguage.ARABIC) "\uD83C\uDDEA\uD83C\uDDEC" else "\uD83C\uDDFA\uD83C\uDDF8",
                                                    fontSize = 18.sp
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = PaltalkBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = lang.nativeLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (selected) PaltalkBlue else PaltalkChatBlack
                                            )
                                            Text(
                                                text = lang.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF526377)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. PRIVACY & SECURITY CENTER
                    item(key = "section_privacy_security") {
                        val isInvisible = UserStatus.fromKey(profile?.status ?: "online") == UserStatus.INVISIBLE
                        SettingsSectionCard(
                            title = if (isArabic) "الخصوصية والأمان" else "Privacy & Security",
                            icon = Icons.Rounded.Lock
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Public,
                                    title = if (isArabic) "الظهور في دليل الأعضاء" else "Discoverable in Directory",
                                    subtitle = if (isArabic) "السماح للآخرين بالعثور على حسابك وإضافتك" else "Allow community members to find and add you",
                                    checked = profile?.discoverable ?: true,
                                    onCheckedChange = { viewModel.updateDiscoverable(it) },
                                    testTag = "settings_toggle_discoverable"
                                )
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    iconTint = Color(0xFF526377),
                                    title = if (isArabic) "وضع التخفي (غير مرئي)" else "Stealth / Invisible Mode",
                                    subtitle = if (isArabic) "تصفح الغرف والأصدقاء دون إظهار أنك متصل" else "Browse rooms & pals without appearing online",
                                    checked = isInvisible,
                                    onCheckedChange = { hide ->
                                        viewModel.updateStatus(if (hide) UserStatus.INVISIBLE else UserStatus.ONLINE)
                                    },
                                    testTag = "settings_toggle_stealth"
                                )
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)

                                // Whisper Privacy Segmented Selector
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "من يمكنه إرسال رسائل خاصة (الهمس)؟" else "Who can send you private whispers?",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PaltalkChatBlack
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WhisperPrivacy.entries.forEach { privacyOpt ->
                                            val selected = settings.whisperPrivacy == privacyOpt
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (selected) PaltalkBlue else Color(0xFFF3F6FA),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(
                                                        1.dp,
                                                        if (selected) PaltalkBlue else LightOutlineVariant,
                                                        RoundedCornerShape(9.dp)
                                                    )
                                                    .clickable { settingsStore.setWhisperPrivacy(privacyOpt) }
                                                    .testTag("settings_whisper_${privacyOpt.key}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isArabic) privacyOpt.labelAr else privacyOpt.labelEn,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selected) Color.White else PaltalkChatBlack
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)

                                BlockedUsersManagerBlock(
                                    blockedUsers = blockedUsers,
                                    isArabic = isArabic,
                                    onUnblock = { uid ->
                                        viewModel.unblockUser(uid)
                                    }
                                )
                            }
                        }
                    }

                    // 4. WRITING, FONTS & ROOM CHAT STUDIO
                    item(key = "section_writing_fonts") {
                        SettingsSectionCard(
                            title = strings.sectionRoomChat,
                            icon = Icons.Rounded.FormatSize
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Font Style Picker
                                    Text(
                                        text = if (isArabic) "نوع خط الكتابة الافتراضي" else "Default Chat Font Family",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = PaltalkChatBlack
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ChatFontStyle.entries.forEach { styleOpt ->
                                            val selected = settings.chatFontStyle == styleOpt
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (selected) PaltalkBlue else Color(0xFFF3F6FA),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(
                                                        1.dp,
                                                        if (selected) PaltalkBlue else LightOutlineVariant,
                                                        RoundedCornerShape(9.dp)
                                                    )
                                                    .clickable { settingsStore.setChatFontStyle(styleOpt) }
                                                    .testTag("settings_fontstyle_${styleOpt.key}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isArabic) styleOpt.labelAr else styleOpt.labelEn,
                                                        fontFamily = styleOpt.fontFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) Color.White else PaltalkChatBlack
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Size + Bold + Italic Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(
                                            ChatFontSize.SMALL to strings.fontSmall,
                                            ChatFontSize.MEDIUM to strings.fontMedium,
                                            ChatFontSize.LARGE to strings.fontLarge
                                        ).forEach { (sizeOpt, label) ->
                                            val selected = settings.chatFontSize == sizeOpt
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (selected) PaltalkBlue else Color(0xFFF3F6FA),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(
                                                        1.dp,
                                                        if (selected) PaltalkBlue else LightOutlineVariant,
                                                        RoundedCornerShape(9.dp)
                                                    )
                                                    .clickable { settingsStore.setChatFontSize(sizeOpt) }
                                                    .testTag("settings_font_${sizeOpt.key}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selected) Color.White else PaltalkChatBlack
                                                    )
                                                }
                                            }
                                        }

                                        // Bold Toggle
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (settings.chatTextBold) PaltalkBlue else Color(0xFFF3F6FA),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .border(
                                                    1.dp,
                                                    if (settings.chatTextBold) PaltalkBlue else LightOutlineVariant,
                                                    RoundedCornerShape(9.dp)
                                                )
                                                .clickable { settingsStore.setChatTextBold(!settings.chatTextBold) }
                                                .testTag("settings_text_bold")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FormatBold,
                                                    contentDescription = "Bold",
                                                    tint = if (settings.chatTextBold) Color.White else PaltalkChatBlack,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        // Italic Toggle
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (settings.chatTextItalic) PaltalkBlue else Color(0xFFF3F6FA),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .border(
                                                    1.dp,
                                                    if (settings.chatTextItalic) PaltalkBlue else LightOutlineVariant,
                                                    RoundedCornerShape(9.dp)
                                                )
                                                .clickable { settingsStore.setChatTextItalic(!settings.chatTextItalic) }
                                                .testTag("settings_text_italic")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FormatItalic,
                                                    contentDescription = "Italic",
                                                    tint = if (settings.chatTextItalic) Color.White else PaltalkChatBlack,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // 8 Chat Text Color Swatches
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ChatTextColor.entries.forEach { colorOpt ->
                                            val selected = settings.chatTextColor == colorOpt
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(colorOpt.color)
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) OwnerRoyalGold else Color.White,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { settingsStore.setChatTextColor(colorOpt) }
                                                    .testTag("settings_chatcolor_${colorOpt.key}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Live WYSIWYG Chat Preview Box
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PaltalkChatWhite,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, PaltalkRoomRosterDivider, RoundedCornerShape(8.dp))
                                    ) {
                                        Text(
                                            text = strings.chatFontSample,
                                            fontSize = settings.chatFontSize.bodySp.sp,
                                            fontFamily = settings.chatFontStyle.fontFamily,
                                            fontWeight = if (settings.chatTextBold) FontWeight.Bold else FontWeight.Normal,
                                            fontStyle = if (settings.chatTextItalic) FontStyle.Italic else FontStyle.Normal,
                                            color = settings.chatTextColor.color,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)

                                SettingsToggleRow(
                                    icon = Icons.Rounded.Videocam,
                                    title = if (isArabic) "فتح نافذة الكاميرا تلقائياً عند دخول الغرفة" else "Auto-Open Video Stage on Entry",
                                    subtitle = if (isArabic) "معطل افتراضياً للدخول المباشر للشات دون نوافذ مزعجة" else "Off by default for clean direct chatroom entry",
                                    checked = settings.autoExpandVideoStage,
                                    onCheckedChange = settingsStore::setAutoExpandVideoStage,
                                    testTag = "settings_toggle_auto_stage"
                                )
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.PeopleOutline,
                                    title = strings.joinLeaveTitle,
                                    subtitle = strings.joinLeaveSubtitle,
                                    checked = settings.showJoinLeaveMessages,
                                    onCheckedChange = settingsStore::setShowJoinLeaveMessages,
                                    testTag = "settings_toggle_join_leave"
                                )
                            }
                        }
                    }

                    // 5. AUDIO, MICROPHONE & BROADCAST STUDIO
                    item(key = "section_audio_studio") {
                        SettingsSectionCard(
                            title = if (isArabic) "استوديو الصوت والمايكروفون" else "Audio, Mic & Broadcast Studio",
                            icon = Icons.Rounded.Mic
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Mic Mode Selector
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.TouchApp, null, tint = PaltalkBlue, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.micModeTitle,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = PaltalkChatBlack
                                            )
                                            Text(
                                                text = strings.micModeSubtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF526377)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            MicMode.HOLD_TO_TALK to strings.micHoldOption,
                                            MicMode.TAP_TO_TOGGLE to strings.micTapOption
                                        ).forEach { (modeOpt, label) ->
                                            val selected = settings.micMode == modeOpt
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (selected) PaltalkBlue else Color(0xFFF3F6FA),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(
                                                        1.dp,
                                                        if (selected) PaltalkBlue else LightOutlineVariant,
                                                        RoundedCornerShape(9.dp)
                                                    )
                                                    .clickable { settingsStore.setMicMode(modeOpt) }
                                                    .testTag("settings_mic_${modeOpt.key}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selected) Color.White else PaltalkChatBlack
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)

                                // Broadcast Audio Quality Selector
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, null, tint = PaltalkBlue, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = if (isArabic) "جودة بث الصوت" else "Broadcast Audio Quality",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PaltalkChatBlack
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AudioQualityPreset.entries.forEach { preset ->
                                            val selected = settings.audioQuality == preset
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (selected) PaltalkBlue else Color(0xFFF3F6FA),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(
                                                        1.dp,
                                                        if (selected) PaltalkBlue else LightOutlineVariant,
                                                        RoundedCornerShape(9.dp)
                                                    )
                                                    .clickable { settingsStore.setAudioQuality(preset) }
                                                    .testTag("settings_audio_${preset.key}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isArabic) preset.labelAr else preset.labelEn,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selected) Color.White else PaltalkChatBlack
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.SurroundSound,
                                    title = if (isArabic) "عزل الضوضاء الذكي" else "Smart Noise Suppression",
                                    subtitle = if (isArabic) "تصفية الضجيج الخلفي تلقائياً أثناء التحدث" else "Filter background noise during live voice broadcast",
                                    checked = settings.noiseSuppressionEnabled,
                                    onCheckedChange = settingsStore::setNoiseSuppressionEnabled,
                                    testTag = "settings_toggle_noise_suppression"
                                )
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Hearing,
                                    title = if (isArabic) "إلغاء صدى الصوت (AEC)" else "Acoustic Echo Cancellation",
                                    subtitle = if (isArabic) "منع تردد الصوت عند استخدام السماعات الخارجية" else "Prevent speaker feedback loops inside voice rooms",
                                    checked = settings.echoCancellationEnabled,
                                    onCheckedChange = settingsStore::setEchoCancellationEnabled,
                                    testTag = "settings_toggle_echo_cancel"
                                )
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.ScreenLockPortrait,
                                    title = strings.keepScreenOnTitle,
                                    subtitle = strings.keepScreenOnSubtitle,
                                    checked = settings.keepScreenOnInRooms,
                                    onCheckedChange = settingsStore::setKeepScreenOnInRooms,
                                    testTag = "settings_toggle_keep_screen"
                                )
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.VolumeUp,
                                    iconTint = LiveEmerald,
                                    title = strings.soundEffectsTitle,
                                    subtitle = strings.soundEffectsSubtitle,
                                    checked = settings.soundEffectsEnabled,
                                    onCheckedChange = { enabled ->
                                        settingsStore.setSoundEffectsEnabled(enabled)
                                        if (enabled) playClassicRoomChime()
                                    },
                                    testTag = "settings_toggle_sound"
                                )
                            }
                        }
                    }

                    // 6. 24K GOLD CROWNS & VISUAL EFFECTS
                    item(key = "section_visuals_crowns") {
                        SettingsSectionCard(
                            title = strings.sectionVisualsAudio,
                            icon = Icons.Rounded.AutoAwesome
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    iconTint = OwnerGoldDeep,
                                    title = strings.crownShimmerTitle,
                                    subtitle = strings.crownShimmerSubtitle,
                                    checked = settings.crownShimmerEnabled,
                                    onCheckedChange = settingsStore::setCrownShimmerEnabled,
                                    testTag = "settings_toggle_shimmer"
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PaltalkRoomRosterBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                        .border(1.dp, PaltalkRoomRosterDivider, RoundedCornerShape(10.dp))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(1L, 2L, 3L, 4L, 5L).forEach { lvl ->
                                                BespokeCrownEmblem(
                                                    level = lvl,
                                                    size = if (lvl == 5L) 30.dp else 26.dp,
                                                    animateShimmer = settings.crownShimmerEnabled
                                                )
                                            }
                                            if (isOwner) {
                                                BespokeCrownEmblem(
                                                    level = 5L,
                                                    isOwner = true,
                                                    size = 32.dp,
                                                    animateShimmer = settings.crownShimmerEnabled
                                                )
                                            }
                                        }
                                        Text(
                                            text = strings.crownGalleryCaption,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF5A584C),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)
                                SettingsToggleRow(
                                    icon = Icons.Rounded.CardGiftcard,
                                    iconTint = OwnerGoldDeep,
                                    title = strings.giftSplashTitle,
                                    subtitle = strings.giftSplashSubtitle,
                                    checked = settings.giftSplashEnabled,
                                    onCheckedChange = settingsStore::setGiftSplashEnabled,
                                    testTag = "settings_toggle_gift_splash"
                                )
                            }
                        }
                    }

                    // 7. CLOUD & WEBSITE DASHBOARD SYNC CENTER
                    item(key = "section_cloud_dashboard") {
                        WebsiteDashboardSyncCard(
                            totalUsersCount = syncedUsersCount,
                            liveRoomsCount = liveRooms.size,
                            totalRoomMembersCount = totalRoomMembers,
                            isSyncing = isSyncingCloud,
                            isArabic = isArabic,
                            onSyncNow = {
                                isSyncingCloud = true
                                viewModel.syncCommunityRoomsAndUsers { success ->
                                    isSyncingCloud = false
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (success) {
                                                if (isArabic) "تمت مزامنة جميع الغرف والأعضاء مع قاعدة البيانات!" else "All rooms & members synced to Firestore!"
                                            } else {
                                                if (isArabic) "تعذرت المزامنة حالياً" else "Sync could not complete"
                                            }
                                        )
                                    }
                                }
                            }
                        )
                    }

                    // 8. RESET & SIGN OUT ACTIONS
                    item(key = "section_actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    settingsStore.resetDefaults()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(strings.resetDoneToast)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = PaltalkBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = if (isArabic) "افتراضي" else "Reset",
                                    fontWeight = FontWeight.Bold,
                                    color = PaltalkBlue
                                )
                            }

                            Button(
                                onClick = { showSignOutConfirm = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CoralPulse),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_signout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = strings.signOut,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditAccountDialog) {
        EditAccountDialog(
            profile = profile,
            isArabic = isArabic,
            onDismiss = { showEditAccountDialog = false },
            onSave = { name, handle, bio, status ->
                showEditAccountDialog = false
                viewModel.updateProfile(name, handle, bio, status)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isArabic) "تم حفظ تعديلات حسابك" else "Account profile saved"
                    )
                }
            }
        )
    }

    if (showNicknameDialog) {
        RegisterNicknameSettingsDialog(
            currentNickname = profile?.nickname.orEmpty(),
            isOwner = isOwner,
            isArabic = isArabic,
            onDismiss = { showNicknameDialog = false },
            onConfirm = { newNick, onError ->
                viewModel.registerNickname(
                    rawNickname = newNick,
                    onSuccess = { claimed ->
                        showNicknameDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isArabic) "تم تسجيل الاسم المستعار ($claimed)" else "Nickname \"$claimed\" registered!"
                            )
                        }
                    },
                    onError = onError
                )
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text(if (isArabic) "تسجيل الخروج" else "Sign Out", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isArabic) "هل تريد تسجيل الخروج من حسابك الآن؟"
                    else "Are you sure you want to sign out of your account?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOutClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPulse),
                    modifier = Modifier.testTag("settings_confirm_signout_btn")
                ) {
                    Text(strings.signOut)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

fun playClassicRoomChime() {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
    }
}
