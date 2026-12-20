package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Paltalk-style tag colors. Confirmed from Paltalk's help pages: Admin shows an "A", the Room Owner
 * a grey star, and subscription tiers are colored letter circles (VIP purple). The rest is our own.
 */
object TagColors {
    val RoomOwner = Color(0xFF9E9E9E)
    val SuperAdmin = Color(0xFFC62828)
    val Admin = Color(0xFFE53935)
    val Vip = Color(0xFF7E57C2)
    val RedDot = Color(0xFFD32F2F)
}

/** A colored circle with a short letter, shown next to a name (the same tag system as the web). */
@Composable
fun TagBadge(
    letter: String,
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            color = Color.White,
            fontSize = (size.value * 0.56f).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** Red dot: an admin restricted this member's voice, video or text in the room. */
@Composable
fun RedDot(
    modifier: Modifier = Modifier,
    size: Dp = 9.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(TagColors.RedDot)
            .semantics { contentDescription = "Restricted by an admin (red dot)" }
    )
}
