package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CrownProgression
import com.example.data.RoomParticipant
import com.example.data.VirtualGift
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.StageAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendGiftBottomSheet(
    recipients: List<RoomParticipant>,
    currentUserId: String,
    initialRecipient: RoomParticipant?,
    myCoinBalance: Long,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onOpenRecharge: () -> Unit,
    onSendGift: (RoomParticipant, VirtualGift) -> Unit,
    onAwardCrownLevel: ((RoomParticipant, Long) -> Unit)? = null
) {
    var selectedRecipient by remember(initialRecipient, recipients) {
        mutableStateOf(
            initialRecipient?.takeIf { target -> recipients.any { it.userId == target.userId } }
                ?: recipients.firstOrNull()
        )
    }
    var selectedGift by remember { mutableStateOf(VirtualGift.ROSE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Coin Wallet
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
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = OwnerRoyalGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = if (isOwner) "Royal Gifts & Crowns" else "Send Gift to User",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sends Points & upgrades Crown (Lv.1 → Lv.5)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                CoinWalletPill(
                    coins = myCoinBalance,
                    isOwner = isOwner,
                    onClick = onOpenRecharge
                )
            }

            // Recipient Picker Strip
            if (recipients.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No members available in this room yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Text(
                    text = "SEND TO MEMBER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(recipients, key = { it.userId }) { member ->
                        val isSelected = selectedRecipient?.userId == member.userId
                        val isSelf = member.userId == currentUserId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) StageAmber.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) OwnerRoyalGold else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedRecipient = member }
                                .testTag("gift_recipient_${member.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UserAvatar(
                                    displayName = member.displayName,
                                    photoUrl = member.photoUrl,
                                    size = 24.dp
                                )
                                PaltalkNameplate(
                                    name = if (isSelf) "${member.displayName} (You)" else member.displayName,
                                    authorityTier = member.authorityTier,
                                    staffTitle = member.staffTitle,
                                    role = member.role,
                                    crownLevel = member.crownLevel,
                                    nameColor = member.nameColor,
                                    compact = true
                                )
                            }
                        }
                    }
                }

                // Sleek visual Crown preview bar for selected recipient (no number clutter)
                val rec = selectedRecipient
                if (rec != null) {
                    val lvl = rec.crownLevel.coerceIn(0L, 5L)
                    val progress = CrownProgression.progressFraction(rec.crownPoints, lvl)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (lvl in 1L..5L) {
                                            BespokeCrownEmblem(level = lvl, size = 18.dp)
                                        }
                                        Text(
                                            text = rec.displayName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Text(
                                    text = CrownProgression.label(lvl),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (lvl > 0) crownColorForLevel(lvl) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (lvl > 0) crownColorForLevel(lvl) else StageAmber,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // Owner Exclusive: Direct Crown Gifting Strip (pick by visual Crown design!)
            val targetForCrown = selectedRecipient
            if (isOwner && onAwardCrownLevel != null && targetForCrown != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "OWNER DIRECT CROWN GIFT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OwnerRoyalGold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(1L, 2L, 3L, 4L, 5L)) { lvl ->
                            val col = crownColorForLevel(lvl)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = col.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.1.dp, col.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                                    .clickable { onAwardCrownLevel(targetForCrown, lvl) }
                                    .testTag("direct_crown_gift_$lvl")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BespokeCrownEmblem(
                                        level = lvl,
                                        size = 21.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Prominent Send Button (placed directly above AND clickable right away!)
            val target = selectedRecipient
            val hasEnoughCoins = isOwner || myCoinBalance >= selectedGift.costCoins

            // Virtual Gifts 2x3 Grid
            Text(
                text = "SELECT VIRTUAL GIFT",
                style = MaterialTheme.typography.labelSmall,
                color = StageAmber
            )
            val rows = VirtualGift.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { gift ->
                            val isSelected = selectedGift == gift
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) OwnerRoyalBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) OwnerRoyalGold else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedGift = gift }
                                    .testTag("gift_card_${gift.code}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(text = gift.emoji, fontSize = 26.sp)
                                    Text(
                                        text = gift.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) OwnerChampagne else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MonetizationOn,
                                            contentDescription = null,
                                            tint = OwnerRoyalGold,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (isOwner) "ROYAL" else "${gift.costCoins}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OwnerRoyalGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Always-Visible Scrollable Primary Send Button
            Button(
                onClick = {
                    if (target != null) {
                        if (hasEnoughCoins) {
                            onSendGift(target, selectedGift)
                        } else {
                            onOpenRecharge()
                        }
                    }
                },
                enabled = target != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasEnoughCoins) OwnerRoyalGold else StageAmber,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_send_gift_button")
            ) {
                Text(
                    text = when {
                        target == null -> "Waiting for members to join room"
                        !hasEnoughCoins -> "Need ${selectedGift.costCoins} Coins · Tap to Recharge"
                        isOwner -> "SEND ${selectedGift.emoji} ${selectedGift.title} → ${target.displayName} (FREE)"
                        else -> "SEND ${selectedGift.emoji} ${selectedGift.title} → ${target.displayName} (${selectedGift.costCoins} Coins)"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    maxLines = 1
                )
            }
        }
    }
}
