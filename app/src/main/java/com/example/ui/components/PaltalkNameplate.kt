package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoinPack
import com.example.ui.theme.CrownLv1Bronze
import com.example.ui.theme.CrownLv2Emerald
import com.example.ui.theme.CrownLv3Sapphire
import com.example.ui.theme.CrownLv4Violet
import com.example.ui.theme.CrownLv5Prestige
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NameDyeBlue
import com.example.ui.theme.NameDyeBlueLight
import com.example.ui.theme.NameDyeGreen
import com.example.ui.theme.NameDyeGreenLight
import com.example.ui.theme.NameDyePink
import com.example.ui.theme.NameDyePinkLight
import com.example.ui.theme.NameDyePurple
import com.example.ui.theme.NameDyePurpleLight
import com.example.ui.theme.NameDyeTeal
import com.example.ui.theme.NameDyeTealLight
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkAdminRedBg
import com.example.ui.theme.PaltalkAdminRedBright
import com.example.ui.theme.PaltalkChatBlack
import com.example.ui.theme.StageAmber

fun crownColorForLevel(level: Long): Color = when (level.toInt()) {
    1 -> CrownLv1Bronze
    2 -> CrownLv2Emerald
    3 -> CrownLv3Sapphire
    4 -> CrownLv4Violet
    5 -> CrownLv5Prestige
    else -> Color.Transparent
}

fun nameDyeColorFor(key: String?, onDarkSurface: Boolean = false): Color? = when (key?.trim()?.lowercase()) {
    "blue" -> if (onDarkSurface) NameDyeBlue else NameDyeBlueLight
    "green" -> if (onDarkSurface) NameDyeGreen else NameDyeGreenLight
    "purple" -> if (onDarkSurface) NameDyePurple else NameDyePurpleLight
    "pink" -> if (onDarkSurface) NameDyePink else NameDyePinkLight
    "teal" -> if (onDarkSurface) NameDyeTeal else NameDyeTealLight
    else -> null
}

fun nameplateColorFor(
    authorityTier: String,
    role: String,
    crownLevel: Long,
    defaultColor: Color,
    nameColor: String = "",
    onDarkSurface: Boolean = false
): Color = when {
    authorityTier == "owner" || role == "owner" -> OwnerRoyalGold
    authorityTier == "admin" || role == "admin" -> if (onDarkSurface) PaltalkAdminRedBright else PaltalkAdminRed
    nameDyeColorFor(nameColor, onDarkSurface = onDarkSurface) != null ->
        nameDyeColorFor(nameColor, onDarkSurface = onDarkSurface)!!
    else -> defaultColor
}

/**
 * Authentic box-free Paltalk inline nameplate:
 * - ZERO rectangular boxes or borders around user names.
 * - Tier-0 OWNER: Shimmering 24k liquid-gold metallic typography + Masterpiece Winged Imperial Owner Crown right beside the name.
 * - Tier-1 ADMIN / STAFF: Unmistakable Paltalk Crimson RED + compact job title tag (+ pure 24k Gold crown if earned).
 * - Tier-2 DYED & CROWNED USERS: Vivid Blue / Green / Purple / Pink / Teal (or classic black) nickname + pure 24k Gold Crown right beside the name!
 */
