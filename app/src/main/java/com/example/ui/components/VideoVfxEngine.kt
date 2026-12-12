package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VfxMotionPreset(val label: String) {
    KEN_BURNS("Ken Burns"),
    NEON_PULSE("Beat Pulse"),
    CINEMA_PAN("Dolly Pan"),
    GLITCH_SHAKE("Glitch Shake"),
    HOLOGRAM("Hologram"),
    STATIC("Static")
}

enum class VfxColorGrade(val label: String) {
    ORIGINAL("Natural"),
    CYBER_PURPLE("Cyber Purple"),
    VAPORWAVE("Vaporwave"),
    OBSIDIAN_NOIR("Noir B&W"),
    GOLDEN_CINEMA("Golden Film"),
    INFRARED("Thermal")
}

enum class VfxOverlayEffect(val label: String, val accent: Color) {
    NEON_RAIN("Neon Rain", Color(0xFF9E47FF)),
    CYBER_EMBERS("Sparks & Embers", Color(0xFFFF6EC7)),
    STARFIELD("Cosmic Stars", Color(0xFF00E5FF)),
    LASER_SCAN("Laser Scan", Color(0xFF4ADE80)),
    LIGHTNING("Lightning Arcs", Color(0xFFB388FF)),
    HUD_MATRIX("Sci-Fi HUD", Color(0xFF00E5FF)),
    VHS_GLITCH("VHS Glitch", Color(0xFFFF4081)),
    CINEMA_BARS("Cinema Bars", Color(0xFFFFD54F))
}

data class VideoVfxConfig(
    val motion: VfxMotionPreset = VfxMotionPreset.KEN_BURNS,
    val colorGrade: VfxColorGrade = VfxColorGrade.ORIGINAL,
    val overlays: Set<VfxOverlayEffect> = setOf(VfxOverlayEffect.CYBER_EMBERS),
    val intensity: Float = 0.78f
) {
    val activeEffectCount: Int
        get() = overlays.size +
            (if (colorGrade != VfxColorGrade.ORIGINAL) 1 else 0) +
            (if (motion != VfxMotionPreset.STATIC) 1 else 0)
}

