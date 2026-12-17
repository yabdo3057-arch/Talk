package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockedUser
import com.example.data.CrownProgression
import com.example.data.PublicProfile
import com.example.data.UserStatus
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerGoldDeep
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkBlue
import com.example.ui.theme.PaltalkChatBlack
import com.example.ui.theme.PaltalkChatWhite
import com.example.ui.theme.PaltalkMessengerHeaderBottom
import com.example.ui.theme.PaltalkMessengerHeaderTop
import com.example.ui.theme.PaltalkSectionBar

@Composable
internal fun AccountExecutiveHeroCard(
    profile: PublicProfile?,
    userEmail: String?,
    isOwner: Boolean,
    isArabic: Boolean,
    crownShimmerEnabled: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSelectStatus: (UserStatus) -> Unit,
    onOpenEditAccount: () -> Unit,
    onOpenNicknameDialog: () -> Unit
) {
    val activeStatus = UserStatus.fromKey(profile?.status ?: "online")
    val crownLevel = profile?.crownLevel ?: if (isOwner) 5L else 0L
    val crownPoints = profile?.crownPoints ?: 0L
    val coins = profile?.coinBalance ?: 500L
    val progress = CrownProgression.progressFraction(crownPoints, crownLevel)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PaltalkChatWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isOwner) 1.5.dp else 1.dp,
                color = if (isOwner) OwnerRoyalGold.copy(alpha = 0.7f) else LightOutlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Executive dark navy / steel header strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            if (isOwner) listOf(Color(0xFF1A2438), Color(0xFF283A5A))
                            else listOf(PaltalkMessengerHeaderTop, PaltalkMessengerHeaderBottom)
                        )
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clickable(onClick = onPickPhoto)
                            .testTag("settings_avatar_picker")
                    ) {
                        UserAvatar(
                            displayName = profile?.effectiveNickname ?: "Member",
                            photoUrl = profile?.photoUrl,
                            size = 64.dp,
                            status = activeStatus.key,
                            isOwner = isOwner
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isOwner) OwnerRoyalGold else PaltalkBlue)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = if (isArabic) "تغيير الصورة" else "Change photo",
                                tint = if (isOwner) Color(0xFF1A1404) else Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        PaltalkNameplate(
                            name = profile?.effectiveNickname ?: (if (isOwner) "OWNER" else "Member"),
                            authorityTier = if (isOwner) "owner" else (profile?.authorityTier ?: "member"),
                            staffTitle = profile?.staffTitle.orEmpty(),
                            crownLevel = crownLevel,
                            nameColor = profile?.nameColor.orEmpty(),
                            flair = profile?.flair.orEmpty(),
                            animateCrownShimmer = crownShimmerEnabled,
                            onDarkSurface = true
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = LiveEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!profile?.bio.isNullOrBlank()) {
                            Text(
                                text = profile?.bio.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Stats Strip: Coins + Crown Points + Level Progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountMetricPill(
                        label = if (isArabic) "رصيد الكوينز" else "Coins Wallet",
                        value = "$coins",
                        accent = OwnerGoldDeep,
                        modifier = Modifier.weight(1f)
                    )
                    AccountMetricPill(
                        label = if (isArabic) "نقاط التاج" else "Crown Points",
                        value = "$crownPoints",
                        accent = PaltalkBlue,
                        modifier = Modifier.weight(1f)
                    )
                    AccountMetricPill(
                        label = if (isArabic) "الحساب" else "Tier",
                        value = when {
                            isOwner -> "OWNER"
                            profile?.authorityTier == "admin" -> "ADMIN"
                            crownLevel > 0L -> "VIP $crownLevel"
                            else -> if (isArabic) "عضو" else "Member"
                        },
                        accent = if (isOwner) OwnerGoldDeep else LiveEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!isOwner && crownLevel < 5L) {
                    val nextGoal = CrownProgression.nextThreshold(crownLevel)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isArabic) "التقدم للتاج التالي" else "Next Crown Milestone",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF526377)
                            )
                            Text(
                                text = "$crownPoints / $nextGoal",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OwnerGoldDeep
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = OwnerRoyalGold,
                            trackColor = Color(0xFFE7ECF2)
                        )
                    }
                }

                // Inline Presence Status Pills
                Text(
                    text = if (isArabic) "حالة الاتصال الآن" else "Live Presence Status",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF526377)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        UserStatus.ONLINE to (if (isArabic) "متصل" else "Online"),
                        UserStatus.ON_AIR to (if (isArabic) "هواء" else "On Air"),
                        UserStatus.AWAY to (if (isArabic) "خارج" else "Away"),
                        UserStatus.BUSY to (if (isArabic) "مشغول" else "Busy"),
                        UserStatus.INVISIBLE to (if (isArabic) "مخفي" else "Stealth")
                    ).forEach { (statusOpt, label) ->
                        val selected = activeStatus == statusOpt
                        val dotColor = when (statusOpt) {
                            UserStatus.ONLINE -> LiveEmerald
                            UserStatus.ON_AIR -> PaltalkBlue
                            UserStatus.AWAY -> Color(0xFFF59E0B)
                            UserStatus.BUSY -> CoralPulse
                            UserStatus.INVISIBLE -> Color(0xFF6B7280)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) dotColor.copy(alpha = 0.14f) else Color(0xFFF5F7FA),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (selected) 1.4.dp else 0.8.dp,
                                    color = if (selected) dotColor else LightOutlineVariant,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectStatus(statusOpt) }
                                .testTag("settings_status_${statusOpt.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.size(3.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) PaltalkChatBlack else Color(0xFF526377),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Quick Account Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenEditAccount,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("settings_edit_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = if (isArabic) "تعديل الحساب" else "Edit Account",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenNicknameDialog,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("settings_change_nickname_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = if (isArabic) "الاسم المستعار" else "Nickname",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onRemovePhoto,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("settings_remove_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = if (isArabic) "حذف الصورة" else "Remove photo",
                                tint = CoralPulse,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xFFF6F8FB),
        modifier = modifier.border(0.8.dp, LightOutlineVariant, RoundedCornerShape(9.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = Color(0xFF526377),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun WebsiteDashboardSyncCard(
    totalUsersCount: Int,
    liveRoomsCount: Int,
    totalRoomMembersCount: Int,
    isSyncing: Boolean,
    isArabic: Boolean,
    onSyncNow: () -> Unit
) {
    SettingsSectionCard(
        title = if (isArabic) "مزامنة السحابة ولوحة تحكم الموقع" else "Cloud & Website Dashboard Sync",
        icon = Icons.Rounded.CloudSync
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = LiveEmerald,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "مرتبط بقاعدة Firestore المباشرة" else "Connected to Live Firestore",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = PaltalkChatBlack
                    )
                    Text(
                        text = if (isArabic) {
                            "المسارات المتزامنة: publicProfiles • rooms • participants"
                        } else {
                            "Synced collections: publicProfiles • rooms • participants"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF526377)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountMetricPill(
                    label = if (isArabic) "مستخدمي الدليل" else "Synced Users",
                    value = "$totalUsersCount",
                    accent = PaltalkBlue,
                    modifier = Modifier.weight(1f)
                )
                AccountMetricPill(
                    label = if (isArabic) "الغرف النشطة" else "Live Rooms",
                    value = "$liveRoomsCount",
                    accent = LiveEmerald,
                    modifier = Modifier.weight(1f)
                )
                AccountMetricPill(
                    label = if (isArabic) "المتواجدون بالغرف" else "Room Members",
                    value = "$totalRoomMembersCount",
                    accent = OwnerGoldDeep,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onSyncNow,
                enabled = !isSyncing,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PaltalkBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("settings_sync_cloud_button")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudSync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (isArabic) {
                        if (isSyncing) "جاري مزامنة الغرف والأعضاء..." else "مزامنة جميع الغرف والأعضاء للموقع الآن"
                    } else {
                        if (isSyncing) "Syncing rooms & members…" else "Sync All Rooms & Members to Dashboard"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

@Composable
internal fun OwnerAutoWelcomeAndAliasCard(
    autoWelcomeEnabled: Boolean,
    welcomeMessageEn: String,
    useRoomAlias: Boolean,
    roomAliasNickname: String,
    hideOwnerBadgeInRooms: Boolean,
    liveMemberRepliesEnabled: Boolean,
    isArabic: Boolean,
    onToggleAutoWelcome: (Boolean) -> Unit,
    onSaveWelcomeMessage: (String) -> Unit,
    onToggleUseRoomAlias: (Boolean) -> Unit,
    onSaveRoomAlias: (String) -> Unit,
    onToggleHideOwnerBadge: (Boolean) -> Unit,
    onToggleLiveMemberReplies: (Boolean) -> Unit
) {
    var draftWelcome by remember(welcomeMessageEn) { mutableStateOf(welcomeMessageEn) }
    var draftAlias by remember(roomAliasNickname) { mutableStateOf(roomAliasNickname) }

    SettingsSectionCard(
        title = if (isArabic) "الترحيب التلقائي وهوية دخول الغرف (الأونر)" else "Owner Auto-Welcome & Room Entry Identity",
        icon = Icons.Rounded.Badge
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsToggleRow(
                icon = Icons.Rounded.Edit,
                iconTint = OwnerGoldDeep,
                title = if (isArabic) "رسالة ترحيب إنجليزية تلقائية عند دخول أي غرفة" else "Auto-Post English Welcome on Room Entry",
                subtitle = if (isArabic) "تُرسل تلقائياً فور دخولك أي غرفة سواء باسم الأونر أو بأي اسم مستعار" else "Automatically posts your English greeting in every room you join",
                checked = autoWelcomeEnabled,
                onCheckedChange = onToggleAutoWelcome,
                testTag = "settings_toggle_owner_welcome"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftWelcome,
                    onValueChange = { if (it.length <= 240) draftWelcome = it },
                    label = {
                        Text(
                            if (isArabic) "نص رسالة الترحيب (بالإنجليزية)" else "English Welcome Greeting"
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_owner_welcome_input")
                )
                Button(
                    onClick = { onSaveWelcomeMessage(draftWelcome) },
                    enabled = draftWelcome.trim().isNotEmpty() && draftWelcome.trim() != welcomeMessageEn.trim(),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PaltalkBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .testTag("settings_save_welcome_btn")
                ) {
                    Text(
                        text = if (isArabic) "حفظ رسالة الترحيب" else "Save English Welcome",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }

            HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)

            SettingsToggleRow(
                icon = Icons.Rounded.Badge,
                iconTint = PaltalkBlue,
                title = if (isArabic) "الدخول للغرف باسم مستعار غير اسم الأونر" else "Enter Rooms with Custom Alias Nickname",
                subtitle = if (isArabic) "اختر اسماً مختلفاً تظهر به داخل الغرف مع بقاء كل صلاحيات الأونر لك" else "Appear under a chosen nickname in rooms while keeping full Owner controls",
                checked = useRoomAlias,
                onCheckedChange = onToggleUseRoomAlias,
                testTag = "settings_toggle_owner_alias"
            )

            if (useRoomAlias) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftAlias,
                        onValueChange = { if (it.length <= 32) draftAlias = it },
                        label = {
                            Text(if (isArabic) "الاسم المستعار لدخول الغرف" else "Room Entry Alias Nickname")
                        },
                        placeholder = { Text("e.g. Alex_VIP or CairoGuest") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_owner_alias_input")
                    )
                    Button(
                        onClick = { onSaveRoomAlias(draftAlias) },
                        enabled = draftAlias.trim().isNotEmpty() && draftAlias.trim() != roomAliasNickname.trim(),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PaltalkBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("settings_save_alias_btn")
                    ) {
                        Text(
                            text = if (isArabic) "حفظ الاسم المستعار" else "Save Room Alias",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                SettingsToggleRow(
                    icon = Icons.Rounded.PersonOff,
                    iconTint = Color(0xFF526377),
                    title = if (isArabic) "إخفاء تاج وشارة الأونر عند الدخول بالاسم المستعار" else "Hide Owner Crown & Badge in Alias Mode",
                    subtitle = if (isArabic) "ادخل كعضو عادي تماماً بدون إظهار أنك الأونر" else "Appear as a regular member while retaining hidden Owner moderation",
                    checked = hideOwnerBadgeInRooms,
                    onCheckedChange = onToggleHideOwnerBadge,
                    testTag = "settings_toggle_hide_owner_badge"
                )
            }

            HorizontalDivider(color = LightOutlineVariant, thickness = 0.8.dp)

            SettingsToggleRow(
                icon = Icons.Rounded.CloudDone,
                iconTint = LiveEmerald,
                title = if (isArabic) "تفاعل ورد الأعضاء داخل الغرفة عند التحدث" else "Interactive Live Room Member Replies",
                subtitle = if (isArabic) "يتفاعل أعضاء الغرفة الموجودون ويردون عليك عند الكتابة أو التحدث على المايك" else "Active room members respond naturally when you chat or speak on mic",
                checked = liveMemberRepliesEnabled,
                onCheckedChange = onToggleLiveMemberReplies,
                testTag = "settings_toggle_live_member_replies"
            )
        }
    }
}

@Composable
internal fun RoomSwitchAliasDialog(
    currentAlias: String,
    isCurrentlyDisguised: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onApplyAlias: (alias: String, hideOwnerBadge: Boolean) -> Unit,
    onRestoreOwnerIdentity: () -> Unit
) {
    var aliasInput by remember(currentAlias) { mutableStateOf(currentAlias) }
    var hideBadge by remember(isCurrentlyDisguised) { mutableStateOf(isCurrentlyDisguised) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "هوية الدخول داخل الغرفة" else "Room Entry Identity",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "يمكنك الدخول والتحدث بأي اسم مستعار داخل الغرفة بدلاً من نكنيم الأونر مع الاحتفاظ بكل صلاحياتك."
                    } else {
                        "Chat under any custom alias inside this room instead of your Owner nickname while keeping full controls."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF526377)
                )
                OutlinedTextField(
                    value = aliasInput,
                    onValueChange = { if (it.length <= 32) aliasInput = it },
                    label = { Text(if (isArabic) "الاسم المستعار للغرفة" else "Custom Room Nickname") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_alias_dialog_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { hideBadge = !hideBadge },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "إخفاء تاج الأونر (دخول كعضو عادي)" else "Hide Owner Crown (Regular Member)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = hideBadge,
                        onCheckedChange = { hideBadge = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyAlias(aliasInput.trim(), hideBadge) },
                enabled = aliasInput.trim().isNotEmpty(),
                modifier = Modifier.testTag("room_alias_apply_btn")
            ) {
                Text(if (isArabic) "تفعيل الاسم" else "Use Alias")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onRestoreOwnerIdentity) {
                    Text(if (isArabic) "نكنيم الأونر" else "Owner Nick")
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "إغلاق" else "Cancel")
                }
            }
        }
    )
}

@Composable
internal fun BlockedUsersManagerBlock(
    blockedUsers: List<BlockedUser>,
    isArabic: Boolean,
    onUnblock: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 11.dp)
                .testTag("settings_blocked_users_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOff,
                contentDescription = null,
                tint = CoralPulse,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "إدارة المحظورين (${blockedUsers.size})" else "Blocked Users (${blockedUsers.size})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = PaltalkChatBlack
                )
                Text(
                    text = if (isArabic) "عرض وفك الحظر عن الأعضاء المحظورين" else "Review and unblock restricted members",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF526377)
                )
            }
            Text(
                text = if (expanded) "▲" else "▼",
                fontSize = 11.sp,
                color = Color(0xFF526377)
            )
        }

        if (expanded) {
            if (blockedUsers.isEmpty()) {
                Text(
                    text = if (isArabic) "لا يوجد أي مستخدمين محظورين حالياً." else "No blocked users right now.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF526377),
                    modifier = Modifier.padding(start = 42.dp, end = 12.dp, bottom = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    blockedUsers.forEach { blocked ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF7F9FC))
                                .border(0.8.dp, LightOutlineVariant, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = blocked.displayName.ifBlank { blocked.blockedUserId },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PaltalkChatBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { onUnblock(blocked.blockedUserId) },
                                modifier = Modifier.testTag("settings_unblock_${blocked.blockedUserId}")
                            ) {
                                Text(
                                    text = if (isArabic) "فك الحظر" else "Unblock",
                                    color = PaltalkBlue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditAccountDialog(
    profile: PublicProfile?,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, handle: String, bio: String, status: UserStatus) -> Unit
) {
    var displayName by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
    var handle by remember(profile) { mutableStateOf(profile?.handle.orEmpty()) }
    var bio by remember(profile) { mutableStateOf(profile?.bio.orEmpty()) }
    val status = UserStatus.fromKey(profile?.status ?: "online")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "تعديل بيانات الحساب" else "Edit Account Profile",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 40) displayName = it },
                    label = { Text(if (isArabic) "اسم العرض" else "Display Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_edit_display_name")
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 30) handle = it },
                    label = { Text(if (isArabic) "المعرف (@handle)" else "Handle (@username)") },
                    leadingIcon = {
                        Icon(Icons.Rounded.AlternateEmail, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_edit_handle")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 180) bio = it },
                    label = { Text(if (isArabic) "النبذة الشخصية" else "Bio / Status Line") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_edit_bio")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, handle, bio, status) },
                enabled = displayName.trim().length >= 2 && handle.trim().length >= 2,
                modifier = Modifier.testTag("settings_edit_save_btn")
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
internal fun RegisterNicknameSettingsDialog(
    currentNickname: String,
    isOwner: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, (String) -> Unit) -> Unit
) {
    var nickInput by remember(currentNickname) { mutableStateOf(currentNickname) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "تحديث الاسم المستعار" else "Update Global Nickname",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) {
                        if (isOwner) "كأونر يمكنك تسجيل أي اسم إنجليزي مميز (حتى حرف واحد أو 3 حروف نادرة)."
                        else "أدخل اسماً إنجليزياً فريداً (4 أحرف على الأقل، أحرف وأرقام و _ فقط)."
                    } else {
                        if (isOwner) "As Owner, you can claim rare 1–3 letter English nicknames or any unique handle."
                        else "Choose a unique English nickname (4+ chars, letters, numbers & _)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF526377)
                )
                OutlinedTextField(
                    value = nickInput,
                    onValueChange = {
                        if (it.length <= 20) {
                            nickInput = it
                            errorText = null
                        }
                    },
                    label = { Text(if (isArabic) "الاسم الإنجليزي" else "English Nickname") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { err -> { Text(err) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_nickname_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(nickInput) { err -> errorText = err }
                },
                enabled = nickInput.trim().isNotEmpty(),
                modifier = Modifier.testTag("settings_nickname_save_btn")
            ) {
                Text(if (isArabic) "تسجيل" else "Claim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PaltalkChatWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, LightOutlineVariant, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaltalkSectionBar)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            content()
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    iconTint: Color = PaltalkBlue
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = PaltalkChatBlack
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF526377)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PaltalkBlue
            )
        )
    }
}
