package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LocalAppStrings
import com.example.data.RoomParticipant
import com.example.media.LocalCameraPreview
import com.example.ui.components.BespokeCrownEmblem
import com.example.ui.components.PaltalkNameplate
import com.example.ui.components.UserAvatar
import com.example.ui.components.crownColorForLevel
import com.example.ui.components.nameDyeColorFor
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkAdminRedBg
import com.example.ui.theme.PaltalkBlue
import com.example.ui.theme.PaltalkBlueBright
import com.example.ui.theme.PaltalkBlueDark
import com.example.ui.theme.PaltalkRoomRosterBg
import com.example.ui.theme.PaltalkRoomRosterDivider
import com.example.ui.theme.PaltalkRoomToolbarBg
import com.example.ui.theme.StageAmber

@Composable
fun LiveStageGrid(
    stageParticipants: List<RoomParticipant>,
    maxSeats: Int,
    currentUserId: String,
    useFrontCamera: Boolean,
    localMicAmplitude: Float,
    canHopOnStage: Boolean,
    onTakeEmptySeat: () -> Unit,
    onParticipantClick: (RoomParticipant) -> Unit,
    onParticipantRightClick: (RoomParticipant) -> Unit = onParticipantClick,
    modifier: Modifier = Modifier
) {
    val totalSlots = maxSeats.coerceIn(2, 8)
    val columns = when {
        totalSlots <= 4 -> 2
        totalSlots <= 6 -> 3
        else -> 4
    }
    val tileHeight = when (columns) {
        2 -> 100.dp
        3 -> 90.dp
        else -> 82.dp
    }
    val rows = (totalSlots + columns - 1) / columns

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (rowIdx in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (colIdx in 0 until columns) {
                    val slotIdx = rowIdx * columns + colIdx
                    if (slotIdx < totalSlots) {
                        val participant = stageParticipants.getOrNull(slotIdx)
                        if (participant != null) {
                            StageSeatTile(
                                participant = participant,
                                isLocalUser = participant.userId == currentUserId,
                                useFrontCamera = useFrontCamera,
                                localMicAmplitude = localMicAmplitude,
                                onClick = { onParticipantClick(participant) },
                                onRightClick = { onParticipantRightClick(participant) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(tileHeight)
                            )
                        } else {
                            EmptyStageSeatTile(
                                seatNumber = slotIdx + 1,
                                clickable = canHopOnStage,
                                onClick = onTakeEmptySeat,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(tileHeight)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StageSeatTile(
    participant: RoomParticipant,
    isLocalUser: Boolean,
    useFrontCamera: Boolean,
    localMicAmplitude: Float,
    onClick: () -> Unit,
    onRightClick: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    val isOwner = participant.authorityTier == "owner" || participant.role == "owner"
    val isAdmin = !isOwner && participant.authorityTier == "admin"
    val isHost = !isOwner && !isAdmin && participant.role == "host"

    val activeVoiceBoost = if (isLocalUser && participant.micActive) {
        (localMicAmplitude * 12f).dp
    } else if (participant.micActive) {
        4.dp
    } else {
        0.dp
    }
    val ringPadding by animateDpAsState(
        targetValue = activeVoiceBoost,
        animationSpec = spring(stiffness = 380f),
        label = "voice_ring"
    )

    val borderCol = when {
        isOwner -> OwnerRoyalGold
        isAdmin -> PaltalkAdminRed
        participant.micActive && isLocalUser && localMicAmplitude > 0.08f -> LiveEmerald
        participant.micActive -> ElectricCyan
        participant.crownLevel in 1L..5L -> crownColorForLevel(participant.crownLevel)
        isHost -> StageAmber.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val tileGradient = when {
        isOwner -> listOf(OwnerRoyalBg, Color(0xFF141000))
        isAdmin -> listOf(PaltalkAdminRedBg.copy(alpha = 0.7f), MaterialTheme.colorScheme.surfaceContainer)
        else -> listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainer)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(colors = tileGradient))
            .border(
                width = if (isOwner || participant.micActive) 2.dp else 1.2.dp,
                color = borderCol,
                shape = RoundedCornerShape(14.dp)
            )
            .pointerInput(participant.userId) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            onRightClick()
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onRightClick
            )
            .testTag("stage_tile_${participant.userId}")
    ) {
        if (isLocalUser && participant.camActive) {
            LocalCameraPreview(
                useFrontCamera = useFrontCamera,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                if (participant.micActive || isOwner) {
                    Box(
                        modifier = Modifier
                            .size(46.dp + ringPadding)
                            .clip(CircleShape)
                            .background(borderCol.copy(alpha = if (isOwner) 0.2f else 0.24f))
                    )
                }
                UserAvatar(
                    displayName = participant.displayName,
                    photoUrl = participant.photoUrl,
                    size = 44.dp,
                    borderColor = borderCol,
                    isOwner = isOwner
                )
            }
        }

        if (isOwner) {
            BespokeCrownEmblem(
                level = 5L,
                isOwner = true,
                size = 18.dp,
                animateShimmer = true,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            )
        }

        if (participant.camActive) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = CoralPulse,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .size(11.dp)
                )
            }
        }

        // Bottom Nameplate with Crown / Owner / Red Admin Job Title RIGHT NEXT TO THE NAME!
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(if (isOwner) Color(0xE8140F06) else Color(0xBA0B0F17))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PaltalkNameplate(
                name = participant.displayName,
                authorityTier = participant.authorityTier,
                staffTitle = participant.staffTitle,
                role = participant.role,
                crownLevel = participant.crownLevel,
                nameColor = participant.nameColor,
                flair = participant.flair,
                roomRank = participant.roomRank,
                redDot = participant.restrictVoice || participant.restrictVideo || participant.restrictText,
                compact = true,
                embedInContainer = false,
                onDarkSurface = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = if (participant.micActive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = null,
                tint = if (participant.micActive) LiveEmerald else Color(0xFF94A3B8),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun EmptyStageSeatTile(
    seatNumber: Int,
    clickable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF233247))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = clickable, onClick = onClick)
            .testTag("empty_stage_seat_$seatNumber"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2D415E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (clickable) PaltalkBlueBright else Color(0xFF94A3B8),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (clickable) "Seat $seatNumber" else "Open $seatNumber",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD6E2F0)
            )
        }
    }
}

