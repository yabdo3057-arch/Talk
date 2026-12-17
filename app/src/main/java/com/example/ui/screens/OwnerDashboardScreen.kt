package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminJobTitles
import com.example.data.BannedUser
import com.example.data.ChatRoom
import com.example.data.NicknameClaim
import com.example.data.NicknameValidator
import com.example.data.PlatformConfig
import com.example.data.PublicProfile
import com.example.data.SafetyReport
import com.example.data.StaffRole
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatShortTime
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkAdminRedBg
import com.example.ui.theme.StageAmber
import com.example.viewmodel.OwnerViewModel

@Composable
fun OwnerDashboardScreen(
    viewModel: OwnerViewModel,
    ownerEmail: String,
    onOpenRoom: (String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val configState by viewModel.platformConfigState.collectAsStateWithLifecycle()
    val profilesState by viewModel.allProfilesState.collectAsStateWithLifecycle()
    val staffState by viewModel.staffRolesState.collectAsStateWithLifecycle()
    val roomsState by viewModel.allRoomsState.collectAsStateWithLifecycle()
    val bannedState by viewModel.bannedUsersState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val nicknamesState by viewModel.nicknamesState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Control, 1: Staff & Users, 2: Rare 1-3 Nicks, 3: Rooms, 4: Reports
    var userSearch by remember { mutableStateOf("") }
    var staffDialogTarget by remember { mutableStateOf<Pair<PublicProfile, StaffRole?>?>(null) }
    var banDialogTarget by remember { mutableStateOf<PublicProfile?>(null) }
    var rareNickDialogTarget by remember { mutableStateOf<PublicProfile?>(null) }
    var showReserveRareNickDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            onFeedback(feedback!!)
            viewModel.clearFeedback()
        }
    }

    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val staffList = (staffState as? UiState.Success)?.data.orEmpty()
    val staffMap = remember(staffList) { staffList.associateBy { it.userId } }
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val bannedList = (bannedState as? UiState.Success)?.data.orEmpty()
    val bannedMap = remember(bannedList) { bannedList.associateBy { it.userId } }
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val nicknames = (nicknamesState as? UiState.Success)?.data.orEmpty()
    val openReportsCount = reports.count { it.status == "open" }
    val config = (configState as? UiState.Success)?.data ?: PlatformConfig()

    val tabs = listOf(
        "Control",
        "Red Admins & Users",
        "Rare 1-3 Nicks (${nicknames.count { it.isRareShort }})",
        "Rooms (${rooms.size})",
        "Reports ($openReportsCount)"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sovereign Royal Gold Owner Command Center Header
        item(key = "owner_header") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = OwnerRoyalBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(listOf(OwnerRoyalGold, OwnerChampagne, OwnerRoyalGold)),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    OwnerRoyalGold.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = OwnerRoyalGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "SOVEREIGN OWNER COMMAND",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = OwnerRoyalGold
                        )
                    }
                    Text(
                        text = "Root Authority · Verified $ownerEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = OwnerChampagne
                    )
                    Text(
                        text = "Royal Gold Tier above all Red Admins: appoint Red Management with custom Job Titles, mint rare 1-3 letter English nicknames, grant Coins, override rooms, and ban accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section Selector Chips
        item(key = "owner_tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.indices.toList()) { index ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(tabs[index]) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OwnerRoyalGold,
                            selectedLabelColor = Color.Black,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("owner_tab_$index")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // KPI Summary Strip
                item(key = "kpi_row_1") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OwnerStatCard(
                            label = "Accounts",
                            value = "${profiles.size}",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        OwnerStatCard(
                            label = "Live Rooms",
                            value = "${rooms.count { it.roomStatus == "live" }}",
                            accent = LiveEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        OwnerStatCard(
                            label = "Staff",
                            value = "${staffList.size}",
                            accent = StageAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item(key = "kpi_row_2") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OwnerStatCard(
                            label = "Open Reports",
                            value = "$openReportsCount",
                            accent = CoralPulse,
                            modifier = Modifier.weight(1f)
                        )
                        OwnerStatCard(
                            label = "Global Bans",
                            value = "${bannedList.size}",
                            accent = CoralPulse,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Global Platform Settings Editor (Owner-Exclusive)
                item(key = "global_controls") {
                    PlatformControlsCard(
                        config = config,
                        onSave = { banner, maintenance, allowCreate, chatEnabled ->
                            viewModel.savePlatformConfig(
                                announcementBanner = banner,
                                maintenanceMode = maintenance,
                                allowRoomCreation = allowCreate,
                                globalChatEnabled = chatEnabled
                            )
                        }
                    )
                }
            }

            1 -> {
                item(key = "user_search") {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        placeholder = { Text("Search all members to appoint Admin/Mod or Ban…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (userSearch.isNotEmpty()) {
                                IconButton(onClick = { userSearch = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_user_search")
                    )
                }

                if (profilesState is UiState.Loading) {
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
                } else {
                    val q = userSearch.trim()
                    val filtered = profiles.filter {
                        q.isEmpty() ||
                            it.effectiveNickname.contains(q, ignoreCase = true) ||
                            it.displayName.contains(q, ignoreCase = true) ||
                            it.handle.contains(q, ignoreCase = true)
                    }
                    items(filtered, key = { "acct_${it.userId}" }) { profile ->
                        val isSelfOwner = profile.userId == viewModel.ownerUserId
                        val staffRole = staffMap[profile.userId]
                        val banRecord = bannedMap[profile.userId]

                        OwnerAccountRow(
                            profile = profile,
                            isSelfOwner = isSelfOwner,
                            staffRole = staffRole,
                            banRecord = banRecord,
                            onManageStaff = { staffDialogTarget = profile to staffRole },
                            onRevokeStaff = { viewModel.revokeStaffRole(profile.userId, profile.effectiveNickname) },
                            onAssignRareNick = { rareNickDialogTarget = profile },
                            onGrantCoins = { viewModel.grantCoins(profile.userId, profile.effectiveNickname, 5000L) },
                            onBanClick = { banDialogTarget = profile },
                            onUnbanClick = { viewModel.unbanUser(profile.userId, profile.effectiveNickname) }
                        )
                    }
                }
            }

            2 -> {
                // Rare 1, 2 & 3-Letter English Nicknames Minting Center
                item(key = "rare_nick_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = OwnerRoyalBg.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OwnerRoyalGold.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = OwnerRoyalGold)
                                Text(
                                    text = "Rare 1, 2 & 3-Letter Nicknames Vault",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OwnerRoyalGold
                                )
                            }
                            Text(
                                text = "Standard users must register 4+ English letters. Only Owner & Management can mint or assign rare 1-, 2-, or 3-letter nicknames (e.g. K, DJ, VIP, 77).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showReserveRareNickDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OwnerRoyalGold,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mint_rare_nick_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mint Rare 1-3 Letter Nickname", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (nicknames.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Badge,
                            title = "No registered nicknames yet",
                            subtitle = "All claimed English nicknames and rare 1–3 letter minted nicks appear here."
                        )
                    }
                } else {
                    items(nicknames, key = { "nick_${it.id}" }) { claim ->
                        NicknameRegistryRow(claim = claim)
                    }
                }
            }

            3 -> {
                if (rooms.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Podcasts,
                            title = "No rooms created yet",
                            subtitle = "All public and private rooms will appear here for full Owner control."
                        )
                    }
                } else {
                    items(rooms, key = { "owner_room_${it.id}" }) { room ->
                        OwnerRoomControlCard(
                            room = room,
                            onEnter = { onOpenRoom(room.id) },
                            onToggleFeature = { viewModel.toggleRoomFeatured(room) },
                            onToggleLive = { viewModel.toggleRoomLiveStatus(room) },
                            onDelete = { viewModel.deleteRoom(room) }
                        )
                    }
                }
            }

            4 -> {
                if (reports.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Flag,
                            title = "Safety queue is clear",
                            subtitle = "User-submitted room and member reports will show up here."
                        )
                    }
                } else {
                    items(reports, key = { "rep_${it.id}" }) { report ->
                        OwnerReportCard(
                            report = report,
                            onResolve = { viewModel.resolveReport(report.id, "resolved", "Reviewed by Owner") },
                            onDismiss = { viewModel.resolveReport(report.id, "dismissed", "Dismissed by Owner") },
                            onDelete = { viewModel.deleteReport(report.id) }
                        )
                    }
                }
            }
        }
    }

    val pendingStaff = staffDialogTarget
    if (pendingStaff != null) {
        AssignStaffRoleDialog(
            profile = pendingStaff.first,
            existingRole = pendingStaff.second,
            onDismiss = { staffDialogTarget = null },
            onConfirm = { role, jobTitle, canMintShortNicks, closeRooms, banUsers, manageReports ->
                viewModel.assignStaffRole(
                    target = pendingStaff.first,
                    role = role,
                    jobTitle = jobTitle,
                    canMintShortNicks = canMintShortNicks,
                    canCloseRooms = closeRooms,
                    canBanUsers = banUsers,
                    canManageReports = manageReports
                )
                staffDialogTarget = null
            }
        )
    }

    val pendingRareTarget = rareNickDialogTarget
    if (pendingRareTarget != null) {
        MintRareNicknameDialog(
            targetProfile = pendingRareTarget,
            onDismiss = { rareNickDialogTarget = null },
            onConfirm = { nick ->
                viewModel.mintRareNickname(nick, pendingRareTarget.userId, pendingRareTarget.effectiveNickname)
                rareNickDialogTarget = null
            }
        )
    }

    if (showReserveRareNickDialog) {
        MintRareNicknameDialog(
            targetProfile = null,
            onDismiss = { showReserveRareNickDialog = false },
            onConfirm = { nick ->
                viewModel.mintRareNickname(nick, "", "Vault")
                showReserveRareNickDialog = false
            }
        )
    }

    val pendingBan = banDialogTarget
    if (pendingBan != null) {
        BanUserDialog(
            profile = pendingBan,
            onDismiss = { banDialogTarget = null },
            onConfirm = { reason ->
                viewModel.banUser(pendingBan.userId, pendingBan.effectiveNickname, reason)
                banDialogTarget = null
            }
        )
    }
}

