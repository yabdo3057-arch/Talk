package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.NicknameValidator
import com.example.ui.components.PaltalkNameplate
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OwnerChampagne
import com.example.ui.theme.OwnerRoyalBg
import com.example.ui.theme.OwnerRoyalGold
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.StageAmber

@Composable
fun NicknameSetupScreen(
    isOwner: Boolean,
    isStaff: Boolean,
    staffTitle: String,
    initialSuggestion: String,
    initialError: String? = null,
    onRegisterNickname: (String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val allowShortRare = isOwner || isStaff
    var nicknameInput by remember(initialSuggestion) {
        val cleaned = initialSuggestion.replace(Regex("[^A-Za-z0-9_]"), "")
        val minLen = if (allowShortRare || initialError != null) 1 else 4
        mutableStateOf(
            if (cleaned.length >= minLen && cleaned.firstOrNull()?.isLetter() == true) cleaned.take(20)
            else ""
        )
    }
    var serverError by remember(initialError) { mutableStateOf(initialError) }
    var isSubmitting by remember { mutableStateOf(false) }

    val validationError = remember(nicknameInput, allowShortRare) {
        if (nicknameInput.isEmpty()) null
        else NicknameValidator.validateMessage(nicknameInput, allowShortRare)
    }
    val canSubmit = nicknameInput.isNotBlank() && validationError == null && !isSubmitting

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isOwner) OwnerRoyalBg else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.border(
                        1.5.dp,
                        if (isOwner) OwnerRoyalGold else ElectricCyan,
                        RoundedCornerShape(18.dp)
                    )
                ) {
                    Icon(
                        imageVector = if (isOwner) Icons.Rounded.AutoAwesome else Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = if (isOwner) OwnerRoyalGold else ElectricCyan,
                        modifier = Modifier
                            .padding(16.dp)
                            .size(34.dp)
                    )
                }

                Text(
                    text = if (isOwner) "Claim Your Royal Owner Nickname" else "Create Your Paltalk Nickname",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isOwner) OwnerRoyalGold else MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (allowShortRare) {
                        "Your account has exclusive privilege to claim rare 1, 2, or 3-letter English nicknames (e.g. K, DJ, VIP) or any English handle up to 20 chars."
                    } else {
                        "Choose your unique English nickname to enter live rooms. Standard registration starts from 4 English characters minimum."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Live Preview of how their nickname + badge will appear inside rooms!
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isOwner) 1.5.dp else 1.dp,
                            color = if (isOwner) OwnerRoyalGold else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "LIVE ROOM PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PaltalkNameplate(
                            name = nicknameInput.ifBlank { if (isOwner) "King" else "Alex99" },
                            authorityTier = when {
                                isOwner -> "owner"
                                isStaff -> "admin"
                                else -> "member"
                            },
                            staffTitle = when {
                                isOwner -> "OWNER"
                                isStaff -> staffTitle.ifBlank { "ADMIN" }
                                else -> ""
                            },
                            role = if (isOwner) "owner" else "listener",
                            crownLevel = 0L
                        )
                    }
                }

                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { raw ->
                        if (raw.length <= 20) {
                            nicknameInput = raw
                            serverError = null
                        }
                    },
                    label = { Text("English Nickname") },
                    placeholder = { Text(if (allowShortRare) "e.g. K, VIP, Boss" else "e.g. Alex, Shadow99") },
                    singleLine = true,
                    isError = validationError != null || serverError != null,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = if (isOwner) OwnerRoyalGold else ElectricCyan,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nickname_setup_input")
                )

                val displayError = serverError ?: validationError
                if (displayError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralPulse.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CoralPulse.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralPulse,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Rules Info Box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isOwner) OwnerRoyalBg.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isOwner) OwnerRoyalGold.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RuleRow(
                            icon = Icons.Rounded.CheckCircle,
                            tint = LiveEmerald,
                            text = "English letters (A–Z), digits (0–9), and underscore (_) only"
                        )
                        RuleRow(
                            icon = if (allowShortRare) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                            tint = if (allowShortRare) OwnerRoyalGold else PaltalkAdminRed,
                            text = if (allowShortRare) {
                                "1, 2 & 3-letter RARE nicknames UNLOCKED for your account"
                            } else {
                                "4–20 characters for members · 1–3 letters reserved for Owner & Management"
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        isSubmitting = true
                        serverError = null
                        onRegisterNickname(
                            nicknameInput.trim(),
                            { isSubmitting = false },
                            { msg ->
                                isSubmitting = false
                                serverError = msg
                            }
                        )
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOwner) OwnerRoyalGold else MaterialTheme.colorScheme.primary,
                        contentColor = if (isOwner) Color.Black else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("nickname_setup_submit")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = if (isOwner) Color.Black else MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = if (isOwner) "Enter as Sovereign Owner" else "Register Nickname & Enter",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
