package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AdminJobTitles
import com.example.data.FlairPresets
import com.example.data.LocalAppStrings
import com.example.data.NameDyeColor
import com.example.data.NicknameValidator
import com.example.data.RoomParticipant
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.NameDyeBlueLight
import com.example.ui.theme.NameDyeGreenLight
import com.example.ui.theme.NameDyePinkLight
import com.example.ui.theme.NameDyePurpleLight
import com.example.ui.theme.NameDyeTealLight
import com.example.ui.theme.OwnerGoldDeep
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkAdminRedBg
import com.example.ui.theme.PaltalkBlue
import com.example.ui.theme.PaltalkChatBlack
import com.example.ui.theme.PaltalkChatWhite
import com.example.ui.theme.PaltalkRoomRosterBg
import com.example.ui.theme.PaltalkRoomRosterDivider

private enum class ContextMenuGroup {
    CROWN,
    COLOR,
    POINTS,
    FLAIR,
    ROOM_MIC,
    ADMIN_ACCOUNT,
    SOCIAL
}

/**
 * Ultra-Simple, NO-IMAGE Classic Paltalk Right-Click Context Menu inside Live Rooms.
 * Hovering or gliding the mouse/pointer over any group row instantly opens it — no click needed.
 */
@Composable
fun OwnerUserContextMenuSheet(
    target: RoomParticipant,
    isTargetSelf: Boolean,
    onDismiss: () -> Unit,
    onSendGift: () -> Unit,
    onAwardCrownLevel: (Long) -> Unit,
    onSetNameColor: (NameDyeColor) -> Unit = {},
    onSetFlair: (String) -> Unit = {},
    onSendPoints: (Long) -> Unit = {},
    onSendCustomPoints: () -> Unit = {},
    onGrantCoins: () -> Unit,
    onAssignRareNick: () -> Unit,
    onAppointRedAdmin: () -> Unit,
    onRevokeRedAdmin: () -> Unit,
    onToggleStage: () -> Unit,
    onToggleMute: () -> Unit,
    onKickFromRoom: () -> Unit,
    onGlobalBan: () -> Unit,
    onWhisper: () -> Unit,
    onAddPal: () -> Unit,
    onChangeMyPhoto: (() -> Unit)? = null,
    onClearMyPhoto: (() -> Unit)? = null,
    onSetRestriction: ((Boolean, Boolean, Boolean) -> Unit)? = null,
    onBounce: (() -> Unit)? = null,
    onSetRoomRank: ((String) -> Unit)? = null,
    onLowerAllHands: (() -> Unit)? = null
) {
    PaltalkSimpleContextMenuDialog(
        displayName = target.displayName,
        authorityTier = target.authorityTier,
        role = target.role,
        crownLevel = target.crownLevel,
        nameColor = target.nameColor,
        flair = target.flair,
        hasPhoto = !target.photoUrl.isNullOrBlank(),
        isViewerOwner = true,
        isTargetSelf = isTargetSelf,
        isInsideRoom = true,
        isOnStage = target.onStage,
        isMicActive = target.micActive,
        isAlreadyPal = false,
        onDismiss = onDismiss,
        onAwardCrownLevel = onAwardCrownLevel,
        onSetNameColor = onSetNameColor,
        onSetFlair = onSetFlair,
        onSendPoints = onSendPoints,
        onSendCustomPoints = onSendCustomPoints,
        onSendGift = onSendGift,
        onGrantCoins = onGrantCoins,
        onAssignRareNick = onAssignRareNick,
        onAppointRedAdmin = onAppointRedAdmin,
        onRevokeRedAdmin = onRevokeRedAdmin,
        onToggleStage = onToggleStage,
        onToggleMute = onToggleMute,
        onKickFromRoom = onKickFromRoom,
        onGlobalBan = onGlobalBan,
        onWhisper = onWhisper,
        onAddPal = onAddPal,
        onRemovePal = null,
        onBlockUser = null,
        onChangeMyPhoto = onChangeMyPhoto,
        onClearMyPhoto = onClearMyPhoto,
        targetRoomRank = target.roomRank,
        restrictVoice = target.restrictVoice,
        restrictVideo = target.restrictVideo,
        restrictText = target.restrictText,
        onSetRestriction = onSetRestriction,
        onBounce = onBounce,
        onSetRoomRank = onSetRoomRank,
        onLowerAllHands = onLowerAllHands
    )
}