@Composable
fun PaltalkNameplate(
    name: String,
    authorityTier: String,
    staffTitle: String = "",
    role: String = "listener",
    crownLevel: Long = 0L,
    nameColor: String = "",
    flair: String = "",
    compact: Boolean = false,
    embedInContainer: Boolean = false,
    animateCrownShimmer: Boolean = true,
    onDarkSurface: Boolean = false,
    roomRank: String = "",
    redDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isOwner = authorityTier == "owner" || role == "owner"
    val isSuperAdmin = !isOwner && roomRank == "superAdmin"
    val isAdmin = !isOwner && (authorityTier == "admin" || role == "admin" || roomRank == "admin" || isSuperAdmin)
    val isHost = !isOwner && !isAdmin && role == "host"
    val hasDye = !isOwner && !isAdmin && nameDyeColorFor(nameColor, onDarkSurface = onDarkSurface) != null
    val resolvedNameColor = nameplateColorFor(
        authorityTier = authorityTier,
        role = if (isAdmin) "admin" else role,
        crownLevel = crownLevel,
        defaultColor = if (onDarkSurface) Color(0xFFF3F6FC) else PaltalkChatBlack,
        nameColor = nameColor,
        onDarkSurface = onDarkSurface
    )

    val shimmerShift = if (isOwner) {
        val transition = rememberInfiniteTransition(label = "owner_name_shimmer")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "owner_shimmer_shift"
        )
        anim
    } else {
        0.5f
    }

    // Burnished 24k Liquid Gold metallic typography
    val ownerTextBrush = if (isOwner) {
        Brush.linearGradient(
            colors = if (onDarkSurface) {
                listOf(
                    Color(0xFFFFF6CC),
                    Color(0xFFFFD54F),
                    Color(0xFFFFFFFF),
                    Color(0xFFFFDF6B),
                    Color(0xFFE5A400)
                )
            } else {
                listOf(
                    Color(0xFF8C5300),
                    Color(0xFFD49200),
                    Color(0xFFF5BC1D),
                    Color(0xFFB57200),
                    Color(0xFF7D4900)
                )
            },
            start = Offset(-60f + shimmerShift * 140f, 0f),
            end = Offset(220f + shimmerShift * 140f, 40f)
        )
    } else {
        null
    }

    // Zero boxes around user names — ALL crowns strictly to the LEFT of the name!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            // Luxury 3D 24k Gold Crowns / Winged Owner Sovereign Crown ALWAYS ON THE LEFT OF THE NAME!
            when {
                isOwner -> {
                    BespokeCrownEmblem(
                        level = 5L,
                        isOwner = true,
                        size = if (compact) 23.dp else 29.dp,
                        animateShimmer = true
                    )
                }

                crownLevel in 1L..5L -> {
                    BespokeCrownEmblem(
                        level = crownLevel,
                        size = if (compact) 19.dp else 23.dp,
                        animateShimmer = animateCrownShimmer
                    )
                }
            }

            if (isAdmin) {
                TagBadge(
                    letter = if (isSuperAdmin) "SA" else "A",
                    color = if (isSuperAdmin) TagColors.SuperAdmin else TagColors.Admin,
                    label = if (isSuperAdmin) "Super Admin" else "Admin",
                    size = if (compact) 15.dp else 17.dp
                )
            }

            val baseStyle = if (compact) {
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isOwner || isAdmin || hasDye) FontWeight.ExtraBold else FontWeight.SemiBold,
                    letterSpacing = if (isOwner) 0.4.sp else 0.sp
                )
            } else {
                MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isOwner || isAdmin || hasDye) FontWeight.Black else FontWeight.SemiBold,
                    letterSpacing = if (isOwner) 0.5.sp else 0.sp
                )
            }

            Text(
                text = name,
                style = if (ownerTextBrush != null) baseStyle.copy(brush = ownerTextBrush) else baseStyle,
                color = if (ownerTextBrush != null) Color.Unspecified else resolvedNameColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (redDot) {
                RedDot()
            }

            // Role titles & optional flair on the trailing side
            when {
                isOwner -> {
                    val ownerLabel = staffTitle.ifBlank { "OWNER" }.uppercase()
                    Text(
                        text = "\u2726 $ownerLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 8.sp else 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        ),
                        color = if (onDarkSurface) OwnerChampagne else Color(0xFF9A6100),
                        maxLines = 1
                    )
                }

                isAdmin -> {
                    val jobTag = staffTitle.ifBlank { if (isSuperAdmin) "SUPER ADMIN" else "ADMIN" }.uppercase()
                    Text(
                        text = jobTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 8.sp else 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp
                        ),
                        color = PaltalkAdminRed,
                        maxLines = 1
                    )
                }

                isHost -> {
                    Text(
                        text = "HOST",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 7.5.sp else 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        ),
                        color = StageAmber,
                        maxLines = 1
                    )
                }
            }

            if (flair.isNotBlank()) {
                Text(
                    text = flair.trim(),
                    fontSize = if (compact) 11.sp else 13.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CoinWalletPill(
    coins: Long,
    isOwner: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isOwner) Color(0xFF1D1506) else Color(0xFF0A2438),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                color = if (isOwner) OwnerRoyalGold else Color.White.copy(alpha = 0.28f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag("coin_wallet_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Coins wallet",
                tint = OwnerRoyalGold,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (isOwner) "ROYAL" else "$coins",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isOwner) OwnerChampagne else Color.White
            )
            if (!isOwner) {
                Icon(
                    imageVector = Icons.Rounded.AddCircleOutline,
                    contentDescription = "Recharge coins",
                    tint = ElectricCyan,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun CoinRechargeDialog(
    currentCoins: Long,
    onDismiss: () -> Unit,
    onSelectPack: (CoinPack) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = OwnerRoyalGold
                )
                Text("Recharge Gift Coins")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current Balance: $currentCoins virtual coins. Send gifts to friends in live rooms to upgrade their Crown from Lv.1 to Lv.5!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CoinPack.entries.forEach { pack ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                StageAmber.copy(alpha = 0.4f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectPack(pack) }
                            .testTag("coin_pack_${pack.coins}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "+${pack.coins} Coins",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OwnerRoyalGold
                                )
                                Text(
                                    text = pack.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StageAmber.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = pack.tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StageAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Virtual community credits only — no real-money charges.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