fun buildVfxColorFilter(grade: VfxColorGrade, intensity: Float): ColorFilter? {
    if (grade == VfxColorGrade.ORIGINAL) return null
    val alpha = intensity.coerceIn(0.2f, 1.0f)
    val matrix = when (grade) {
        VfxColorGrade.ORIGINAL -> return null
        VfxColorGrade.CYBER_PURPLE -> ColorMatrix(
            floatArrayOf(
                1f + 0.18f * alpha, 0f, 0.22f * alpha, 0f, 8f * alpha,
                0f, 1f - 0.14f * alpha, 0.08f * alpha, 0f, 0f,
                0.25f * alpha, 0.05f * alpha, 1f + 0.35f * alpha, 0f, 18f * alpha,
                0f, 0f, 0f, 1f, 0f
            )
        )
        VfxColorGrade.VAPORWAVE -> ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0.25f * alpha, 0f, 14f * alpha,
                0f, 1.05f, 0.22f * alpha, 0f, 6f * alpha,
                0.18f * alpha, 0.25f * alpha, 1.25f, 0f, 20f * alpha,
                0f, 0f, 0f, 1f, 0f
            )
        )
        VfxColorGrade.OBSIDIAN_NOIR -> {
            val bw = ColorMatrix().apply { setToSaturation(1f - 0.92f * alpha) }
            val contrast = 1f + 0.28f * alpha
            val shift = -22f * alpha
            val contrastMatrix = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, shift,
                    0f, contrast, 0f, 0f, shift,
                    0f, 0f, contrast, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            bw.timesAssign(contrastMatrix)
            bw
        }
        VfxColorGrade.GOLDEN_CINEMA -> ColorMatrix(
            floatArrayOf(
                1f + 0.24f * alpha, 0.12f * alpha, 0f, 0f, 14f * alpha,
                0.06f * alpha, 1f + 0.08f * alpha, 0f, 0f, 6f * alpha,
                0f, 0f, 1f - 0.22f * alpha, 0f, -8f * alpha,
                0f, 0f, 0f, 1f, 0f
            )
        )
        VfxColorGrade.INFRARED -> ColorMatrix(
            floatArrayOf(
                1.35f * alpha, 0.2f, 0f, 0f, 18f * alpha,
                0.1f, 0.65f, 0.35f * alpha, 0f, 0f,
                0f, 0.35f * alpha, 1.3f, 0f, 14f * alpha,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    return ColorFilter.colorMatrix(matrix)
}

@Composable
fun VideoVfxCanvasLayer(
    config: VideoVfxConfig,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "video_vfx_loop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vfx_phase"
    )
    val effectivePhase = if (isPlaying) phase else 0.35f
    val strength = config.intensity.coerceIn(0.2f, 1.0f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // 1. Neon Rain
        if (VfxOverlayEffect.NEON_RAIN in config.overlays) {
            val dropCount = (22 * strength).toInt().coerceAtLeast(8)
            for (i in 0 until dropCount) {
                val xFrac = ((i * 73 + 19) % 100) / 100f
                val speed = 1f + (i % 3) * 0.45f
                val yFrac = ((effectivePhase * speed + (i * 0.17f)) % 1.15f) - 0.1f
                val x = w * xFrac
                val y = h * yFrac
                val len = h * (0.09f + (i % 4) * 0.03f) * strength
                val color = if (i % 2 == 0) NeonViolet else CyberTeal
                drawLine(
                    color = color.copy(alpha = 0.52f * strength),
                    start = Offset(x, y),
                    end = Offset(x - 4f, y + len),
                    strokeWidth = (1.6f + (i % 2)).dp.toPx() * 0.6f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 2. Cyber Sparks & Rising Embers
        if (VfxOverlayEffect.CYBER_EMBERS in config.overlays) {
            val sparkCount = (20 * strength).toInt().coerceAtLeast(8)
            for (i in 0 until sparkCount) {
                val baseX = ((i * 41 + 11) % 94 + 3) / 100f
                val sway = sin((effectivePhase * 2f * PI + i).toDouble()).toFloat() * 14f
                val yProgress = 1f - ((effectivePhase * (0.75f + (i % 3) * 0.25f) + i * 0.13f) % 1f)
                val cx = w * baseX + sway
                val cy = h * yProgress
                val r = (2.5f + (i % 4) * 1.4f) * (0.6f + 0.5f * strength)
                val emberColor = when (i % 3) {
                    0 -> PlasmaMagenta
                    1 -> NeonViolet
                    else -> Color(0xFFFFD54F)
                }
                drawCircle(
                    color = emberColor.copy(alpha = 0.28f * strength),
                    radius = r * 2.4f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = emberColor.copy(alpha = 0.85f * strength),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
        }

        // 3. Cosmic Starfield
        if (VfxOverlayEffect.STARFIELD in config.overlays) {
            val center = Offset(w * 0.5f, h * 0.5f)
            val starCount = (24 * strength).toInt().coerceAtLeast(10)
            for (i in 0 until starCount) {
                val angle = (i * 2.39996f) + effectivePhase * 0.4f
                val radiusFrac = ((effectivePhase * 0.85f + i * 0.09f) % 1f)
                val dist = radiusFrac * (size.minDimension * 0.72f)
                val sx = center.x + cos(angle.toDouble()).toFloat() * dist
                val sy = center.y + sin(angle.toDouble()).toFloat() * dist
                val starSize = (1.2f + radiusFrac * 2.8f) * strength
                drawCircle(
                    color = Color.White.copy(alpha = (0.35f + 0.6f * radiusFrac) * strength),
                    radius = starSize,
                    center = Offset(sx, sy)
                )
            }
        }

        // 4. Laser Scanlines & Sweeping Beam
        if (VfxOverlayEffect.LASER_SCAN in config.overlays) {
            val scanY = h * ((effectivePhase * 1.3f) % 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        CyberTeal.copy(alpha = 0.45f * strength),
                        Color.White.copy(alpha = 0.65f * strength),
                        CyberTeal.copy(alpha = 0.45f * strength),
                        Color.Transparent
                    ),
                    startY = scanY - 26f,
                    endY = scanY + 26f
                ),
                topLeft = Offset(0f, (scanY - 26f).coerceAtLeast(0f)),
                size = Size(w, 52f)
            )
            var y = 0f
            while (y < h) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.16f * strength),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += 8f
            }
        }

        // 5. Electric Lightning Arcs
        if (VfxOverlayEffect.LIGHTNING in config.overlays) {
            val flicker = if (sin(effectivePhase * 22.0) > 0.1) 1f else 0.35f
            val boltAlpha = 0.72f * strength * flicker
            val path = Path().apply {
                val startX = w * (0.15f + 0.7f * ((effectivePhase * 3f) % 1f))
                moveTo(startX, 0f)
                lineTo(startX + w * 0.06f, h * 0.22f)
                lineTo(startX - w * 0.05f, h * 0.46f)
                lineTo(startX + w * 0.07f, h * 0.72f)
                lineTo(startX - w * 0.02f, h)
            }
            drawPath(
                path = path,
                color = NeonViolet.copy(alpha = boltAlpha * 0.45f),
                style = Stroke(width = 10f * strength, cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = Color(0xFFEBD4FF).copy(alpha = boltAlpha),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
        }

        // 6. Sci-Fi HUD & Matrix Corner Reticles
        if (VfxOverlayEffect.HUD_MATRIX in config.overlays) {
            val hudColor = CyberTeal.copy(alpha = 0.72f * strength)
            val corner = 26f
            val pad = 16f
            // Top-left bracket
            drawLine(hudColor, Offset(pad, pad), Offset(pad + corner, pad), 3f)
            drawLine(hudColor, Offset(pad, pad), Offset(pad, pad + corner), 3f)
            // Top-right bracket
            drawLine(hudColor, Offset(w - pad, pad), Offset(w - pad - corner, pad), 3f)
            drawLine(hudColor, Offset(w - pad, pad), Offset(w - pad, pad + corner), 3f)
            // Bottom-left bracket
            drawLine(hudColor, Offset(pad, h - pad), Offset(pad + corner, h - pad), 3f)
            drawLine(hudColor, Offset(pad, h - pad), Offset(pad, h - pad - corner), 3f)
            // Bottom-right bracket
            drawLine(hudColor, Offset(w - pad, h - pad), Offset(w - pad - corner, h - pad), 3f)
            drawLine(hudColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - corner), 3f)
            // Rotating center reticle arc
            drawCircle(
                color = hudColor.copy(alpha = 0.25f * strength),
                radius = size.minDimension * 0.16f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = 2f)
            )
        }

        // 7. VHS Glitch Chromatic Strips
        if (VfxOverlayEffect.VHS_GLITCH in config.overlays) {
            val barCount = 4
            for (i in 0 until barCount) {
                val barY = h * (((effectivePhase * (1.2f + i * 0.3f) + i * 0.23f) % 1f))
                val barH = (4f + (i % 3) * 5f) * strength
                val tint = if (i % 2 == 0) PlasmaMagenta else CyberTeal
                drawRect(
                    color = tint.copy(alpha = 0.28f * strength),
                    topLeft = Offset(0f, barY),
                    size = Size(w, barH)
                )
            }
        }

        // 8. Anamorphic Cinema Bars + Vignette
        if (VfxOverlayEffect.CINEMA_BARS in config.overlays) {
            val barHeight = h * 0.11f * (0.6f + 0.4f * strength)
            drawRect(Color.Black.copy(alpha = 0.92f), Offset.Zero, Size(w, barHeight))
            drawRect(Color.Black.copy(alpha = 0.92f), Offset(0f, h - barHeight), Size(w, barHeight))
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f * strength)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = size.maxDimension * 0.65f
                )
            )
        }
    }
}

