package com.example.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.NicknameValidator
import com.example.ui.theme.PaltalkAdminRed
import com.example.ui.theme.PaltalkContinueBlue
import com.example.ui.theme.PaltalkLoginBottom
import com.example.ui.theme.PaltalkLoginMid
import com.example.ui.theme.PaltalkLoginTop
import com.example.ui.theme.PaltalkSignUpGreen

/**
 * Classic Paltalk Mobile Entry / Sign-In Screen:
 * - Full-bleed Cyan-Blue to Indigo-Violet gradient with soft translucent community background.
 * - Iconic white 3-person community speech bubble emblem centered cleanly.
 * - Bright Green "SIGN UP FREE", Deep Blue "CONTINUE WITH GOOGLE", and Crisp White "LOGIN TO ACCOUNT" actions.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: (pendingNickname: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSignUpNickField by remember { mutableStateOf(false) }
    var nicknameInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isAutoSigningIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val trimmedNick = nicknameInput.trim()
    val syntaxError = remember(trimmedNick) {
        if (trimmedNick.isEmpty()) null
        else NicknameValidator.validateMessage(trimmedNick, allowShortRare = true)
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAutoSigningIn = false
                onAuthSuccess(null)
            },
            onUnauthenticated = {
                isAutoSigningIn = false
            },
            scope = scope
        )
    }

    val launchGoogleAuth: (String?) -> Unit = { chosenNick ->
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess(chosenNick)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PaltalkLoginTop,
                        PaltalkLoginMid,
                        PaltalkLoginBottom
                    )
                )
            )
    ) {
        // Subtle faded community photo overlay behind the cyan-to-violet wash
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.16f)
        )

        // Smooth translucent gradient glaze over the photo so white emblem & text pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PaltalkLoginTop.copy(alpha = 0.78f),
                            PaltalkLoginMid.copy(alpha = 0.80f),
                            PaltalkLoginBottom.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(54.dp))

                // Iconic Classic Paltalk White Speech Bubble with 3 People Silhouettes
                PaltalkCommunityBubbleLogo(
                    modifier = Modifier.size(width = 166.dp, height = 136.dp)
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "The world's largest video\nchat community",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        lineHeight = 23.sp
                    ),
                    color = Color.White.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Classic 4-dot subtle indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 0) Color.White else Color.Black.copy(alpha = 0.24f)
                                )
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(top = 34.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Expandable English Nickname input when tapping SIGN UP FREE
                AnimatedVisibility(visible = showSignUpNickField) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = nicknameInput,
                                onValueChange = { raw ->
                                    if (raw.length <= 20) {
                                        nicknameInput = raw
                                        errorMessage = null
                                    }
                                },
                                label = { Text("Choose English Nickname") },
                                placeholder = { Text("e.g. Alex99, Shadow_7 (min 4 letters)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Badge,
                                        contentDescription = null,
                                        tint = PaltalkContinueBlue
                                    )
                                },
                                singleLine = true,
                                isError = syntaxError != null,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PaltalkSignUpGreen,
                                    unfocusedBorderColor = Color(0xFFCBD5E1),
                                    focusedTextColor = Color(0xFF111827),
                                    unfocusedTextColor = Color(0xFF111827)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_nickname_input")
                            )
                            if (syntaxError != null) {
                                Text(
                                    text = syntaxError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PaltalkAdminRed
                                )
                            } else {
                                Text(
                                    text = "English letters (A–Z, 0–9, _). Tap SIGN UP FREE below to continue.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xDD7F1D1D),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                // 1. Bright Classic Paltalk Green Button — SIGN UP FREE
                Button(
                    onClick = {
                        if (!showSignUpNickField) {
                            showSignUpNickField = true
                            errorMessage = null
                        } else {
                            if (trimmedNick.isEmpty() || syntaxError != null) {
                                errorMessage = "Please enter a valid English nickname first (4+ letters)."
                            } else {
                                launchGoogleAuth(trimmedNick)
                            }
                        }
                    },
                    enabled = !isLoading && !isAutoSigningIn,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaltalkSignUpGreen,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("auth_sign_up_free_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = if (showSignUpNickField) "CREATE NICKNAME & ENTER" else "SIGN UP FREE",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                }

                // 2. Deep Classic Blue Button — CONTINUE WITH GOOGLE
                Button(
                    onClick = { launchGoogleAuth(null) },
                    enabled = !isLoading && !isAutoSigningIn,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaltalkContinueBlue,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "CONTINUE WITH GOOGLE",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Already a member?",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                    color = Color.White.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center
                )

                // 3. Crisp Solid White Button — LOGIN TO ACCOUNT
                Button(
                    onClick = { launchGoogleAuth(null) },
                    enabled = !isLoading && !isAutoSigningIn,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF234569)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("auth_login_existing_button")
                ) {
                    Text(
                        text = "LOGIN TO ACCOUNT",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.7.sp
                        )
                    )
                }
            }
        }
    }
}

/**
 * Crisp vector reproduction of the iconic Paltalk white speech bubble with 3 community silhouettes.
 */