/**
 * Ultra-Simple, NO-IMAGE Classic Paltalk Right-Click Context Menu for Friends / Pals lists
 * OUTSIDE rooms (Home Messenger Friends list & Pals tab).
 */
@Composable
fun PalGroupedContextMenuDialog(
    displayName: String,
    photoUrl: String?,
    authorityTier: String,
    staffTitle: String,
    crownLevel: Long,
    nameColor: String,
    flair: String,
    isViewerOwner: Boolean,
    isAlreadyPal: Boolean = true,
    onDismiss: () -> Unit,
    onWhisper: () -> Unit,
    onAddPal: (() -> Unit)? = null,
    onRemovePal: (() -> Unit)? = null,
    onBlockUser: (() -> Unit)? = null,
    onAwardCrownLevel: ((Long) -> Unit)? = null,
    onSetNameColor: ((NameDyeColor) -> Unit)? = null,
    onSetFlair: ((String) -> Unit)? = null,
    onSendPoints: ((Long) -> Unit)? = null,
    onSendCustomPoints: (() -> Unit)? = null,
    onGrantCoins: (() -> Unit)? = null,
    onAssignRareNick: (() -> Unit)? = null,
    onAppointRedAdmin: (() -> Unit)? = null,
    onRevokeRedAdmin: (() -> Unit)? = null,
    onGlobalBan: (() -> Unit)? = null
) {
    PaltalkSimpleContextMenuDialog(
        displayName = displayName,
        authorityTier = authorityTier,
        role = if (authorityTier == "owner") "owner" else if (authorityTier == "admin") "admin" else "listener",
        crownLevel = crownLevel,
        nameColor = nameColor,
        flair = flair,
        hasPhoto = !photoUrl.isNullOrBlank(),
        isViewerOwner = isViewerOwner,
        isTargetSelf = false,
        isInsideRoom = false,
        isOnStage = false,
        isMicActive = false,
        isAlreadyPal = isAlreadyPal,
        onDismiss = onDismiss,
        onAwardCrownLevel = onAwardCrownLevel,
        onSetNameColor = onSetNameColor,
        onSetFlair = onSetFlair,
        onSendPoints = onSendPoints,
        onSendCustomPoints = onSendCustomPoints,
        onSendGift = null,
        onGrantCoins = onGrantCoins,
        onAssignRareNick = onAssignRareNick,
        onAppointRedAdmin = onAppointRedAdmin,
        onRevokeRedAdmin = onRevokeRedAdmin,
        onToggleStage = null,
        onToggleMute = null,
        onKickFromRoom = null,
        onGlobalBan = onGlobalBan,
        onWhisper = onWhisper,
        onAddPal = onAddPal,
        onRemovePal = onRemovePal,
        onBlockUser = onBlockUser,
        onChangeMyPhoto = null,
        onClearMyPhoto = null
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaltalkSimpleContextMenuDialog(
    displayName: String,
    authorityTier: String,
    role: String,
    crownLevel: Long,
    nameColor: String,
    flair: String,
    hasPhoto: Boolean,
    isViewerOwner: Boolean,
    isTargetSelf: Boolean,
    isInsideRoom: Boolean,
    isOnStage: Boolean,
    isMicActive: Boolean,
    isAlreadyPal: Boolean,
    onDismiss: () -> Unit,
    onAwardCrownLevel: ((Long) -> Unit)?,
    onSetNameColor: ((NameDyeColor) -> Unit)?,
    onSetFlair: ((String) -> Unit)?,
    onSendPoints: ((Long) -> Unit)?,
    onSendCustomPoints: (() -> Unit)?,
    onSendGift: (() -> Unit)?,
    onGrantCoins: (() -> Unit)?,
    onAssignRareNick: (() -> Unit)?,
    onAppointRedAdmin: (() -> Unit)?,
    onRevokeRedAdmin: (() -> Unit)?,
    onToggleStage: (() -> Unit)?,
    onToggleMute: (() -> Unit)?,
    onKickFromRoom: (() -> Unit)?,
    onGlobalBan: (() -> Unit)?,
    onWhisper: (() -> Unit)?,
    onAddPal: (() -> Unit)?,
    onRemovePal: (() -> Unit)?,
    onBlockUser: (() -> Unit)?,
    onChangeMyPhoto: (() -> Unit)?,
    onClearMyPhoto: (() -> Unit)?,
    targetRoomRank: String = "",
    restrictVoice: Boolean = false,
    restrictVideo: Boolean = false,
    restrictText: Boolean = false,
    onSetRestriction: ((Boolean, Boolean, Boolean) -> Unit)? = null,
    onBounce: (() -> Unit)? = null,
    onSetRoomRank: ((String) -> Unit)? = null,
    onLowerAllHands: (() -> Unit)? = null
) {
    val isArabic = LocalAppStrings.current.isArabic
    val isTargetAdmin = authorityTier == "admin"

    var expandedGroup by remember {
        mutableStateOf<ContextMenuGroup?>(if (!isViewerOwner) ContextMenuGroup.SOCIAL else null)
    }

    // Track exact vertical Y bands of every category header so mouse hover OR pointer glide opens instantly!
    val headerYBounds = remember { mutableStateMapOf<ContextMenuGroup, Pair<Float, Float>>() }

    val openGroup: (ContextMenuGroup) -> Unit = { group ->
        if (expandedGroup != group) {
            expandedGroup = group
        }
    }

    val toggleGroup: (ContextMenuGroup) -> Unit = { group ->
        expandedGroup = if (expandedGroup == group) null else group
    }

    val quickEnter = expandVertically(animationSpec = tween(90)) + fadeIn(animationSpec = tween(75))
    val quickExit = shrinkVertically(animationSpec = tween(75)) + fadeOut(animationSpec = tween(60))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = PaltalkChatWhite,
            shadowElevation = 8.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 236.dp, max = 286.dp)
                .border(1.dp, Color(0xFFB4C3D4), RoundedCornerShape(6.dp))
                .testTag("paltalk_grouped_context_menu")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        // Catches ALL mouse hover moves AND pointer glides across the menu container!
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Move || event.type == PointerEventType.Enter) {
                                    val y = event.changes.firstOrNull()?.position?.y ?: continue
                                    val hit = headerYBounds.entries.firstOrNull { (_, range) ->
                                        y in range.first..range.second
                                    }?.key
                                    if (hit != null && expandedGroup != hit) {
                                        expandedGroup = hit
                                    }
                                }
                            }
                        }
                    }
            ) {
                // Ultra-Simple Text-Only Header Bar (NO AVATAR / NO IMAGES)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEDF2F7))
                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTargetSelf) "$displayName (${if (isArabic) "أنت" else "You"})" else displayName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        ),
                        color = Color(0xFF1A2A3A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onDismiss)
                            .testTag("owner_ctx_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF5A6B7D),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFCFD9E4), thickness = 0.8.dp)

                // GROUP 1: GOLD CROWN
                if (isViewerOwner && onAwardCrownLevel != null) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "التاج الذهبي" else "Gold Crown",
                        expanded = expandedGroup == ContextMenuGroup.CROWN,
                        testTag = "ctx_group_crown",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.CROWN] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.CROWN) },
                        onClick = { toggleGroup(ContextMenuGroup.CROWN) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.CROWN,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(1L, 2L, 3L, 4L, 5L, 0L).forEach { lvl ->
                                val isCurrent = crownLevel == lvl
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isCurrent) OwnerRoyalGold.copy(alpha = 0.28f) else PaltalkChatWhite)
                                        .border(
                                            width = if (isCurrent) 1.3.dp else 0.7.dp,
                                            color = if (isCurrent) OwnerGoldDeep else Color(0xFFD0D8E2),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable { onAwardCrownLevel(lvl) }
                                        .padding(vertical = 6.dp)
                                        .testTag("owner_award_crown_$lvl"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (lvl > 0L) "$lvl" else "✕",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        ),
                                        color = if (lvl > 0L) OwnerGoldDeep else Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = LightOutlineVariant, thickness = 0.5.dp)
                }

                // GROUP 2: NICKNAME COLOR
                if (isViewerOwner && onSetNameColor != null) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "لون الاسم" else "Nickname Color",
                        expanded = expandedGroup == ContextMenuGroup.COLOR,
                        testTag = "ctx_group_color",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.COLOR] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.COLOR) },
                        onClick = { toggleGroup(ContextMenuGroup.COLOR) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.COLOR,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        val dyeChoices = listOf(
                            Triple(NameDyeColor.BLUE, NameDyeBlueLight, if (isArabic) "أزرق" else "Blue"),
                            Triple(NameDyeColor.GREEN, NameDyeGreenLight, if (isArabic) "أخضر" else "Green"),
                            Triple(NameDyeColor.PURPLE, NameDyePurpleLight, if (isArabic) "موف" else "Purple"),
                            Triple(NameDyeColor.TEAL, NameDyeTealLight, if (isArabic) "تركواز" else "Teal"),
                            Triple(NameDyeColor.PINK, NameDyePinkLight, if (isArabic) "وردي" else "Pink"),
                            Triple(NameDyeColor.NONE, Color(0xFF475569), if (isArabic) "عادي" else "Default")
                        )
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            dyeChoices.forEach { (dye, col, label) ->
                                val isSelected = nameColor.equals(dye.key, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isSelected) col.copy(alpha = 0.18f) else PaltalkChatWhite)
                                        .border(
                                            width = if (isSelected) 1.3.dp else 0.7.dp,
                                            color = if (isSelected) col else Color(0xFFD0D8E2),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable { onSetNameColor(dye) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("owner_dye_color_${dye.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (dye != NameDyeColor.NONE) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = col
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = LightOutlineVariant, thickness = 0.5.dp)
                }

                // GROUP 3: SEND POINTS & COINS (NEW! Owner sends Crown Points or Coins directly)
                if (isViewerOwner && (onSendPoints != null || onGrantCoins != null)) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "إرسال نقاط / كوينز" else "Send Points & Coins",
                        expanded = expandedGroup == ContextMenuGroup.POINTS,
                        testTag = "ctx_group_points",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.POINTS] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.POINTS) },
                        onClick = { toggleGroup(ContextMenuGroup.POINTS) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.POINTS,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (onSendPoints != null) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    listOf(100L, 500L, 2_000L, 10_000L).forEach { pts ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(PaltalkChatWhite)
                                                .border(0.8.dp, OwnerGoldDeep.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                                .clickable { onSendPoints(pts) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                                .testTag("owner_send_points_$pts")
                                        ) {
                                            Text(
                                                text = if (isArabic) "+$pts نقطة" else "+$pts pts",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = OwnerGoldDeep
                                            )
                                        }
                                    }
                                }
                                if (onSendCustomPoints != null) {
                                    SimpleSubMenuItem(
                                        label = if (isArabic) "إرسال عدد نقاط مخصص..." else "Send Custom Points…",
                                        textColor = PaltalkBlue,
                                        testTag = "owner_send_custom_points",
                                        onClick = onSendCustomPoints
                                    )
                                }
                            }
                            if (onGrantCoins != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "شحن +5,000 كوينز" else "Grant +5,000 Coins",
                                    textColor = OwnerGoldDeep,
                                    testTag = "owner_ctx_grant_coins",
                                    onClick = onGrantCoins
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = LightOutlineVariant, thickness = 0.5.dp)
                }

                // GROUP 4: FLAIR
                if (isViewerOwner && onSetFlair != null) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "الشارة" else "Flair",
                        expanded = expandedGroup == ContextMenuGroup.FLAIR,
                        testTag = "ctx_group_flair",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.FLAIR] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.FLAIR) },
                        onClick = { toggleGroup(ContextMenuGroup.FLAIR) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.FLAIR,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            FlairPresets.badges.forEach { (symbol, label) ->
                                val isSelected = flair == symbol
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isSelected) PaltalkBlue.copy(alpha = 0.16f) else PaltalkChatWhite)
                                        .border(
                                            width = if (isSelected) 1.2.dp else 0.7.dp,
                                            color = if (isSelected) PaltalkBlue else Color(0xFFD0D8E2),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable { onSetFlair(symbol) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("owner_flair_${label.lowercase()}")
                                ) {
                                    Text(
                                        text = if (symbol.isBlank()) (if (isArabic) "بدون" else "None") else symbol,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PaltalkChatBlack
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = LightOutlineVariant, thickness = 0.5.dp)
                }

                // GROUP 5: ROOM & MIC
                if (isInsideRoom && isViewerOwner && !isTargetSelf) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "المايك والغرفة" else "Room & Mic",
                        expanded = expandedGroup == ContextMenuGroup.ROOM_MIC,
                        testTag = "ctx_group_room_mic",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.ROOM_MIC] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.ROOM_MIC) },
                        onClick = { toggleGroup(ContextMenuGroup.ROOM_MIC) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.ROOM_MIC,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                        ) {
                            if (onToggleStage != null) {
                                SimpleSubMenuItem(
                                    label = when {
                                        isOnStage && isArabic -> "إنزال من المايك"
                                        isOnStage -> "Step Down from Mic"
                                        isArabic -> "إعطاء مايك"
                                        else -> "Give Mic"
                                    },
                                    testTag = "owner_ctx_toggle_stage",
                                    onClick = onToggleStage
                                )
                            }
                            if (isOnStage && onToggleMute != null) {
                                SimpleSubMenuItem(
                                    label = when {
                                        isMicActive && isArabic -> "كتم المايك"
                                        isMicActive -> "Mute Mic"
                                        isArabic -> "فك الكتم"
                                        else -> "Unmute Mic"
                                    },
                                    testTag = "owner_ctx_toggle_mute",
                                    onClick = onToggleMute
                                )
                            }
                            if (onKickFromRoom != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "طرد من الغرفة" else "Kick from Room",
                                    textColor = CoralPulse,
                                    testTag = "owner_ctx_kick",
                                    onClick = onKickFromRoom
                                )
                            }
                            if (onBounce != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "طرد 24 ساعة (Bounce)" else "Bounce (24h)",
                                    textColor = CoralPulse,
                                    testTag = "owner_ctx_bounce",
                                    onClick = onBounce
                                )
                            }
                            if (onSetRestriction != null) {
                                SimpleSubMenuItem(
                                    label = when {
                                        restrictVoice && isArabic -> "السماح بالصوت"
                                        restrictVoice -> "Allow Voice"
                                        isArabic -> "نقطة حمراء: منع الصوت"
                                        else -> "Red Dot: Block Voice"
                                    },
                                    testTag = "owner_ctx_reddot_voice",
                                    onClick = { onSetRestriction(!restrictVoice, restrictVideo, restrictText) }
                                )
                                SimpleSubMenuItem(
                                    label = when {
                                        restrictVideo && isArabic -> "السماح بالفيديو"
                                        restrictVideo -> "Allow Video"
                                        isArabic -> "نقطة حمراء: منع الفيديو"
                                        else -> "Red Dot: Block Video"
                                    },
                                    testTag = "owner_ctx_reddot_video",
                                    onClick = { onSetRestriction(restrictVoice, !restrictVideo, restrictText) }
                                )
                                SimpleSubMenuItem(
                                    label = when {
                                        restrictText && isArabic -> "السماح بالكتابة"
                                        restrictText -> "Allow Text"
                                        isArabic -> "نقطة حمراء: منع الكتابة"
                                        else -> "Red Dot: Block Text"
                                    },
                                    testTag = "owner_ctx_reddot_text",
                                    onClick = { onSetRestriction(restrictVoice, restrictVideo, !restrictText) }
                                )
                            }
                            if (onSetRoomRank != null) {
                                SimpleSubMenuItem(
                                    label = when {
                                        targetRoomRank == "admin" && isArabic -> "إزالة مشرف الغرفة"
                                        targetRoomRank == "admin" -> "Remove Room Admin"
                                        isArabic -> "تعيين مشرف للغرفة (A)"
                                        else -> "Make Room Admin (A)"
                                    },
                                    testTag = "owner_ctx_room_admin",
                                    onClick = { onSetRoomRank(if (targetRoomRank == "admin") "" else "admin") }
                                )
                                SimpleSubMenuItem(
                                    label = when {
                                        targetRoomRank == "superAdmin" && isArabic -> "إزالة المشرف العام"
                                        targetRoomRank == "superAdmin" -> "Remove Super Admin"
                                        isArabic -> "تعيين مشرف عام (SA)"
                                        else -> "Make Super Admin (SA)"
                                    },
                                    testTag = "owner_ctx_room_super_admin",
                                    onClick = { onSetRoomRank(if (targetRoomRank == "superAdmin") "" else "superAdmin") }
                                )
                            }
                            if (onLowerAllHands != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "إنزال كل الأيادي" else "Lower All Hands",
                                    testTag = "owner_ctx_lower_hands",
                                    onClick = onLowerAllHands
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = LightOutlineVariant, thickness = 0.5.dp)
                }

                // GROUP 6: ADMIN & ACCOUNT
                if (isViewerOwner) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "الإدارة والحساب" else "Admin & Account",
                        expanded = expandedGroup == ContextMenuGroup.ADMIN_ACCOUNT,
                        testTag = "ctx_group_admin",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.ADMIN_ACCOUNT] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.ADMIN_ACCOUNT) },
                        onClick = { toggleGroup(ContextMenuGroup.ADMIN_ACCOUNT) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.ADMIN_ACCOUNT,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                        ) {
                            if (!isTargetSelf && onAppointRedAdmin != null) {
                                SimpleSubMenuItem(
                                    label = when {
                                        isTargetAdmin && isArabic -> "تعديل الإدارة الحمراء"
                                        isTargetAdmin -> "Edit Red Admin"
                                        isArabic -> "ترقية للإدارة الحمراء"
                                        else -> "Appoint Red Admin"
                                    },
                                    textColor = PaltalkAdminRed,
                                    testTag = "owner_ctx_appoint_admin",
                                    onClick = onAppointRedAdmin
                                )
                            }
                            if (!isTargetSelf && isTargetAdmin && onRevokeRedAdmin != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "سحب الإدارة الحمراء" else "Revoke Red Admin",
                                    textColor = CoralPulse,
                                    testTag = "owner_ctx_revoke_admin",
                                    onClick = onRevokeRedAdmin
                                )
                            }
                            if (onAssignRareNick != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "تعيين نيك نادر (1-3)" else "Assign Rare Nick (1-3)",
                                    testTag = "owner_ctx_rare_nick",
                                    onClick = onAssignRareNick
                                )
                            }
                            if (isTargetSelf && onChangeMyPhoto != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "تغيير صورتي" else "Change My Photo",
                                    testTag = "owner_ctx_change_photo",
                                    onClick = onChangeMyPhoto
                                )
                                if (hasPhoto && onClearMyPhoto != null) {
                                    SimpleSubMenuItem(
                                        label = if (isArabic) "إزالة الصورة" else "Remove Photo",
                                        testTag = "owner_ctx_clear_photo",
                                        onClick = onClearMyPhoto
                                    )
                                }
                            }
                            if (!isTargetSelf && onGlobalBan != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "حظر نهائي (Ban)" else "Global Ban",
                                    textColor = PaltalkAdminRed,
                                    testTag = "owner_ctx_global_ban",
                                    onClick = onGlobalBan
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = LightOutlineVariant, thickness = 0.5.dp)
                }

                // GROUP 7: CHAT & SOCIAL
                val hasSocialItems = onSendGift != null || (!isTargetSelf && (onWhisper != null || onAddPal != null || onRemovePal != null || onBlockUser != null))
                if (hasSocialItems) {
                    SimpleMenuCategoryRow(
                        title = if (isArabic) "التواصل" else "Chat & Social",
                        expanded = expandedGroup == ContextMenuGroup.SOCIAL,
                        testTag = "ctx_group_social",
                        onBoundsChanged = { top, bottom -> headerYBounds[ContextMenuGroup.SOCIAL] = top to bottom },
                        onHover = { openGroup(ContextMenuGroup.SOCIAL) },
                        onClick = { toggleGroup(ContextMenuGroup.SOCIAL) }
                    )
                    AnimatedVisibility(
                        visible = expandedGroup == ContextMenuGroup.SOCIAL,
                        enter = quickEnter,
                        exit = quickExit
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F9FC))
                        ) {
                            if (onSendGift != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "إرسال هدية" else "Send Gift",
                                    textColor = OwnerGoldDeep,
                                    testTag = "owner_ctx_send_gift",
                                    onClick = onSendGift
                                )
                            }
                            if (!isTargetSelf && onWhisper != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "محادثة خاصة / همس" else "Private Whisper",
                                    textColor = PaltalkBlue,
                                    testTag = "owner_ctx_whisper",
                                    onClick = onWhisper
                                )
                            }
                            if (!isTargetSelf && !isAlreadyPal && onAddPal != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "إضافة للأصدقاء" else "Add to Pals",
                                    testTag = "owner_ctx_add_pal",
                                    onClick = onAddPal
                                )
                            }
                            if (!isTargetSelf && isAlreadyPal && onRemovePal != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "إزالة من الأصدقاء" else "Remove Pal",
                                    testTag = "ctx_remove_pal",
                                    onClick = onRemovePal
                                )
                            }
                            if (!isTargetSelf && !isViewerOwner && onBlockUser != null) {
                                SimpleSubMenuItem(
                                    label = if (isArabic) "حظر المستخدم" else "Block User",
                                    textColor = CoralPulse,
                                    testTag = "ctx_block_user",
                                    onClick = onBlockUser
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
private fun SimpleMenuCategoryRow(
    title: String,
    expanded: Boolean,
    testTag: String,
    onBoundsChanged: (top: Float, bottom: Float) -> Unit,
    onHover: () -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    LaunchedEffect(isHovered) {
        if (isHovered) {
            onHover()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInParent()
                onBoundsChanged(bounds.top, bounds.bottom)
            }
            .background(if (expanded || isHovered) Color(0xFFE3F0FC) else PaltalkChatWhite)
            .hoverable(interactionSource = interactionSource)
            .pointerInput(testTag) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Enter || event.type == PointerEventType.Move) {
                            onHover()
                        }
                    }
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (expanded || isHovered) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = if (expanded || isHovered) PaltalkBlue else PaltalkChatBlack,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (expanded || isHovered) PaltalkBlue else Color(0xFF7B8A9C),
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun SimpleSubMenuItem(
    label: String,
    testTag: String,
    textColor: Color = PaltalkChatBlack,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isHovered) Color(0xFFD9ECFC) else Color.Transparent)
            .hoverable(interactionSource = interactionSource)
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp
            ),
            color = textColor
        )
    }
}