@Composable
fun VideoVfxMixerPanel(
    vfxConfig: VideoVfxConfig,
    onChangeConfig: (VideoVfxConfig) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    var activeGroup by rememberSaveable { mutableStateOf(0) } // 0: Overlays, 1: Color, 2: Motion

    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = PlasmaMagenta,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "VFX & Live Effects Studio",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SilverText
                        )
                        Text(
                            text = "${vfxConfig.activeEffectCount} active • ${vfxConfig.colorGrade.label} • ${vfxConfig.motion.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTeal
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (vfxConfig.overlays.isNotEmpty() || vfxConfig.colorGrade != VfxColorGrade.ORIGINAL) {
                        TextButton(
                            onClick = {
                                onChangeConfig(
                                    vfxConfig.copy(
                                        overlays = emptySet(),
                                        colorGrade = VfxColorGrade.ORIGINAL,
                                        motion = VfxMotionPreset.STATIC
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.ClearAll, contentDescription = "Reset VFX", tint = MutedSilver, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", color = MutedSilver, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    TextButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle VFX panel",
                            tint = NeonViolet
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(0, "Particle VFX (${vfxConfig.overlays.size})", Icons.Rounded.AutoFixHigh),
                            Triple(1, "Color LUT", Icons.Rounded.ColorLens),
                            Triple(2, "Camera Motion", Icons.Rounded.MovieFilter)
                        ).forEach { (idx, title, icon) ->
                            val selected = activeGroup == idx
                            FilterChip(
                                selected = selected,
                                onClick = { activeGroup = idx },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = { Text(title, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepViolet.copy(alpha = 0.55f),
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = CyberTeal,
                                    containerColor = DarkSurfaceElevated,
                                    labelColor = MutedSilver,
                                    iconColor = MutedSilver
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = DarkOutline,
                                    selectedBorderColor = NeonViolet
                                )
                            )
                        }
                    }

                    when (activeGroup) {
                        0 -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VfxOverlayEffect.entries.forEach { effect ->
                                    val enabled = effect in vfxConfig.overlays
                                    FilterChip(
                                        selected = enabled,
                                        onClick = {
                                            val next = if (enabled) {
                                                vfxConfig.overlays - effect
                                            } else {
                                                vfxConfig.overlays + effect
                                            }
                                            onChangeConfig(vfxConfig.copy(overlays = next))
                                        },
                                        label = { Text(effect.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = effect.accent.copy(alpha = 0.24f),
                                            selectedLabelColor = effect.accent,
                                            containerColor = DarkSurfaceElevated,
                                            labelColor = MutedSilver
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = enabled,
                                            borderColor = DarkOutline,
                                            selectedBorderColor = effect.accent
                                        )
                                    )
                                }
                            }
                        }

                        1 -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VfxColorGrade.entries.forEach { grade ->
                                    val selected = vfxConfig.colorGrade == grade
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onChangeConfig(vfxConfig.copy(colorGrade = grade)) },
                                        label = { Text(grade.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PlasmaMagenta.copy(alpha = 0.22f),
                                            selectedLabelColor = PlasmaMagenta,
                                            containerColor = DarkSurfaceElevated,
                                            labelColor = MutedSilver
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = DarkOutline,
                                            selectedBorderColor = PlasmaMagenta
                                        )
                                    )
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VfxMotionPreset.entries.forEach { motion ->
                                    val selected = vfxConfig.motion == motion
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onChangeConfig(vfxConfig.copy(motion = motion)) },
                                        label = { Text(motion.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CyberTeal.copy(alpha = 0.22f),
                                            selectedLabelColor = CyberTeal,
                                            containerColor = DarkSurfaceElevated,
                                            labelColor = MutedSilver
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = DarkOutline,
                                            selectedBorderColor = CyberTeal
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BlurOn,
                            contentDescription = null,
                            tint = NeonViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Intensity ${(vfxConfig.intensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverText,
                            modifier = Modifier.width(92.dp)
                        )
                        Slider(
                            value = vfxConfig.intensity,
                            onValueChange = { onChangeConfig(vfxConfig.copy(intensity = it)) },
                            valueRange = 0.2f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = PlasmaMagenta,
                                activeTrackColor = NeonViolet,
                                inactiveTrackColor = DarkSurfaceBright
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
