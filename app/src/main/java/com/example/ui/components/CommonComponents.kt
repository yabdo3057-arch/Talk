package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PaltalkCountry
import com.example.data.RoomAgeRating
import com.example.data.RoomCategory
import com.example.data.UserStatus
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.StageAmber
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

@Composable
fun UserAvatar(
    displayName: String,
    photoUrl: String?,
    size: Dp = 44.dp,
    status: String? = null,
    borderColor: Color? = null,
    isOwner: Boolean = false,
    modifier: Modifier = Modifier
) {
    val gradient = remember(displayName, isOwner) {
        if (isOwner) {
            listOf(Color(0xFF281D07), OwnerRoyalBg)
        } else {
            val palettes = listOf(
                listOf(Color(0xFF0E8ECD), Color(0xFF0A5E8A)),
                listOf(Color(0xFF2563EB), Color(0xFF1E3A8A)),
                listOf(Color(0xFF0D9488), Color(0xFF115E59)),
                listOf(Color(0xFF6366F1), Color(0xFF3730A3)),
                listOf(Color(0xFF334155), Color(0xFF1E293B))
            )
            palettes[abs(displayName.hashCode()) % palettes.size]
        }
    }

    val decodedDataBitmap = remember(photoUrl) {
        if (!photoUrl.isNullOrBlank() && photoUrl.startsWith("data:image", ignoreCase = true)) {
            decodeDataUrlToImageBitmap(photoUrl)
        } else null
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(gradient))
                .then(
                    if (borderColor != null) Modifier.border(2.dp, borderColor, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                decodedDataBitmap != null -> {
                    Image(
                        bitmap = decodedDataBitmap,
                        contentDescription = stringResource(R.string.cd_user_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                !photoUrl.isNullOrBlank() && !photoUrl.startsWith("data:image", ignoreCase = true) -> {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = stringResource(R.string.cd_user_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                isOwner -> {
                    // Clean, letter-free Sovereign Owner Royal Crest avatar
                    BespokeCrownEmblem(
                        level = 5L,
                        isOwner = true,
                        size = (size.value * 0.62f).coerceIn(18f, 44f).dp
                    )
                }
                else -> {
                    // Clean, letter-free default member avatar silhouette
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = stringResource(R.string.cd_user_avatar),
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size((size.value * 0.56f).coerceIn(14f, 36f).dp)
                    )
                }
            }
        }

        if (status != null) {
            val dotColor = when (UserStatus.fromKey(status)) {
                UserStatus.ONLINE -> LiveEmerald
                UserStatus.ON_AIR -> CoralPulse
                UserStatus.BUSY -> CoralPulse
                UserStatus.AWAY -> StageAmber
                UserStatus.INVISIBLE -> Color(0xFF64748B)
            }
            Box(
                modifier = Modifier
                    .size((size.value * 0.28f).coerceIn(10f, 16f).dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun LivePillBadge(
    label: String = "LIVE",
    containerColor: Color = CoralPulse,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun RoomBannerImage(
    bannerKey: String,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (bannerKey) {
        "music" -> R.drawable.img_banner_music
        "hero" -> R.drawable.img_auth_hero
        else -> R.drawable.img_banner_social
    }
    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = stringResource(R.string.cd_room_banner),
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoomBottomSheet(
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        topic: String,
        category: RoomCategory,
        country: PaltalkCountry,
        ageRating: RoomAgeRating,
        visibility: String,
        roomCode: String?,
        maxStageSeats: Long
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RoomCategory.GENERAL) }
    var selectedCountry by remember { mutableStateOf(PaltalkCountry.EGYPT) }
    var selectedAgeRating by remember { mutableStateOf(RoomAgeRating.G) }
    var isPrivate by remember { mutableStateOf(false) }
    var roomCode by remember { mutableStateOf("") }
    var seatSlider by remember { mutableFloatStateOf(8f) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Launch a Live Room",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 60) title = it
                    validationError = null
                },
                label = { Text("Room Name (3–60 chars)") },
                placeholder = { Text("Cairo Nights · Live Tarab & Chat") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_title_input")
            )

            OutlinedTextField(
                value = topic,
                onValueChange = { if (it.length <= 140) topic = it },
                label = { Text("Topic / Welcome Banner") },
                placeholder = { Text("Grab the mic, sing live, or chill in chat!") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_topic_input")
            )

            Text(
                text = "Country / Region",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(PaltalkCountry.entries) { country ->
                    FilterChip(
                        selected = selectedCountry == country,
                        onClick = { selectedCountry = country },
                        label = { Text("${country.flag} ${country.label}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(RoomCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VisibilityChoiceCard(
                    selected = !isPrivate,
                    icon = Icons.Rounded.Public,
                    label = "Public Lobby",
                    onClick = { isPrivate = false },
                    modifier = Modifier.weight(1f)
                )
                VisibilityChoiceCard(
                    selected = isPrivate,
                    icon = Icons.Rounded.Lock,
                    label = "Private Room",
                    onClick = { isPrivate = true },
                    modifier = Modifier.weight(1f)
                )
            }

            if (isPrivate) {
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = { if (it.length <= 12) roomCode = it },
                    label = { Text("Optional Passcode (max 12 chars)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_code_input")
                )
            }

            Text(
                text = "Room Age Rating",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoomAgeRating.entries.forEach { rating ->
                    val badgeColor = when (rating) {
                        RoomAgeRating.G -> LiveEmerald
                        RoomAgeRating.R -> StageAmber
                        RoomAgeRating.A -> CoralPulse
                    }
                    FilterChip(
                        selected = selectedAgeRating == rating,
                        onClick = { selectedAgeRating = rating },
                        label = { Text(rating.label, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = badgeColor.copy(alpha = 0.22f),
                            selectedLabelColor = badgeColor
                        ),
                        modifier = Modifier.testTag("age_rating_chip_${rating.code.lowercase()}")
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Live Video & Mic Stage Seats",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${seatSlider.toInt()} seats",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = seatSlider,
                    onValueChange = { seatSlider = it },
                    valueRange = 2f..8f,
                    steps = 5
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val trimmed = title.trim()
                        if (trimmed.length < 3) {
                            validationError = "Please enter a room name of at least 3 characters."
                        } else {
                            onCreate(
                                trimmed,
                                topic.trim(),
                                selectedCategory,
                                selectedCountry,
                                selectedAgeRating,
                                if (isPrivate) "private" else "public",
                                roomCode.trim().takeIf { isPrivate && it.isNotEmpty() },
                                seatSlider.toLong()
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("confirm_create_room_button")
                ) {
                    Text("Go Live Now")
                }
            }
        }
    }
}

@Composable
private fun VisibilityChoiceCard(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ReportContentDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val quickReasons = listOf(
        "Harassment or abusive behavior",
        "Spam or disruptive flooding",
        "Inappropriate audio or video",
        "Impersonation or scam"
    )
    var selectedReason by remember { mutableStateOf(quickReasons.first()) }
    var extraDetails by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Help keep TalkStage welcoming and safe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                quickReasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = extraDetails,
                    onValueChange = { if (it.length <= 120) extraDetails = it },
                    label = { Text("Optional details") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combined = if (extraDetails.isBlank()) selectedReason
                    else "$selectedReason: ${extraDetails.trim()}".take(200)
                    onSubmit(combined)
                },
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text(stringResource(R.string.action_report))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

fun formatShortTime(timestamp: Timestamp?): String {
    val ts = timestamp ?: return ""
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(ts.toDate())
}
