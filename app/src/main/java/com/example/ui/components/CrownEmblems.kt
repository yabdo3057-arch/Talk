package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalAppSettings
import kotlin.math.PI
import kotlin.math.sin

/**
 * Luxury 3D Metallic 24k Gold Crowns with distinct per-level royal jewel signatures:
 * - ALL 5 user crowns remain pure polished 24k Gold with NO level numbers or boxes.
 * - Lv.1: 3-point Gold Coronet with a signature luminous Aqua-Pearl centerpiece gem on the band.
 * - Lv.2: 5-point Gold Tiara with twin Emerald cabochon gems flanking a central gold pearl.
 * - Lv.3: Royal Fleur-de-lis Gold Crown with a regal triple Crimson-Ruby gem trio along the band.
 * - Lv.4: Imperial Arched Gold Crown with an Amethyst-Velvet inner dome lining & sparkling crown-tip diamond.
 * - Lv.5: Grand Sovereign Gold Crown with a rich Royal Sapphire-Blue velvet inner dome AND a radiant
 *         inlaid faceted Diamond Starburst Core glowing right INSIDE the crown heart!
 * - Owner: Winged 24k Gold & Ruby-Velvet Sovereign Emperor Crown with animated 8-point diamond star glint.
 */
@Composable
fun BespokeCrownEmblem(
    level: Long,
    isOwner: Boolean = false,
    size: Dp = 22.dp,
    animateShimmer: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!isOwner && level !in 1L..5L) return

    val globalShimmerOn = LocalAppSettings.current.crownShimmerEnabled

    val drawableRes = when {
        isOwner -> R.drawable.ic_crown_owner
        level == 1L -> R.drawable.ic_crown_lv1
        level == 2L -> R.drawable.ic_crown_lv2
        level == 3L -> R.drawable.ic_crown_lv3
        level == 4L -> R.drawable.ic_crown_lv4
        level == 5L -> R.drawable.ic_crown_lv5
        else -> R.drawable.ic_crown_lv1
    }

    val desc = when {
        isOwner -> "Owner Sovereign Imperial Gold Crown"
        level == 1L -> "Level 1 Sapphire-Pearl Gold Coronet"
        level == 2L -> "Level 2 Twin-Emerald Gold Tiara"
        level == 3L -> "Level 3 Triple-Ruby Royal Fleur Crown"
        level == 4L -> "Level 4 Amethyst-Lined Arched Gold Crown"
        level == 5L -> "Level 5 Grand Sapphire-Core Diamond Gold Crown"
        else -> "Gold Crown"
    }

    val shouldAnimate = globalShimmerOn && (animateShimmer || isOwner || level == 5L)
    val cycleProgress = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "crown_3d_shimmer")
        val raw by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isOwner) 2500 else if (level == 5L) 2800 else 3200,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "crown_glint_progress"
        )
        val phaseOffset = if (isOwner) 0f else ((level.toInt() % 5) * 0.19f)
        (raw + phaseOffset) % 1f
    } else {
        -1f
    }

    val sweepFraction = if (cycleProgress in 0f..0.44f) {
        cycleProgress / 0.44f
    } else {
        -1f
    }
    val auraPulse = if (cycleProgress >= 0f) {
        ((sin(cycleProgress * 2.0 * PI) + 1.0) / 2.0).toFloat()
    } else {
        0.55f
    }

    val aspectRatio = when {
        isOwner -> 1.38f
        level == 5L -> 1.32f
        else -> 1.28f
    }
    val renderedHeight = when {
        isOwner -> size * 1.16f
        level == 5L -> size * 1.12f
        else -> size * 1.06f
    }

    Box(
        modifier = modifier.size(width = renderedHeight * aspectRatio, height = renderedHeight),
        contentAlignment = Alignment.Center
    ) {
        // LAYER 1 (BEHIND THE GOLD CROWN ARCHES):
        // - Warm aura for Owner & Lv.5
        // - Rich velvet inner dome linings peeking authentically INSIDE the open arches of Lv.4 & Lv.5!
        if (isOwner || level == 4L || level == 5L) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height

                // Outer golden prestige aura for Owner & Level 5
                if (isOwner || level == 5L) {
                    val glowAlpha = if (isOwner) {
                        0.30f + 0.14f * auraPulse
                    } else {
                        0.22f + 0.12f * auraPulse
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD84D).copy(alpha = glowAlpha),
                                Color(0xFFFFA800).copy(alpha = glowAlpha * 0.36f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.54f),
                            radius = w * 0.54f
                        ),
                        radius = w * 0.54f,
                        center = Offset(w * 0.5f, h * 0.54f)
                    )
                }

                // Level 4: Deep Royal Amethyst Velvet Cushion tucked inside the gold arches
                if (!isOwner && level == 4L) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF9C4DFF),
                                Color(0xFF5E17A8),
                                Color(0xFF2B0752)
                            ),
                            center = Offset(w * 0.50f, h * 0.44f),
                            radius = w * 0.34f
                        ),
                        topLeft = Offset(w * 0.21f, h * 0.30f),
                        size = Size(w * 0.58f, h * 0.46f)
                    )
                }

                // Level 5: Deep Imperial Sapphire Velvet Dome + Luminous Inner Golden Core INSIDE the arches!
                if (!isOwner && level == 5L) {
                    // Rich sapphire-blue velvet cushion filling the open dome behind the arches
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2979FF),
                                Color(0xFF0E3A96),
                                Color(0xFF061A4D)
                            ),
                            center = Offset(w * 0.50f, h * 0.42f),
                            radius = w * 0.36f
                        ),
                        topLeft = Offset(w * 0.18f, h * 0.24f),
                        size = Size(w * 0.64f, h * 0.54f)
                    )
                    // Pulsing inner golden-cyan light radiating from inside the 5th crown dome
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF8D6).copy(alpha = 0.55f + 0.30f * auraPulse),
                                Color(0xFF60D5FF).copy(alpha = 0.35f + 0.20f * auraPulse),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.50f, h * 0.48f),
                            radius = w * 0.28f
                        ),
                        radius = w * 0.28f,
                        center = Offset(w * 0.50f, h * 0.48f)
                    )
                }
            }
        }

        // LAYER 2: Studio 3D 24k Gold Crown PNG + SrcAtop clipped diagonal polished gold shimmer sweep
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = desc,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    if (sweepFraction in 0f..1f) {
                        val w = this.size.width
                        val h = this.size.height
                        val sweepX = -w * 0.45f + (w * 1.90f) * sweepFraction
                        val bandW = w * 0.34f
                        val intensity = if (isOwner) 0.58f else if (level == 5L) 0.52f else 0.44f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFFFE082).copy(alpha = intensity * 0.48f),
                                    Color(0xFFFFFDF0).copy(alpha = intensity),
                                    Color(0xFFFFE082).copy(alpha = intensity * 0.48f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - bandW, 0f),
                                end = Offset(sweepX + bandW, h)
                            ),
                            blendMode = BlendMode.SrcAtop
                        )
                    }
                }
        )

        // LAYER 3 (ON TOP): Distinct Per-Level Royal Gems & Level 5 Radiant Inner Starburst Core!
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            when {
                isOwner -> {
                    // Delicate twinkling diamond glint on the Owner Crown's jewel star
                    if (sweepFraction in 0.22f..0.78f) {
                        val localT = ((sweepFraction - 0.22f) / 0.56f).coerceIn(0f, 1f)
                        val sparkleAlpha = sin(localT * PI).toFloat() * 0.95f
                        if (sparkleAlpha > 0.06f) {
                            drawFourPointStar(
                                cx = w * 0.50f,
                                cy = h * 0.68f,
                                outerRadius = h * (0.15f + 0.05f * sparkleAlpha),
                                color = Color.White.copy(alpha = sparkleAlpha)
                            )
                        }
                    }
                }

                level == 1L -> {
                    // Lv.1 Signature: Single crisp Turquoise-Sky cabochon jewel mounted center-band
                    drawInlaidGem(
                        cx = w * 0.50f,
                        cy = h * 0.72f,
                        radius = h * 0.095f,
                        coreColor = Color(0xFF4FC3F7),
                        rimColor = Color(0xFF01579B),
                        highlightColor = Color(0xFFE1F5FE)
                    )
                }

                level == 2L -> {
                    // Lv.2 Signature: Twin Emerald jewels flanking a polished gold center bead
                    drawInlaidGem(
                        cx = w * 0.35f,
                        cy = h * 0.72f,
                        radius = h * 0.085f,
                        coreColor = Color(0xFF00E676),
                        rimColor = Color(0xFF005B2E),
                        highlightColor = Color(0xFFB9F6CA)
                    )
                    drawInlaidGem(
                        cx = w * 0.65f,
                        cy = h * 0.72f,
                        radius = h * 0.085f,
                        coreColor = Color(0xFF00E676),
                        rimColor = Color(0xFF005B2E),
                        highlightColor = Color(0xFFB9F6CA)
                    )
                    drawCircle(
                        color = Color(0xFFFFF6C7),
                        radius = h * 0.052f,
                        center = Offset(w * 0.50f, h * 0.72f)
                    )
                }

                level == 3L -> {
                    // Lv.3 Signature: Royal Triple Crimson-Ruby gems inlaid along the crown band
                    drawInlaidGem(
                        cx = w * 0.31f,
                        cy = h * 0.70f,
                        radius = h * 0.072f,
                        coreColor = Color(0xFFFF1744),
                        rimColor = Color(0xFF7F0019),
                        highlightColor = Color(0xFFFFCDD2)
                    )
                    drawInlaidGem(
                        cx = w * 0.50f,
                        cy = h * 0.70f,
                        radius = h * 0.092f,
                        coreColor = Color(0xFFFF1744),
                        rimColor = Color(0xFF7F0019),
                        highlightColor = Color(0xFFFFEBEE)
                    )
                    drawInlaidGem(
                        cx = w * 0.69f,
                        cy = h * 0.70f,
                        radius = h * 0.072f,
                        coreColor = Color(0xFFFF1744),
                        rimColor = Color(0xFF7F0019),
                        highlightColor = Color(0xFFFFCDD2)
                    )
                }

                level == 4L -> {
                    // Lv.4 Signature: Amethyst center band gem + sparkling white diamond on the top crest
                    drawInlaidGem(
                        cx = w * 0.50f,
                        cy = h * 0.84f,
                        radius = h * 0.088f,
                        coreColor = Color(0xFFD500F9),
                        rimColor = Color(0xFF4A0072),
                        highlightColor = Color(0xFFF3E5F5)
                    )
                    val tipAlpha = 0.65f + 0.35f * auraPulse
                    drawFourPointStar(
                        cx = w * 0.50f,
                        cy = h * 0.14f,
                        outerRadius = h * (0.11f + 0.03f * auraPulse),
                        color = Color.White.copy(alpha = tipAlpha)
                    )
                }

                level == 5L -> {
                    // Lv.5 Signature INSIDE THE CROWN:
                    // Faceted Royal Diamond Medallion set directly in the center heart of the crown
                    // with a gold bezel + pulsing white-cyan diamond starburst!
                    val heartX = w * 0.50f
                    val heartY = h * 0.50f
                    val diamondR = h * 0.175f

                    // Golden royal bezel diamond frame inside the crown
                    val diamondBezel = Path().apply {
                        moveTo(heartX, heartY - diamondR * 1.18f)
                        lineTo(heartX + diamondR * 0.98f, heartY)
                        lineTo(heartX, heartY + diamondR * 1.18f)
                        lineTo(heartX - diamondR * 0.98f, heartY)
                        close()
                    }
                    drawPath(
                        path = diamondBezel,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFF5B8), Color(0xFFD48B00))
                        )
                    )

                    // Inner faceted luminous diamond-sapphire crystal
                    val innerDiamond = Path().apply {
                        moveTo(heartX, heartY - diamondR * 0.90f)
                        lineTo(heartX + diamondR * 0.72f, heartY)
                        lineTo(heartX, heartY + diamondR * 0.90f)
                        lineTo(heartX - diamondR * 0.72f, heartY)
                        close()
                    }
                    drawPath(
                        path = innerDiamond,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF),
                                Color(0xFF80E5FF),
                                Color(0xFF1565FF)
                            ),
                            center = Offset(heartX - diamondR * 0.12f, heartY - diamondR * 0.16f),
                            radius = diamondR * 1.1f
                        )
                    )
                    drawPath(
                        path = innerDiamond,
                        color = Color(0xFFFFE082).copy(alpha = 0.85f),
                        style = Stroke(width = (h * 0.025f).coerceAtLeast(0.8f))
                    )

                    // Pulsing radiant 4-point diamond star shining right from the inner centerpiece
                    drawFourPointStar(
                        cx = heartX,
                        cy = heartY,
                        outerRadius = h * (0.14f + 0.06f * auraPulse),
                        color = Color.White.copy(alpha = 0.78f + 0.22f * auraPulse)
                    )

                    // Secondary crisp twinkle at the top imperial cross
                    if (sweepFraction in 0.18f..0.82f) {
                        val localT = ((sweepFraction - 0.18f) / 0.64f).coerceIn(0f, 1f)
                        val crossGlint = sin(localT * PI).toFloat() * 0.92f
                        if (crossGlint > 0.08f) {
                            drawFourPointStar(
                                cx = w * 0.50f,
                                cy = h * 0.10f,
                                outerRadius = h * 0.11f,
                                color = Color(0xFFFFFBE6).copy(alpha = crossGlint)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawInlaidGem(
    cx: Float,
    cy: Float,
    radius: Float,
    coreColor: Color,
    rimColor: Color,
    highlightColor: Color
) {
    // Subtle gold bezel setting
    drawCircle(
        color = Color(0xFF7D4E00),
        radius = radius * 1.24f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFFFFE082),
        radius = radius * 1.10f,
        center = Offset(cx, cy)
    )
    // Glossy faceted jewel body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlightColor, coreColor, rimColor),
            center = Offset(cx - radius * 0.28f, cy - radius * 0.28f),
            radius = radius * 1.25f
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
    // Specular pinpoint highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = radius * 0.28f,
        center = Offset(cx - radius * 0.28f, cy - radius * 0.30f)
    )
}

private fun DrawScope.drawFourPointStar(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    color: Color
) {
    val inner = outerRadius * 0.24f
    val star = Path().apply {
        moveTo(cx, cy - outerRadius)
        lineTo(cx + inner, cy - inner)
        lineTo(cx + outerRadius, cy)
        lineTo(cx + inner, cy + inner)
        lineTo(cx, cy + outerRadius)
        lineTo(cx - inner, cy + inner)
        lineTo(cx - outerRadius, cy)
        lineTo(cx - inner, cy - inner)
        close()
    }
    drawPath(path = star, color = color)
}