/**
 * Classic Paltalk Always-Visible Room Users Roster Sidebar right inside the Live Room!
 * Shows every participant sorted: Royal Owner -> Red Paltalk Admins (with job titles) -> Host -> Speakers -> Crowned VIPs (Lv.5..1) -> Listeners.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PaltalkRoomRosterPanel(
    participants: List<RoomParticipant>,
    currentUserId: String,
    isPlatformOwner: Boolean = false,
    canModerate: Boolean = false,
    isHandRaised: Boolean = false,
    isOnStage: Boolean = false,
    onToggleRaiseHand: () -> Unit = {},
    onMemberClick: (RoomParticipant) -> Unit,
    onMemberRightClick: (RoomParticipant) -> Unit = onMemberClick,
    onPromoteQueueMember: (RoomParticipant) -> Unit = {},
    onMoveUpQueueMember: (RoomParticipant, List<RoomParticipant>) -> Unit = { _, _ -> },
    onDropQueueMember: (RoomParticipant) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val micQueue = remember(participants) {
        participants
            .filter { !it.onStage && it.handRaised }
            .sortedWith(
                compareBy<RoomParticipant> { if (it.micQueueOrder > 0L) it.micQueueOrder else Long.MAX_VALUE }
                    .thenBy { it.joinedAt?.seconds ?: Long.MAX_VALUE }
            )
    }

    Surface(
        color = PaltalkRoomRosterBg,
        modifier = modifier
            .fillMaxHeight()
            .border(
                width = 0.8.dp,
                color = PaltalkRoomRosterDivider
            )
            .testTag("paltalk_room_roster_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Dedicated Pinned "Raise Hand / Mic Queue" Section
            if (micQueue.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF4D6))
                        .padding(horizontal = 7.dp, vertical = 6.dp)
                        .testTag("mic_queue_section"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FrontHand,
                            contentDescription = null,
                            tint = PaltalkBlueDark,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "MIC QUEUE (${micQueue.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = PaltalkBlueDark
                        )
                    }
                    micQueue.forEachIndexed { idx, queued ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMemberClick(queued) }
                                .padding(vertical = 2.dp)
                                .testTag("mic_queue_user_${queued.userId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = StageAmber
                            )
                            PaltalkNameplate(
                                name = queued.displayName,
                                authorityTier = queued.authorityTier,
                                staffTitle = queued.staffTitle,
                                role = queued.role,
                                crownLevel = queued.crownLevel,
                                nameColor = queued.nameColor,
                                flair = queued.flair,
                                roomRank = queued.roomRank,
                                redDot = queued.restrictVoice || queued.restrictVideo || queued.restrictText,
                                compact = true,
                                onDarkSurface = false,
                                modifier = Modifier.weight(1f)
                            )
                            if (canModerate) {
                                if (idx > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(StageAmber.copy(alpha = 0.22f))
                                            .clickable { onMoveUpQueueMember(queued, micQueue) }
                                            .testTag("queue_move_up_${queued.userId}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move up in mic queue",
                                            tint = StageAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(LiveEmerald.copy(alpha = 0.22f))
                                        .clickable { onPromoteQueueMember(queued) }
                                        .testTag("queue_give_mic_${queued.userId}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Give mic to ${queued.displayName}",
                                        tint = LiveEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(CoralPulse.copy(alpha = 0.18f))
                                        .clickable { onDropQueueMember(queued) }
                                        .testTag("queue_drop_${queued.userId}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Lower hand for ${queued.displayName}",
                                        tint = CoralPulse,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = PaltalkRoomRosterDivider)
            }

            // Compact Classic Paltalk Roster Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE1E0D6))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = PaltalkBlueDark,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "USERS (${participants.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFF1F2D3D)
                    )
                }
                if (isPlatformOwner) {
                    Text(
                        text = "ضغطة مطولة أو كليك يمين للأونر",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = Color(0xFF8C5300)
                    )
                }
            }
            HorizontalDivider(color = PaltalkRoomRosterDivider)

            // Classic Warm Cream Vertical User List (Image 2)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)
            ) {
                items(participants, key = { "roster_${it.userId}" }) { member ->
                    RoomUserItem(
                        member = member,
                        onClick = { onMemberClick(member) },
                        onRightClick = { onMemberRightClick(member) }
                    )
                }
            }

            // Classic Bottom-Right "Raise Hand" Button (Image 2 exact placement!)
            HorizontalDivider(color = PaltalkRoomRosterDivider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaltalkRoomToolbarBg)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        isOnStage -> Color(0xFFDDF5E4)
                        isHandRaised -> Color(0xFFFFF0C2)
                        else -> Color(0xFFF7F9FC)
                    },
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(
                            width = 1.dp,
                            color = when {
                                isOnStage -> LiveEmerald
                                isHandRaised -> StageAmber
                                else -> Color(0xFFB8C4D0)
                            },
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable(enabled = !isOnStage, onClick = onToggleRaiseHand)
                        .testTag("roster_raise_hand_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val appStrings = LocalAppStrings.current
                        Icon(
                            imageVector = if (isOnStage) Icons.Rounded.Mic else Icons.Rounded.FrontHand,
                            contentDescription = appStrings.raiseHand,
                            tint = when {
                                isOnStage -> LiveEmerald
                                isHandRaised -> StageAmber
                                else -> PaltalkBlue
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                isOnStage -> if (appStrings.isArabic) "على المايك" else "On Stage"
                                isHandRaised -> appStrings.lowerHand
                                else -> appStrings.raiseHand
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF1F2D3D)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean, 100% box-free Classic Paltalk participant row (Image 2):
 * - Warm cream Paltalk row with hairline divider, zero rectangular boxes around names, zero placeholder letters.
 * - Left: Compact Paltalk camera / mic / hand status icon.
 * - Center: Owner in burnished liquid-gold + Sovereign Crown; Admins in Crimson Red; VIPs in Blue/Green/Purple/Pink/Teal; Members in Crisp Black.
 * - Right: Pure gleaming 24k Gold Crown (Lv.1–5, zero numbers) + Flair emblem.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoomUserItem(
    member: RoomParticipant,
    onClick: () -> Unit,
    onRightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOwner = member.authorityTier == "owner" || member.role == "owner"
    val isAdmin = !isOwner && member.authorityTier == "admin"
    val isHost = !isOwner && !isAdmin && member.role == "host"
    val displayNickname = if (isAdmin || isHost) "@${member.displayName}" else member.displayName

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(member.userId) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                onRightClick()
                            }
                        }
                    }
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onRightClick
                )
                .padding(horizontal = 4.dp, vertical = if (isOwner) 7.dp else 6.dp)
                .testTag("roster_user_${member.userId}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Classic Paltalk Left Status Icons (Blue Cam / Green Mic / Amber Hand)
            if (member.camActive) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Camera On",
                    tint = PaltalkBlue,
                    modifier = Modifier.size(14.dp)
                )
            }
            when {
                member.micActive -> Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Speaking",
                    tint = if (isOwner) Color(0xFFB57200) else LiveEmerald,
                    modifier = Modifier.size(13.dp)
                )
                member.handRaised -> Icon(
                    imageVector = Icons.Rounded.FrontHand,
                    contentDescription = "Hand raised",
                    tint = PaltalkBlue,
                    modifier = Modifier.size(13.dp)
                )
                !member.camActive && member.onStage -> Icon(
                    imageVector = Icons.Rounded.MicOff,
                    contentDescription = "On stage",
                    tint = Color(0xFF7B8794),
                    modifier = Modifier.size(12.dp)
                )
            }

            PaltalkNameplate(
                name = displayNickname,
                authorityTier = member.authorityTier,
                staffTitle = member.staffTitle,
                role = member.role,
                crownLevel = member.crownLevel,
                nameColor = member.nameColor,
                flair = member.flair,
                roomRank = member.roomRank,
                redDot = member.restrictVoice || member.restrictVideo || member.restrictText,
                compact = true,
                onDarkSurface = false,
                animateCrownShimmer = true,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(
            color = PaltalkRoomRosterDivider,
            thickness = 0.7.dp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomMembersSheet(
    participants: List<RoomParticipant>,
    currentUserId: String,
    isCurrentUserHost: Boolean,
    isPlatformOwner: Boolean = false,
    onDismiss: () -> Unit,
    onSendGiftTo: (RoomParticipant) -> Unit,
    onPromoteToStage: (RoomParticipant) -> Unit,
    onDemoteFromStage: (RoomParticipant) -> Unit,
    onKick: ((RoomParticipant) -> Unit)? = null,
    onAddPal: (RoomParticipant) -> Unit,
    onWhisper: (RoomParticipant) -> Unit,
    onBlock: (RoomParticipant) -> Unit,
    onReport: (RoomParticipant) -> Unit
) {
    val onStage = participants.filter { it.onStage }
    val raisedHands = participants.filter { !it.onStage && it.handRaised }
    val listeners = participants.filter { !it.onStage && !it.handRaised }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "In This Room (${participants.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (raisedHands.isNotEmpty()) {
                item {
                    Text(
                        text = "MIC QUEUE · HANDS RAISED (${raisedHands.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = StageAmber
                    )
                }
                items(raisedHands, key = { "hand_${it.userId}" }) { member ->
                    MemberRowItem(
                        member = member,
                        isSelf = member.userId == currentUserId,
                        isCurrentUserHost = isCurrentUserHost,
                        isPlatformOwner = isPlatformOwner,
                        onSendGift = { onSendGiftTo(member) },
                        onPromote = { onPromoteToStage(member) },
                        onDemote = { onDemoteFromStage(member) },
                        onKick = onKick?.let { fn -> { fn(member) } },
                        onAddPal = { onAddPal(member) },
                        onWhisper = { onWhisper(member) },
                        onBlock = { onBlock(member) },
                        onReport = { onReport(member) }
                    )
                }
            }

            item {
                Text(
                    text = "ON STAGE (${onStage.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }
            items(onStage, key = { "stage_${it.userId}" }) { member ->
                MemberRowItem(
                    member = member,
                    isSelf = member.userId == currentUserId,
                    isCurrentUserHost = isCurrentUserHost,
                    isPlatformOwner = isPlatformOwner,
                    onSendGift = { onSendGiftTo(member) },
                    onPromote = { onPromoteToStage(member) },
                    onDemote = { onDemoteFromStage(member) },
                    onKick = onKick?.let { fn -> { fn(member) } },
                    onAddPal = { onAddPal(member) },
                    onWhisper = { onWhisper(member) },
                    onBlock = { onBlock(member) },
                    onReport = { onReport(member) }
                )
            }

            if (listeners.isNotEmpty()) {
                item {
                    Text(
                        text = "AUDIENCE (${listeners.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(listeners, key = { "aud_${it.userId}" }) { member ->
                    MemberRowItem(
                        member = member,
                        isSelf = member.userId == currentUserId,
                        isCurrentUserHost = isCurrentUserHost,
                        isPlatformOwner = isPlatformOwner,
                        onSendGift = { onSendGiftTo(member) },
                        onPromote = { onPromoteToStage(member) },
                        onDemote = { onDemoteFromStage(member) },
                        onKick = onKick?.let { fn -> { fn(member) } },
                        onAddPal = { onAddPal(member) },
                        onWhisper = { onWhisper(member) },
                        onBlock = { onBlock(member) },
                        onReport = { onReport(member) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberRowItem(
    member: RoomParticipant,
    isSelf: Boolean,
    isCurrentUserHost: Boolean,
    isPlatformOwner: Boolean,
    onSendGift: () -> Unit,
    onPromote: () -> Unit,
    onDemote: () -> Unit,
    onKick: (() -> Unit)?,
    onAddPal: () -> Unit,
    onWhisper: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit
) {
    val isOwner = member.authorityTier == "owner" || member.role == "owner"
    val isAdmin = !isOwner && member.authorityTier == "admin"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isOwner -> OwnerRoyalBg.copy(alpha = 0.7f)
            isAdmin -> PaltalkAdminRedBg.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    isOwner -> Modifier.border(1.2.dp, OwnerRoyalGold, RoundedCornerShape(14.dp))
                    isAdmin -> Modifier.border(1.dp, PaltalkAdminRed.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    else -> Modifier
                }
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatar(
                    displayName = member.displayName,
                    photoUrl = member.photoUrl,
                    size = 40.dp,
                    isOwner = isOwner,
                    borderColor = when {
                        isOwner -> OwnerRoyalGold
                        isAdmin -> PaltalkAdminRed
                        member.crownLevel in 1L..5L -> crownColorForLevel(member.crownLevel)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    PaltalkNameplate(
                        name = if (isSelf) "${member.displayName} (You)" else member.displayName,
                        authorityTier = member.authorityTier,
                        staffTitle = member.staffTitle,
                        role = member.role,
                        crownLevel = member.crownLevel,
                        nameColor = member.nameColor,
                        flair = member.flair,
                        roomRank = member.roomRank,
                        redDot = member.restrictVoice || member.restrictVideo || member.restrictText
                    )
                    Text(
                        text = when {
                            isOwner -> "Sovereign Owner"
                            isAdmin -> member.staffTitle.ifBlank { "Admin" }
                            member.role == "host" -> "Room Host"
                            member.onStage -> if (member.micActive) "On Stage · Live Mic" else "On Stage"
                            else -> if (member.handRaised) "Raised hand for mic" else "Online"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val canModerateTarget = !isSelf && (
                    isPlatformOwner || (isCurrentUserHost && !isOwner && member.role != "host")
                )
                if (canModerateTarget) {
                    if (member.onStage) {
                        OutlinedButton(onClick = onDemote) {
                            Text("Remove Mic")
                        }
                    } else {
                        FilledTonalButton(onClick = onPromote) {
                            Text("Invite Stage")
                        }
                    }
                }
            }

            if (!isSelf) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onSendGift) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Send gift to ${member.displayName}",
                            tint = OwnerRoyalGold
                        )
                    }
                    IconButton(onClick = onWhisper) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = stringResource(R.string.action_whisper),
                            tint = ElectricCyan
                        )
                    }
                    IconButton(onClick = onAddPal) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = stringResource(R.string.action_add_pal),
                            tint = LiveEmerald
                        )
                    }
                    if (isPlatformOwner && onKick != null) {
                        IconButton(onClick = onKick) {
                            Icon(
                                imageVector = Icons.Rounded.PersonRemove,
                                contentDescription = "Kick from room",
                                tint = CoralPulse
                            )
                        }
                    }
                    if (!isOwner) {
                        IconButton(onClick = onReport) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = stringResource(R.string.action_report),
                                tint = StageAmber
                            )
                        }
                        IconButton(onClick = onBlock) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = stringResource(R.string.action_block),
                                tint = CoralPulse
                            )
                        }
                    }
                }
            }
        }
    }
}