@Composable
private fun OwnerStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlatformControlsCard(
    config: PlatformConfig,
    onSave: (String, Boolean, Boolean, Boolean) -> Unit
) {
    var bannerText by remember(config.announcementBanner) { mutableStateOf(config.announcementBanner) }
    var maintenance by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
    var allowRooms by remember(config.allowRoomCreation) { mutableStateOf(config.allowRoomCreation) }
    var globalChat by remember(config.globalChatEnabled) { mutableStateOf(config.globalChatEnabled) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = StageAmber)
                Text(
                    text = "Global Platform Governance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = bannerText,
                onValueChange = { if (it.length <= 180) bannerText = it },
                label = { Text("Global Lobby Announcement Banner") },
                placeholder = { Text("Broadcast a live message to every user…") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_announcement_input")
            )

            ToggleControlRow(
                title = "Allow New Room Creation",
                subtitle = "Disable to lock new public/private rooms (Owner always bypasses)",
                checked = allowRooms,
                onCheckedChange = { allowRooms = it }
            )
            ToggleControlRow(
                title = "Global Chat Enabled",
                subtitle = "Master switch for live room messaging",
                checked = globalChat,
                onCheckedChange = { globalChat = it }
            )
            ToggleControlRow(
                title = "Maintenance Mode",
                subtitle = "Displays maintenance notice to standard members",
                checked = maintenance,
                onCheckedChange = { maintenance = it }
            )

            Button(
                onClick = { onSave(bannerText, maintenance, allowRooms, globalChat) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StageAmber,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("owner_save_config_button")
            ) {
                Text(
                    text = "Apply Owner Settings Globally",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun ToggleControlRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OwnerAccountRow(
    profile: PublicProfile,
    isSelfOwner: Boolean,
    staffRole: StaffRole?,
    banRecord: BannedUser?,
    onManageStaff: () -> Unit,
    onRevokeStaff: () -> Unit,
    onAssignRareNick: () -> Unit,
    onGrantCoins: () -> Unit,
    onBanClick: () -> Unit,
    onUnbanClick: () -> Unit
) {
    val effectiveAuthority = when {
        isSelfOwner || profile.authorityTier == "owner" -> "owner"
        staffRole != null || profile.authorityTier == "admin" -> "admin"
        else -> "member"
    }
    val effectiveTitle = when {
        effectiveAuthority == "owner" -> profile.staffTitle.ifBlank { "OWNER" }
        staffRole != null -> staffRole.jobTitle.ifBlank { staffRole.role.uppercase() }
        else -> profile.staffTitle
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when (effectiveAuthority) {
            "owner" -> OwnerRoyalBg.copy(alpha = 0.7f)
            "admin" -> PaltalkAdminRedBg.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (effectiveAuthority == "owner" || effectiveAuthority == "admin") 1.2.dp else 1.dp,
                color = when (effectiveAuthority) {
                    "owner" -> OwnerRoyalGold
                    "admin" -> PaltalkAdminRed.copy(alpha = 0.7f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    displayName = profile.effectiveNickname,
                    photoUrl = profile.photoUrl,
                    size = 44.dp,
                    status = profile.status,
                    borderColor = when (effectiveAuthority) {
                        "owner" -> OwnerRoyalGold
                        "admin" -> PaltalkAdminRed
                        else -> null
                    }
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaltalkNameplate(
                            name = profile.effectiveNickname,
                            authorityTier = effectiveAuthority,
                            staffTitle = effectiveTitle,
                            role = if (effectiveAuthority == "owner") "owner" else "listener",
                            crownLevel = profile.crownLevel,
                            nameColor = profile.nameColor,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (banRecord != null) {
                            RolePill("BANNED", CoralPulse, Color.White)
                        }
                    }
                    Text(
                        text = "@${profile.handle} · ${profile.coinBalance} coins · Crown Lv.${profile.crownLevel} (${profile.crownPoints} pts)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (staffRole != null) {
                        val perms = buildList {
                            if (staffRole.canMintShortNicks) add("Rare 1-3 Nicks")
                            if (staffRole.canCloseRooms) add("Close Rooms")
                            if (staffRole.canBanUsers) add("Ban Users")
                            if (staffRole.canManageReports) add("Reports")
                        }.joinToString(" · ").ifEmpty { "Basic Staff" }
                        Text(
                            text = "RED Management · $perms",
                            style = MaterialTheme.typography.labelSmall,
                            color = PaltalkAdminRed
                        )
                    }
                    if (banRecord != null) {
                        Text(
                            text = "Ban reason: ${banRecord.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralPulse
                        )
                    }
                }
            }

            // Action row 1: Rare 1-3 Nickname + Grant Coins (available even for Owner self-nick!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAssignRareNick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = OwnerRoyalGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rare 1-3 Nick")
                }
                OutlinedButton(
                    onClick = onGrantCoins,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = StageAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+5,000 Coins")
                }
            }

            if (!isSelfOwner) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onManageStaff,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = PaltalkAdminRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (staffRole == null) "Appoint Red Admin" else "Edit Red Title")
                    }
                    if (staffRole != null) {
                        OutlinedButton(
                            onClick = onRevokeStaff,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Revoke")
                        }
                    }
                    if (banRecord != null) {
                        Button(
                            onClick = onUnbanClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveEmerald,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Unban")
                        }
                    } else {
                        Button(
                            onClick = onBanClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralPulse,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ban")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NicknameRegistryRow(claim: NicknameClaim) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (claim.isRareShort) OwnerRoyalBg.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (claim.isRareShort) OwnerRoyalGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = claim.nickname,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (claim.isRareShort) OwnerRoyalGold else MaterialTheme.colorScheme.onSurface
                    )
                    if (claim.isRareShort) {
                        RolePill("RARE ${claim.nickname.length}-CHAR", OwnerRoyalGold, Color.Black)
                    }
                }
                Text(
                    text = if (claim.ownerUid.isBlank()) "Reserved in Management Vault"
                    else "Assigned UID: ${claim.ownerUid.take(10)}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatShortTime(claim.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OwnerRoomControlCard(
    room: ChatRoom,
    onEnter: () -> Unit,
    onToggleFeature: () -> Unit,
    onToggleLive: () -> Unit,
    onDelete: () -> Unit
) {
    val isLive = room.roomStatus == "live"
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RolePill(
                            text = if (isLive) "LIVE" else "ENDED",
                            bg = if (isLive) CoralPulse else Color.Gray,
                            fg = Color.White
                        )
                        if (room.featured) {
                            RolePill("FEATURED", StageAmber, Color.Black)
                        }
                        if (room.visibility == "private") {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Private room",
                                tint = StageAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Host: ${room.hostName} · ${room.category} · ${room.memberCount} online",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleFeature) {
                    Icon(
                        imageVector = if (room.featured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Feature room",
                        tint = StageAmber
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEnter,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inspect")
                }
                OutlinedButton(
                    onClick = onToggleLive,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isLive) Icons.Rounded.StopCircle else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isLive) CoralPulse else LiveEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isLive) "Close" else "Reopen")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete room",
                        tint = CoralPulse
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerReportCard(
    report: SafetyReport,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RolePill(
                        text = report.status.uppercase(),
                        bg = when (report.status) {
                            "open" -> CoralPulse
                            "resolved" -> LiveEmerald
                            else -> Color.Gray
                        },
                        fg = Color.White
                    )
                    RolePill(report.targetType.uppercase(), ElectricCyan, Color.Black)
                }
                Text(
                    text = formatShortTime(report.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = report.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Target ID: ${report.targetId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (report.status == "open") {
                    Button(
                        onClick = onResolve,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Resolve")
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Dismiss")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete report", tint = CoralPulse)
                }
            }
        }
    }
}

@Composable
private fun RolePill(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun AssignStaffRoleDialog(
    profile: PublicProfile,
    existingRole: StaffRole?,
    onDismiss: () -> Unit,
    onConfirm: (
        role: String,
        jobTitle: String,
        canMintShortNicks: Boolean,
        closeRooms: Boolean,
        banUsers: Boolean,
        manageReports: Boolean
    ) -> Unit
) {
    var role by remember(existingRole) { mutableStateOf(existingRole?.role ?: "admin") }
    var jobTitle by remember(existingRole) {
        mutableStateOf(existingRole?.jobTitle?.ifBlank { "HEAD ADMIN" } ?: "HEAD ADMIN")
    }
    var canMintShortNicks by remember(existingRole) { mutableStateOf(existingRole?.canMintShortNicks ?: true) }
    var closeRooms by remember(existingRole) { mutableStateOf(existingRole?.canCloseRooms ?: true) }
    var banUsers by remember(existingRole) { mutableStateOf(existingRole?.canBanUsers ?: true) }
    var manageReports by remember(existingRole) { mutableStateOf(existingRole?.canManageReports ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Appoint Paltalk Red Management") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "All Management accounts appear in Paltalk RED with their exact Job Title right next to their name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Live Preview in Paltalk Red
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PaltalkAdminRedBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PaltalkAdminRed, RoundedCornerShape(12.dp))
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        PaltalkNameplate(
                            name = profile.effectiveNickname,
                            authorityTier = "admin",
                            staffTitle = jobTitle.trim().ifBlank { "ADMIN" },
                            role = "admin",
                            crownLevel = profile.crownLevel
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == "admin",
                        onClick = { role = "admin" },
                        label = { Text("Admin") }
                    )
                    FilterChip(
                        selected = role == "moderator",
                        onClick = { role = "moderator" },
                        label = { Text("Moderator") }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AdminJobTitles.presets) { preset ->
                        FilterChip(
                            selected = jobTitle.equals(preset, ignoreCase = true),
                            onClick = { jobTitle = preset },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PaltalkAdminRed,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = jobTitle,
                    onValueChange = { if (it.length <= 24) jobTitle = it.uppercase() },
                    label = { Text("Job Title Tag (next to red name)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ToggleControlRow("Mint Rare 1-3 Letter Nicks", "Can create 1, 2 & 3-char English nicks", canMintShortNicks) { canMintShortNicks = it }
                ToggleControlRow("Close Live Rooms", "Can force-end disruptive rooms", closeRooms) { closeRooms = it }
                ToggleControlRow("Ban Accounts", "Can suspend non-staff users", banUsers) { banUsers = it }
                ToggleControlRow("Manage Reports", "Can review & resolve safety reports", manageReports) { manageReports = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        role,
                        jobTitle.trim().ifBlank { "ADMIN" },
                        canMintShortNicks,
                        closeRooms,
                        banUsers,
                        manageReports
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PaltalkAdminRed, contentColor = Color.White)
            ) {
                Text("Appoint Red Staff")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MintRareNicknameDialog(
    targetProfile: PublicProfile?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nickInput by remember { mutableStateOf("") }
    val error = remember(nickInput) {
        if (nickInput.isEmpty()) null else NicknameValidator.validateMessage(nickInput, allowShortRare = true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (targetProfile != null) "Assign Rare Nick to ${targetProfile.effectiveNickname}"
                else "Mint Rare 1–3 Letter Nickname"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Owner & Management can create exclusive 1-, 2-, or 3-letter English nicknames (e.g. K, DJ, VIP) unavailable to normal members.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nickInput,
                    onValueChange = { if (it.length <= 20) nickInput = it },
                    label = { Text("English Nickname (1–20 chars)") },
                    placeholder = { Text("e.g. K, DJ, VIP") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralPulse
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nickInput.trim()) },
                enabled = nickInput.isNotBlank() && error == null,
                colors = ButtonDefaults.buttonColors(containerColor = OwnerRoyalGold, contentColor = Color.Black)
            ) {
                Text("Mint & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BanUserDialog(
    profile: PublicProfile,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("Violation of community guidelines") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Globally Ban ${profile.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Banned accounts are immediately blocked from creating rooms, joining stages, and sending messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 200) reason = it },
                    label = { Text("Suspension Reason") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim().ifBlank { "Community policy violation" }) },
                colors = ButtonDefaults.buttonColors(containerColor = CoralPulse, contentColor = Color.White)
            ) {
                Text("Confirm Ban")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
