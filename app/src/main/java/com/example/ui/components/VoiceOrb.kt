package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.voice.VoiceState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SiriVoiceOrb(
    voiceState: VoiceState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_transition")

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.LISTENING -> 2800
                    VoiceState.PROCESSING -> 1800
                    VoiceState.SPEAKING -> 2400
                    VoiceState.IDLE -> 9000
                },
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (voiceState == VoiceState.IDLE) 2200 else 750,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val animatedRms by animateFloatAsState(
        targetValue = when (voiceState) {
            VoiceState.LISTENING -> (0.25f + rmsLevel * 0.75f).coerceIn(0f, 1f)
            VoiceState.SPEAKING -> 0.55f
            VoiceState.PROCESSING -> 0.4f
            VoiceState.IDLE -> 0.08f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "orb_rms"
    )

    val orbScale = when (voiceState) {
        VoiceState.LISTENING -> 1f + animatedRms * 0.14f
        VoiceState.SPEAKING -> pulse * 1.04f
        VoiceState.PROCESSING -> 1.02f
        VoiceState.IDLE -> pulse * 0.99f
    }

    val ringColors = when (voiceState) {
        VoiceState.LISTENING -> listOf(PlasmaMagenta, NeonViolet, CyberTeal, PlasmaMagenta)
        VoiceState.SPEAKING -> listOf(CyberTeal, NeonViolet, PlasmaMagenta, CyberTeal)
        VoiceState.PROCESSING -> listOf(NeonViolet, CyberTeal, DeepViolet, NeonViolet)
        VoiceState.IDLE -> listOf(DeepViolet, NeonViolet.copy(alpha = 0.75f), DeepViolet)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .testTag("voice_orb_button")
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .scale(orbScale)
        ) {
            val radius = this.size.minDimension / 2f
            if (radius <= 1f) return@Canvas
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonViolet.copy(alpha = 0.25f + animatedRms * 0.35f),
                        DeepViolet.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Rotating Siri plasma wave ring
            rotate(degrees = rotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(colors = ringColors, center = center),
                    radius = radius * 0.78f,
                    center = center,
                    style = Stroke(
                        width = (4.dp.toPx() + animatedRms * 6.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Counter-rotating harmonic energy arc
            rotate(degrees = -rotation * 1.4f, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            CyberTeal.copy(alpha = 0.35f + animatedRms * 0.45f),
                            Color.Transparent,
                            PlasmaMagenta.copy(alpha = 0.35f + animatedRms * 0.45f)
                        ),
                        center = center
                    ),
                    radius = radius * 0.87f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Audio-reactive orbital particles
            if (voiceState != VoiceState.IDLE) {
                val count = 12
                for (i in 0 until count) {
                    val angleRad = Math.toRadians((i * (360.0 / count)) + rotation * 0.8)
                    val orbit = radius * (0.83f + 0.08f * sin(angleRad * 2 + rotation * 0.04).toFloat() * animatedRms)
                    val px = center.x + (orbit * cos(angleRad)).toFloat()
                    val py = center.y + (orbit * sin(angleRad)).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) CyberTeal else PlasmaMagenta,
                        radius = (2.dp.toPx() + animatedRms * 2.5.dp.toPx()),
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Core Dark GPT Logo Emblem Button
        val innerSize = size * 0.64f
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(NeonViolet.copy(alpha = 0.8f), CyberTeal.copy(alpha = 0.6f))
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = NeonViolet),
                    onClick = onClick
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.dark_gpt_logo),
                contentDescription = stringResource(id = R.string.mic_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(innerSize)
            )
        }
    }
}