@Composable
fun SendCustomPointsDialog(
    targetName: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val isArabic = LocalAppStrings.current.isArabic
    var pointsInput by remember { mutableStateOf("1000") }
    val parsed = pointsInput.trim().toLongOrNull()
    val valid = parsed != null && parsed in 1L..5_000_000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "إرسال نقاط إلى $targetName" else "Send Points to $targetName",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) "أدخل عدد النقاط لإضافتها مباشرة إلى حساب العضو وترقية تاجه تلقائياً."
                    else "Enter the number of points to add directly to this user's profile and upgrade their crown automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF526377)
                )
                OutlinedTextField(
                    value = pointsInput,
                    onValueChange = { next ->
                        if (next.length <= 7 && next.all { it.isDigit() }) {
                            pointsInput = next
                        }
                    },
                    label = { Text(if (isArabic) "عدد النقاط" else "Points Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_points_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid && parsed != null) onConfirm(parsed) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = OwnerGoldDeep, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_custom_points_button")
            ) {
                Text(if (isArabic) "إرسال النقاط" else "Send Points")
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
fun RoomAppointRedAdminDialog(
    target: RoomParticipant,
    onDismiss: () -> Unit,
    onConfirm: (
        role: String,
        jobTitle: String,
        canMintShortNicks: Boolean,
        canCloseRooms: Boolean,
        canBanUsers: Boolean,
        canManageReports: Boolean
    ) -> Unit
) {
    var role by remember { mutableStateOf("admin") }
    var jobTitle by remember(target) {
        mutableStateOf(target.staffTitle.ifBlank { "HEAD ADMIN" })
    }
    var canMintShortNicks by remember { mutableStateOf(true) }
    var canCloseRooms by remember { mutableStateOf(true) }
    var canBanUsers by remember { mutableStateOf(true) }
    var canManageReports by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Appoint Paltalk RED Management") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PaltalkAdminRedBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PaltalkAdminRed, RoundedCornerShape(12.dp))
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        PaltalkNameplate(
                            name = target.displayName,
                            authorityTier = "admin",
                            staffTitle = jobTitle.trim().ifBlank { "ADMIN" },
                            role = "admin",
                            crownLevel = target.crownLevel
                        )
                    }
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
                    label = { Text("Job Title next to RED name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mint/Assign 1–3 Letter Nicks", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = canMintShortNicks, onCheckedChange = { canMintShortNicks = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Close Live Rooms", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = canCloseRooms, onCheckedChange = { canCloseRooms = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Global Ban Users", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = canBanUsers, onCheckedChange = { canBanUsers = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Manage Safety Reports", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = canManageReports, onCheckedChange = { canManageReports = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(role, jobTitle, canMintShortNicks, canCloseRooms, canBanUsers, canManageReports)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PaltalkAdminRed, contentColor = Color.White)
            ) {
                Text("Appoint RED Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RoomRareNicknameDialog(
    target: RoomParticipant,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nick by remember { mutableStateOf("") }
    val error = remember(nick) {
        if (nick.isBlank()) null else NicknameValidator.validateMessage(nick, allowShortRare = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Rare Nick to ${target.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Owner exclusive: assign a 1–3 letter English rare nickname (e.g., A, VIP, X9) or any custom English nickname.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = nick,
                    onValueChange = { if (it.length <= 20) nick = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' } },
                    label = { Text("Rare Nickname (e.g. X, VIP, K1)") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(text = error, style = MaterialTheme.typography.bodySmall, color = PaltalkAdminRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nick) },
                enabled = nick.isNotBlank() && error == null,
                colors = ButtonDefaults.buttonColors(containerColor = OwnerRoyalGold, contentColor = Color.Black)
            ) {
                Text("Assign Nickname")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RoomGlobalBanDialog(
    target: RoomParticipant,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("Violated room and community guidelines.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Global Ban ${target.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This immediately kicks ${target.displayName} from this room and blocks them across the platform.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 180) reason = it },
                    label = { Text("Ban Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = reason.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = PaltalkAdminRed, contentColor = Color.White)
            ) {
                Text("Confirm Global Ban")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