@Composable
fun PaltalkCommunityBubbleLogo(
    tint: Color = Color.White,
    strokeWidth: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = strokeWidth.toPx()

        // Outer organic tilted speech bubble with bottom-left tail
        val bubblePath = Path().apply {
            moveTo(w * 0.24f, h * 0.76f)
            lineTo(w * 0.19f, h * 0.95f)
            lineTo(w * 0.38f, h * 0.78f)
            cubicTo(
                w * 0.68f, h * 0.79f,
                w * 0.95f, h * 0.66f,
                w * 0.95f, h * 0.39f
            )
            cubicTo(
                w * 0.95f, h * 0.14f,
                w * 0.76f, h * 0.05f,
                w * 0.50f, h * 0.09f
            )
            cubicTo(
                w * 0.22f, h * 0.14f,
                w * 0.05f, h * 0.34f,
                w * 0.06f, h * 0.54f
            )
            cubicTo(
                w * 0.07f, h * 0.65f,
                w * 0.14f, h * 0.73f,
                w * 0.24f, h * 0.76f
            )
            close()
        }
        drawPath(
            path = bubblePath,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Three white community heads inside the bubble (center larger, left & right flanking)
        drawCircle(
            color = tint,
            radius = w * 0.115f,
            center = Offset(w * 0.51f, h * 0.33f)
        )
        drawCircle(
            color = tint,
            radius = w * 0.072f,
            center = Offset(w * 0.27f, h * 0.48f)
        )
        drawCircle(
            color = tint,
            radius = w * 0.080f,
            center = Offset(w * 0.76f, h * 0.43f)
        )

        // Merged smooth community shoulders filling the bottom interior of the bubble
        val shouldersPath = Path().apply {
            moveTo(w * 0.13f, h * 0.68f)
            // Left person shoulder arc
            arcTo(
                rect = Rect(w * 0.14f, h * 0.57f, w * 0.40f, h * 0.80f),
                startAngleDegrees = 185f,
                sweepAngleDegrees = 135f,
                forceMoveTo = false
            )
            // Center person prominent shoulder arc
            arcTo(
                rect = Rect(w * 0.31f, h * 0.48f, w * 0.71f, h * 0.86f),
                startAngleDegrees = 205f,
                sweepAngleDegrees = 135f,
                forceMoveTo = false
            )
            // Right person shoulder arc
            arcTo(
                rect = Rect(w * 0.63f, h * 0.54f, w * 0.90f, h * 0.82f),
                startAngleDegrees = 215f,
                sweepAngleDegrees = 130f,
                forceMoveTo = false
            )
            cubicTo(
                w * 0.78f, h * 0.76f,
                w * 0.54f, h * 0.78f,
                w * 0.36f, h * 0.77f
            )
            lineTo(w * 0.21f, h * 0.90f)
            lineTo(w * 0.25f, h * 0.75f)
            cubicTo(
                w * 0.18f, h * 0.73f,
                w * 0.14f, h * 0.71f,
                w * 0.13f, h * 0.68f
            )
            close()
        }
        drawPath(path = shouldersPath, color = tint)
    }
}
