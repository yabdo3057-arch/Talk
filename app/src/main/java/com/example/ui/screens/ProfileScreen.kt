package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CrownProgression
import com.example.data.LocalAppStrings
import com.example.data.NicknameValidator
import com.example.data.UiState
import com.example.data.UserStatus
import com.example.ui.components.BespokeCrownEmblem
import com.example.ui.components.CoinRechargeDialog
import com.example.ui.components.CoinWalletPill
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.UserAvatar
import com.example.ui.components.crownColorForLevel
import com.example.ui.components.encodeAvatarUriToDataUrl
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkAdminRedBg
import com.example.ui.theme.StageAmber
import com.example.viewmodel.MainViewModel

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    userEmail: String?,
    isOwner: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val profileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val palsState by viewModel.palsState.collectAsStateWithLifecycle()
    val blockedState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val hostedRoomsState by viewModel.myHostedRoomsState.collectAsStateWithLifecycle()
    val myStaffRoleState by viewModel.myStaffRoleState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val palsCount = (palsState as? UiState.Success)?.data?.size ?: 0
    val blockedUsers = (blockedState as? UiState.Success)?.data.orEmpty()
    val hostedRoomsCount = (hostedRoomsState as? UiState.Success)?.data?.size ?: 0
    val myStaffRole = (myStaffRoleState as? UiState.Success)?.data

    var showEditDialog by remember { mutableStateOf(false) }
    var showGuidelinesDialog by remember { mutableStateOf(false) }
    var showRechargeDialog by remember { mutableStateOf(false) }
    var showChangeNickDialog by remember { mutableStateOf(false) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeAvatarUriToDataUrl(context, uri)
            if (encoded != null) {
                viewModel.updateMyPhoto(encoded)
            }
        }
    }

    val effectiveAuthority = when {
        isOwner || profile?.authorityTier == "owner" -> "owner"
        myStaffRole != null || profile?.authorityTier == "admin" -> "admin"
        else -> "member"
    }
    val effectiveStaffTitle = when {
        effectiveAuthority == "owner" -> profile?.staffTitle?.ifBlank { "OWNER" } ?: "OWNER"
        myStaffRole != null -> myStaffRole.jobTitle.ifBlank { myStaffRole.role.uppercase() }
        else -> profile?.staffTitle.orEmpty()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "profile_title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = appStrings.studioProfile,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoinWalletPill(
                        coins = profile?.coinBalance ?: 0L,
                        isOwner = isOwner,
                        onClick = { showRechargeDialog = true }
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_settings_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = appStrings.settingsTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Quick App Settings & Language Card
        item(key = "profile_settings_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenSettings)
                    .testTag("profile_open_settings_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appStrings.openSettingsLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = appStrings.openSettingsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Profile Card — Exclusive Luxury Obsidian-Gold Sovereign Card for Owner
        item(key = "profile_card") {
            val isOwnerCard = effectiveAuthority == "owner"
            val cardShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        when (effectiveAuthority) {
                            "owner" -> Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1A1306),
                                    Color(0xFF0E0B05),
                                    Color(0xFF251B08)
                                )
                            )
                            "admin" -> Brush.linearGradient(
                                colors = listOf(PaltalkAdminRedBg, Color(0xFF1A080C))
                            )
                            else -> Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceContainer,
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                        }
                    )
                    .drawBehind {
                        if (isOwnerCard) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        OwnerRoyalGold.copy(alpha = 0.22f),
                                        OwnerRoyalGold.copy(alpha = 0.05f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.16f, size.height * 0.28f),
                                    radius = size.width * 0.45f
                                ),
                                radius = size.width * 0.45f,
                                center = Offset(size.width * 0.16f, size.height * 0.28f)
                            )
                        }
                    }
                    .border(
                        width = if (isOwnerCard || effectiveAuthority == "admin") 1.4.dp else 1.dp,
                        brush = when (effectiveAuthority) {
                            "owner" -> Brush.linearGradient(
                                colors = listOf(
                                    OwnerRoyalGold,
                                    OwnerChampagne,
                                    OwnerRoyalGold.copy(alpha = 0.45f),
                                    OwnerRoyalGold
                                )
                            )
                            "admin" -> Brush.horizontalGradient(listOf(PaltalkAdminRed, PaltalkAdminRed))
                            else -> Brush.horizontalGradient(
                                listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant)
                            )
                        },
                        shape = cardShape
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isOwnerCard) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BespokeCrownEmblem(level = 5L, isOwner = true, size = 16.dp)
                            Text(
                                text = "\u2726 PLATFORM SOVEREIGN \u2726",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.6.sp,
                                    fontSize = 10.sp
                                ),
                                color = OwnerRoyalGold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isOwnerCard) {
                                // Double-ringed luminous gold Sovereign Avatar Halo
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    OwnerRoyalGold.copy(alpha = 0.28f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            brush = Brush.sweepGradient(
                                                colors = listOf(
                                                    OwnerRoyalGold,
                                                    OwnerChampagne,
                                                    Color(0xFF8C6414),
                                                    OwnerRoyalGold
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                )
                            }
                            UserAvatar(
                                displayName = profile?.effectiveNickname ?: "Member",
                                photoUrl = profile?.photoUrl,
                                size = 64.dp,
                                status = profile?.status ?: "online",
                                isOwner = isOwnerCard,
                                borderColor = when (effectiveAuthority) {
                                    "owner" -> OwnerRoyalGold
                                    "admin" -> PaltalkAdminRed
                                    else -> ElectricCyan
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        profilePhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("profile_avatar_picker")
                            )
                            if (isOwnerCard) {
                                // Perched Sovereign Crown emblem overlapping top of avatar halo
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset(y = (-11).dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF140F06))
                                        .border(0.9.dp, OwnerRoyalGold, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    BespokeCrownEmblem(level = 5L, isOwner = true, size = 16.dp)
                                }
                            }
                            // Camera badge on bottom-start to indicate instant Photo Picker
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isOwnerCard) OwnerRoyalGold else ElectricCyan)
                                    .clickable {
                                        profilePhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Change profile photo",
                                    tint = Color.Black,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            PaltalkNameplate(
                                name = profile?.effectiveNickname ?: "Loading…",
                                authorityTier = effectiveAuthority,
                                staffTitle = effectiveStaffTitle,
                                role = if (isOwnerCard) "owner" else "listener",
                                crownLevel = profile?.crownLevel ?: 0L,
                                nameColor = profile?.nameColor.orEmpty(),
                                flair = profile?.flair.orEmpty(),
                                embedInContainer = false,
                                onDarkSurface = isOwnerCard
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "📷 تغيير صورتي",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOwnerCard) OwnerRoyalGold else ElectricCyan,
                                    modifier = Modifier
                                        .clickable {
                                            profilePhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("profile_change_photo_text")
                                )
                                if (!profile?.photoUrl.isNullOrBlank()) {
                                    Text(
                                        text = "إزالة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clickable { viewModel.updateMyPhoto("") }
                                            .testTag("profile_clear_photo_text")
                                    )
                                }
                            }
                            Text(
                                text = "@${profile?.handle ?: "member"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOwnerCard) OwnerChampagne.copy(alpha = 0.85f) else ElectricCyan
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            enabled = profile != null,
                            shape = RoundedCornerShape(12.dp),
                            border = if (isOwnerCard) {
                                androidx.compose.foundation.BorderStroke(1.dp, OwnerRoyalGold.copy(alpha = 0.7f))
                            } else null,
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (isOwnerCard) OwnerRoyalGold else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit",
                                color = if (isOwnerCard) OwnerChampagne else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!profile?.bio.isNullOrBlank()) {
                        Text(
                            text = profile!!.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Stats Strip (Points + Rooms Hosted + Saved Pals)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMetricTile(
                            icon = Icons.Rounded.WorkspacePremium,
                            tint = OwnerRoyalGold,
                            value = "${profile?.crownPoints ?: 0L}",
                            label = "Points",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_points_tile")
                        )
                        StudioMetricTile(
                            icon = Icons.Rounded.Podcasts,
                            tint = StageAmber,
                            value = "${profile?.roomsHostedCount ?: hostedRoomsCount.toLong()}",
                            label = "Rooms",
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricTile(
                            icon = Icons.Rounded.Groups,
                            tint = LiveEmerald,
                            value = "$palsCount",
                            label = "Pals",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(
                        onClick = { showChangeNickDialog = true },
                        enabled = profile != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_nickname_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = if (effectiveAuthority == "owner") OwnerRoyalGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOwner || myStaffRole != null) {
                                "Change / Claim Rare 1–3 Letter Nickname"
                            } else {
                                "Change English Nickname (4+ Letters)"
                            }
                        )
                    }
                }
            }
        }

        // Gift Coins Wallet & Crown Lv.1-5 Progression Card
        if (profile != null) {
            item(key = "crown_and_coins_card") {
                val crownLvl = profile.crownLevel
                val crownPts = profile.crownPoints
                val nextTarget = CrownProgression.nextThreshold(crownLvl)
                val crownColor = if (crownLvl > 0L) crownColorForLevel(crownLvl) else StageAmber
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, crownColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = crownColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = CrownProgression.label(crownLvl),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = crownColor
                                    )
                                    Text(
                                        text = if (crownLvl >= 5L) "Max Crown Level Reached ($crownPts pts)"
                                        else "$crownPts / $nextTarget Crown Pts to Lv.${crownLvl + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = { showRechargeDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OwnerRoyalGold,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier.testTag("profile_recharge_coins_button")
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Recharge", fontWeight = FontWeight.Bold)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { CrownProgression.progressFraction(crownPts, crownLvl) },
                            color = crownColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Wallet: ${profile.coinBalance} Coins · Send gifts to friends in live rooms so they level up their Crown from Lv.1 to Lv.5.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Authority Badge Card (Sovereign Royal Gold Owner OR Paltalk Red Management)
        if (isOwner) {
            item(key = "owner_authority_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = OwnerRoyalBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, OwnerRoyalGold, RoundedCornerShape(18.dp))
                        .testTag("profile_owner_badge")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = OwnerRoyalGold,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SOVEREIGN OWNER · Royal Gold Tier",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = OwnerRoyalGold
                                )
                                Text(
                                    text = "Exclusive golden crown & tag above all Red Admins. Full authority to appoint Red Management, mint 1–3 letter nicknames, and gift freely.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OwnerChampagne
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showChangeNickDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = OwnerRoyalGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Claim / Switch Rare 1–3 Letter Nickname", color = OwnerRoyalGold)
                        }
                    }
                }
            }
        } else if (myStaffRole != null) {
            item(key = "staff_role_card") {
                val perms = buildList {
                    if (myStaffRole.canMintShortNicks) add("Rare 1-3 Nicks")
                    if (myStaffRole.canCloseRooms) add("Close Rooms")
                    if (myStaffRole.canBanUsers) add("Ban Users")
                    if (myStaffRole.canManageReports) add("Manage Reports")
                }.ifEmpty { listOf("Standard Management Access") }.joinToString(" · ")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaltalkAdminRedBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, PaltalkAdminRed, RoundedCornerShape(18.dp))
                        .testTag("profile_staff_badge")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = PaltalkAdminRed,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PALTALK RED · ${myStaffRole.jobTitle.ifBlank { myStaffRole.role.uppercase() }}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PaltalkAdminRed
                                )
                                Text(
                                    text = "Privileges: $perms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (myStaffRole.canMintShortNicks) {
                            OutlinedButton(
                                onClick = { showChangeNickDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = PaltalkAdminRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Claim / Switch Rare 1–3 Letter Nickname", color = PaltalkAdminRed)
                            }
                        }
                    }
                }
            }
        }

        // Live Presence Status Picker
        item(key = "status_picker") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LIVE PRESENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(UserStatus.entries) { status ->
                            val selected = profile?.status == status.key
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateStatus(status) },
                                label = { Text(status.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("status_chip_${status.key}")
                            )
                        }
                    }
                }
            }
        }

        // Blocked Users Management (UGC Compliance)
        item(key = "blocked_section") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = CoralPulse,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Blocked Users (${blockedUsers.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (blockedUsers.isEmpty()) {
                        Text(
                            text = "You have not blocked any members.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        blockedUsers.forEach { blocked ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = blocked.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(onClick = { viewModel.unblockUser(blocked.blockedUserId) }) {
                                    Text(stringResource(R.string.action_unblock))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Community Safety Guidelines & Sign Out
        item(key = "safety_and_signout") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showGuidelinesDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("community_guidelines_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Community Safety Guidelines")
                }

                Button(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_sign_out))
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        var nameInput by remember(profile) { mutableStateOf(profile.displayName) }
        var handleInput by remember(profile) { mutableStateOf(profile.handle) }
        var bioInput by remember(profile) { mutableStateOf(profile.bio) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Studio Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 40) nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { if (it.length <= 30) handleInput = it },
                        label = { Text("Handle (letters, digits, _)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { if (it.length <= 180) bioInput = it },
                        label = { Text("Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(
                            displayName = nameInput,
                            handle = handleInput,
                            bio = bioInput,
                            status = UserStatus.fromKey(profile.status)
                        )
                        showEditDialog = false
                    },
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showGuidelinesDialog) {
        AlertDialog(
            onDismissRequest = { showGuidelinesDialog = false },
            title = { Text("TalkStage Community Guidelines") },
            text = {
                Text(
                    text = "Keep live rooms welcoming and respectful for everyone. Harassment, hate speech, spam, and inappropriate audio/video are strictly prohibited. Use the in-room Report or Block controls at any time to immediately hide a user's messages and alert moderation.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showGuidelinesDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }

    if (showRechargeDialog) {
        CoinRechargeDialog(
            currentCoins = profile?.coinBalance ?: 0L,
            onDismiss = { showRechargeDialog = false },
            onSelectPack = { pack ->
                viewModel.rechargeCoins(pack.coins)
                showRechargeDialog = false
            }
        )
    }

    if (showChangeNickDialog) {
        var nickInput by remember { mutableStateOf("") }
        var serverErr by remember { mutableStateOf<String?>(null) }
        val allowRare = isOwner || myStaffRole != null
        val validationErr = remember(nickInput, allowRare) {
            if (nickInput.isEmpty()) null else NicknameValidator.validateMessage(nickInput, allowRare)
        }
        AlertDialog(
            onDismissRequest = { showChangeNickDialog = false },
            title = {
                Text(
                    if (allowRare) "Claim Rare 1–3 Letter Nickname"
                    else "Register English Nickname"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (allowRare) {
                            "Owner & Management privilege: enter an exclusive 1–20 char English nickname (e.g. K, DJ, VIP)."
                        } else {
                            "Enter a unique English nickname (minimum 4 English letters; 1–3 letter nicks are reserved for Owner & Management)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nickInput,
                        onValueChange = {
                            if (it.length <= 20) {
                                nickInput = it
                                serverErr = null
                            }
                        },
                        label = { Text("New English Nickname") },
                        singleLine = true,
                        isError = validationErr != null || serverErr != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val shownErr = serverErr ?: validationErr
                    if (shownErr != null) {
                        Text(text = shownErr, style = MaterialTheme.typography.bodySmall, color = CoralPulse)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.registerNickname(
                            rawNickname = nickInput.trim(),
                            onSuccess = { showChangeNickDialog = false },
                            onError = { serverErr = it }
                        )
                    },
                    enabled = nickInput.isNotBlank() && validationErr == null,
                    colors = ButtonDefaults.buttonColors(containerColor = OwnerRoyalGold, contentColor = Color.Black)
                ) {
                    Text("Claim Nickname")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeNickDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudioMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
