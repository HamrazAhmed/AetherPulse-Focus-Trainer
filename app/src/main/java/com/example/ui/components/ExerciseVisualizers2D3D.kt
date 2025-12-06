package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.feedback.AmbientMusicPlayer
import com.example.core.feedback.RelaxSoundPreset
import com.example.ui.theme.AccentFlame
import com.example.ui.theme.GameCyan
import com.example.ui.theme.GameGold
import com.example.ui.theme.GameLavender
import com.example.ui.theme.TabularNumericStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class BreathingVisualizerMode(val label: String, val tag: String) {
    TORUS_3D("3D Torus Sphere", "3D"),
    LOTUS_MANDALA_3D("3D Sacred Lotus", "3D"),
    AURORA_OCEAN_2D("2D Aurora Tide", "2D")
}

enum class FocusVisualizerMode(val label: String, val tag: String) {
    GYRO_CORE_3D("3D Gyro Core", "3D"),
    WARP_TUNNEL_3D("3D Warp Gate", "3D"),
    HARMONIC_RIBBON_2D("2D Lissajous", "2D")
}

/**
 * Live Speed Escalation / Overdrive Badge displayed in challenges, exercises, and arena.
 */
@Composable
fun SpeedEscalationBadge(
    speedMultiplier: Float,
    modifier: Modifier = Modifier
) {
    val isOverdrive = speedMultiplier >= 1.45f
    val badgeColor = if (isOverdrive) GameGold else GameCyan
    val tierText = if (isOverdrive) {
        String.format(Locale.US, "OVERDRIVE x%.2f", speedMultiplier)
    } else {
        String.format(Locale.US, "SPEED x%.2f", speedMultiplier)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = badgeColor.copy(alpha = 0.16f),
        modifier = modifier
            .border(1.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = tierText,
                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = badgeColor
            )
        }
    }
}

/**
 * Compact 1-tap Relaxing Soundscape selector pill bar that can be embedded in any Exercise,
 * Challenge, or Dashboard screen.
 */
@Composable
fun RelaxSoundQuickBar(
    musicPlayer: AmbientMusicPlayer,
    modifier: Modifier = Modifier
) {
    val playback by musicPlayer.state.collectAsState()
    val activePreset = if (playback.isPlaying) playback.activeRelaxPreset else RelaxSoundPreset.OFF

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "RELAXATION SOUNDSCAPES",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(RelaxSoundPreset.entries) { preset ->
                val isSelected = activePreset == preset
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { musicPlayer.selectRelaxPreset(preset) }
                        .testTag("relax_preset_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (preset == RelaxSoundPreset.OFF) Icons.AutoMirrored.Filled.VolumeOff else Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VisualizerModeSelectorBar(
    options: List<Pair<String, String>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, (label, _) ->
            val isSel = index == selectedIndex
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = if (isSel) 1.5.dp else 1.dp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(index) }
                    .testTag("visualizer_mode_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = null,
                        tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium),
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * High-craft 60fps 2D & 3D Breathing Visualizer Canvas with speed/harmonic reactivity.
 */
@Composable
fun BreathingVisualizer2D3DCanvas(
    mode: BreathingVisualizerMode,
    breathScale: Float,
    phaseLabel: String,
    modifier: Modifier = Modifier,
    speedMultiplier: Float = 1.0f
) {
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                timeSec += dt * speedMultiplier.coerceIn(0.8f, 2.6f)
            }
        }
    }

    val phaseAccent = when {
        phaseLabel.contains("HOLD", ignoreCase = true) -> GameGold
        phaseLabel.contains("EXHALE", ignoreCase = true) || phaseLabel.contains("OUT", ignoreCase = true) -> GameLavender
        else -> GameCyan
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val baseRadius = size.minDimension * 0.34f * breathScale.coerceIn(0.42f, 1.15f)

        // Subtle volumetric radial aura behind all modes
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    phaseAccent.copy(alpha = 0.28f),
                    GameLavender.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 1.65f
            ),
            radius = baseRadius * 1.65f,
            center = Offset(cx, cy)
        )

        // Orbiting 3D Prana Satellites around outer rim
        val satCount = 8
        for (sat in 0 until satCount) {
            val satAngle = timeSec * 0.9f + (sat.toFloat() / satCount) * 2f * PI.toFloat()
            val satR = baseRadius * 1.18f
            val sx = cx + satR * cos(satAngle)
            val sy = cy + satR * sin(satAngle) * 0.65f
            drawCircle(
                color = GameGold.copy(alpha = 0.55f),
                radius = 3.2.dp.toPx(),
                center = Offset(sx, sy)
            )
        }

        when (mode) {
            BreathingVisualizerMode.TORUS_3D -> {
                val rotX = timeSec * 0.55f + breathScale * 0.35f
                val rotY = timeSec * 0.72f
                val cosX = cos(rotX)
                val sinX = sin(rotX)
                val cosY = cos(rotY)
                val sinY = sin(rotY)

                val majorR = baseRadius * 0.78f
                val minorR = baseRadius * 0.34f
                val fov = size.minDimension * 1.35f

                val uSteps = 26
                val vSteps = 14
                for (uIdx in 0 until uSteps) {
                    val u = (uIdx.toFloat() / uSteps) * 2f * PI.toFloat()
                    val cosU = cos(u)
                    val sinU = sin(u)
                    var prevScreen: Offset? = null

                    for (vIdx in 0..vSteps) {
                        val v = (vIdx.toFloat() / vSteps) * 2f * PI.toFloat()
                        val rRing = majorR + minorR * cos(v)
                        val x0 = rRing * cosU
                        val y0 = rRing * sinU
                        val z0 = minorR * sin(v)

                        val x1 = x0 * cosY + z0 * sinY
                        val z1 = -x0 * sinY + z0 * cosY
                        val y2 = y0 * cosX - z1 * sinX
                        val z2 = y0 * sinX + z1 * cosX

                        val perspective = fov / (fov + z2 + baseRadius * 0.5f).coerceAtLeast(60f)
                        val sx = cx + x1 * perspective
                        val sy = cy + y2 * perspective
                        val pt = Offset(sx, sy)

                        val depthAlpha = ((z2 / (majorR + minorR) + 1f) * 0.5f).coerceIn(0.15f, 0.95f)
                        if (prevScreen != null) {
                            drawLine(
                                color = phaseAccent.copy(alpha = depthAlpha * 0.56f),
                                start = prevScreen,
                                end = pt,
                                strokeWidth = (1.7f * perspective).dp.toPx()
                            )
                        }
                        prevScreen = pt

                        if (vIdx % 2 == 0) {
                            drawCircle(
                                color = if (vIdx % 4 == 0) Color.White.copy(alpha = depthAlpha) else phaseAccent.copy(alpha = depthAlpha),
                                radius = (2.7f * perspective).dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                drawCircle(
                    color = phaseAccent.copy(alpha = 0.38f),
                    radius = baseRadius * 0.28f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.94f),
                    radius = baseRadius * 0.11f,
                    center = Offset(cx, cy)
                )
            }

            BreathingVisualizerMode.LOTUS_MANDALA_3D -> {
                val layers = 4
                val tilt = 0.68f + 0.22f * sin(timeSec * 0.6f)
                for (layer in 0 until layers) {
                    val petals = 8 + layer * 4
                    val layerR = baseRadius * (0.48f + layer * 0.20f)
                    val dir = if (layer % 2 == 0) 1f else -1f
                    val rot = timeSec * 0.38f * dir + layer * 0.4f
                    val layerColor = when (layer % 3) {
                        0 -> GameCyan
                        1 -> phaseAccent
                        else -> GameLavender
                    }

                    val path = Path()
                    val segments = 96
                    for (s in 0..segments) {
                        val theta = (s.toFloat() / segments) * 2f * PI.toFloat()
                        val petalWave = 0.72f + 0.28f * cos(petals * (theta - rot))
                        val r = layerR * petalWave
                        val x = cx + r * cos(theta)
                        val y = cy + r * sin(theta) * tilt
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path = path, color = layerColor.copy(alpha = 0.18f))
                    drawPath(
                        path = path,
                        color = layerColor.copy(alpha = 0.80f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                val goldenAngle = 2.3999631f
                val seeds = 60
                for (i in 1..seeds) {
                    val frac = i.toFloat() / seeds
                    val r = baseRadius * 0.64f * sqrt(frac)
                    val angle = i * goldenAngle + timeSec * 0.55f
                    val sx = cx + r * cos(angle)
                    val sy = cy + r * sin(angle) * tilt
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - frac * 0.65f)),
                        radius = (3.2f - frac * 1.6f).dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }

            BreathingVisualizerMode.AURORA_OCEAN_2D -> {
                val sunY = cy + (0.75f - breathScale) * size.height * 0.22f
                drawCircle(
                    color = phaseAccent.copy(alpha = 0.34f),
                    radius = baseRadius * 0.88f,
                    center = Offset(cx, sunY)
                )
                drawCircle(
                    color = phaseAccent,
                    radius = baseRadius * 0.58f,
                    center = Offset(cx, sunY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = baseRadius * 0.22f,
                    center = Offset(cx, sunY)
                )

                for (wIdx in 0..4) {
                    val wavePath = Path()
                    val baseLineY = cy + size.height * (0.03f + wIdx * 0.048f)
                    val amp = (12f + wIdx * 5.5f) * breathScale
                    val freq = 1.6f + wIdx * 0.42f
                    val speed = (1.15f - wIdx * 0.16f) * timeSec
                    val steps = 44
                    for (s in 0..steps) {
                        val nx = s.toFloat() / steps
                        val x = nx * size.width
                        val y = baseLineY + sin(nx * PI.toFloat() * 2f * freq + speed) * amp
                        if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    val waveColor = when (wIdx % 3) {
                        0 -> GameCyan
                        1 -> GameLavender
                        else -> GameGold
                    }
                    drawPath(
                        path = wavePath,
                        color = waveColor.copy(alpha = (0.78f - wIdx * 0.12f).coerceAtLeast(0.18f)),
                        style = Stroke(width = (3.5f - wIdx * 0.45f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

/**
 * High-craft 60fps 2D & 3D Focus Visualizer Canvas with periodic speed reactivity.
 */
@Composable
fun FocusVisualizer2D3DCanvas(
    mode: FocusVisualizerMode,
    normX: Float,
    normY: Float,
    pulseFraction: Float,
    modifier: Modifier = Modifier,
    speedMultiplier: Float = 1.0f
) {
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                timeSec += dt * speedMultiplier.coerceIn(0.8f, 2.8f)
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val centerX = w * 0.5f
        val centerY = h * 0.5f
        val targetX = centerX + normX * (w * 0.36f)
        val targetY = centerY + normY * (h * 0.32f)
        val isOverdrive = speedMultiplier >= 1.35f

        when (mode) {
            FocusVisualizerMode.GYRO_CORE_3D -> {
                val ringBaseR = 56.dp.toPx()
                val ringCount = if (isOverdrive) 4 else 3
                for (ringIdx in 0 until ringCount) {
                    val r = ringBaseR * (0.70f + ringIdx * 0.26f)
                    val rx = timeSec * (1.15f + ringIdx * 0.35f) + ringIdx * 1.05f
                    val ry = timeSec * (0.90f - ringIdx * 0.18f) + ringIdx * 0.7f
                    val cosX = cos(rx)
                    val sinX = sin(rx)
                    val cosY = cos(ry)
                    val sinY = sin(ry)

                    val path = Path()
                    val segs = 48
                    for (s in 0..segs) {
                        val a = (s.toFloat() / segs) * 2f * PI.toFloat()
                        val x0 = r * cos(a)
                        val y0 = r * sin(a)
                        val x1 = x0 * cosY
                        val z1 = -x0 * sinY
                        val y2 = y0 * cosX - z1 * sinX
                        val sx = targetX + x1
                        val sy = targetY + y2
                        if (s == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                    }
                    path.close()
                    val ringColor = when (ringIdx) {
                        0 -> GameCyan
                        1 -> GameLavender
                        2 -> GameGold
                        else -> AccentFlame
                    }
                    drawPath(
                        path = path,
                        color = ringColor.copy(alpha = (0.76f - ringIdx * 0.13f).coerceAtLeast(0.25f)),
                        style = Stroke(width = (2.8f - ringIdx * 0.4f).dp.toPx())
                    )
                }

                // Orbiting 3D electrons
                for (e in 0..3) {
                    val ea = timeSec * 2.4f + e * (PI.toFloat() * 0.5f)
                    val ex = targetX + cos(ea) * ringBaseR * 1.15f
                    val ey = targetY + sin(ea * 1.3f) * ringBaseR * 0.75f
                    drawCircle(
                        color = if (e % 2 == 0) GameGold else GameCyan,
                        radius = 3.5.dp.toPx(),
                        center = Offset(ex, ey)
                    )
                }

                drawCircle(
                    color = (if (isOverdrive) GameGold else GameCyan).copy(alpha = 0.25f + 0.14f * pulseFraction),
                    radius = 30.dp.toPx(),
                    center = Offset(targetX, targetY)
                )
                drawCircle(
                    color = if (isOverdrive) GameGold else GameCyan,
                    radius = 13.dp.toPx(),
                    center = Offset(targetX, targetY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.5.dp.toPx(),
                    center = Offset(targetX, targetY)
                )
            }

            FocusVisualizerMode.WARP_TUNNEL_3D -> {
                val gates = 8
                for (g in 0 until gates) {
                    val depth = ((g.toFloat() / gates) + (timeSec * 0.26f)) % 1f
                    val radius = size.minDimension * 0.48f * depth
                    val gateCenterX = targetX + (centerX - targetX) * depth
                    val gateCenterY = targetY + (centerY - targetY) * depth
                    val hexPath = Path()
                    for (v in 0..6) {
                        val angle = (v.toFloat() / 6f) * 2f * PI.toFloat() + depth * 0.75f
                        val vx = gateCenterX + radius * cos(angle)
                        val vy = gateCenterY + radius * sin(angle)
                        if (v == 0) hexPath.moveTo(vx, vy) else hexPath.lineTo(vx, vy)
                    }
                    hexPath.close()
                    val alpha = (1f - depth).coerceIn(0.12f, 0.88f)
                    val gColor = when {
                        isOverdrive && g % 3 == 0 -> GameGold
                        g % 2 == 0 -> GameCyan
                        else -> GameLavender
                    }
                    drawPath(
                        path = hexPath,
                        color = gColor.copy(alpha = alpha * 0.68f),
                        style = Stroke(width = (1.6f + (1f - depth) * 2.2f).dp.toPx())
                    )
                }

                drawCircle(color = GameCyan.copy(alpha = 0.36f), radius = 25.dp.toPx(), center = Offset(targetX, targetY))
                drawCircle(color = GameGold, radius = 11.5.dp.toPx(), center = Offset(targetX, targetY))
                drawCircle(color = Color.White, radius = 4.8.dp.toPx(), center = Offset(targetX, targetY))
            }

            FocusVisualizerMode.HARMONIC_RIBBON_2D -> {
                val ribbonPath = Path()
                val trailSteps = 90
                for (s in 0..trailSteps) {
                    val t = timeSec - (trailSteps - s) * 0.022f
                    val lx = centerX + sin(t * 1.35f) * (w * 0.33f)
                    val ly = centerY + sin(t * 1.95f + 0.8f) * (h * 0.27f)
                    if (s == 0) ribbonPath.moveTo(lx, ly) else ribbonPath.lineTo(lx, ly)
                }
                drawPath(
                    path = ribbonPath,
                    color = (if (isOverdrive) GameGold else GameLavender).copy(alpha = 0.42f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )

                drawCircle(color = GameCyan.copy(alpha = 0.28f), radius = 32.dp.toPx(), center = Offset(targetX, targetY))
                drawCircle(color = GameCyan, radius = 13.dp.toPx(), center = Offset(targetX, targetY))
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(targetX, targetY))
            }
        }
    }
}

private data class CelebrationSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val sizeDp: Float,
    val color: Color,
    var angle: Float,
    val spinSpeed: Float
)

/**
 * 60fps Grand Winning Celebration Confetti & Firework Spark Overlay ("make it like a winning").
 */
@Composable
fun VictoryConfettiCanvas(
    modifier: Modifier = Modifier
) {
    val palette = remember {
        listOf(
            GameGold,
            GameCyan,
            GameLavender,
            Color(0xFF10B981),
            Color(0xFFF472B6),
            Color.White
        )
    }

    val sparks = remember {
        List(75) { idx ->
            val fromLeft = idx % 2 == 0
            CelebrationSpark(
                x = if (fromLeft) Random.nextFloat() * 0.35f else 0.65f + Random.nextFloat() * 0.35f,
                y = -0.05f - Random.nextFloat() * 0.65f,
                vx = (Random.nextFloat() - 0.5f) * 0.22f,
                vy = 0.18f + Random.nextFloat() * 0.28f,
                sizeDp = 4f + Random.nextFloat() * 5.5f,
                color = palette[idx % palette.size],
                angle = Random.nextFloat() * 360f,
                spinSpeed = (Random.nextFloat() - 0.5f) * 260f
            )
        }
    }

    var tick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                for (s in sparks) {
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    s.angle = (s.angle + s.spinSpeed * dt) % 360f
                    if (s.y > 1.08f) {
                        s.y = -0.06f
                        s.x = Random.nextFloat()
                    }
                    if (s.x < 0.02f || s.x > 0.98f) {
                        s.vx = -s.vx
                    }
                }
                tick += dt
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val frame = tick
        for (s in sparks) {
            val px = s.x * size.width
            val py = s.y * size.height
            val sz = s.sizeDp.dp.toPx()
            rotate(degrees = s.angle, pivot = Offset(px, py)) {
                drawRect(
                    color = s.color.copy(alpha = 0.85f),
                    topLeft = Offset(px - sz * 0.5f, py - sz * 0.3f),
                    size = Size(sz, sz * 0.6f)
                )
            }
        }
    }
}

/**
 * 60fps 3D Rotating Golden Championship Trophy / Victory Halo Emblem.
 */
@Composable
fun VictoryTrophyEmblemCanvas(
    stars: Int,
    isVictory: Boolean,
    modifier: Modifier = Modifier
) {
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                timeSec += dt
            }
        }
    }

    val primaryColor = if (isVictory) GameGold else AccentFlame
    val secondaryColor = if (isVictory) GameCyan else GameLavender

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.42f

        // Radiant championship glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.36f),
                    secondaryColor.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.35f
            ),
            radius = r * 1.35f,
            center = Offset(cx, cy)
        )

        // 12Rotating sunbeams
        val rays = 12
        for (i in 0 until rays) {
            val a = timeSec * 0.45f + (i.toFloat() / rays) * 2f * PI.toFloat()
            val startR = r * 0.58f
            val endR = r * (0.95f + 0.10f * sin(timeSec * 3f + i))
            drawLine(
                color = primaryColor.copy(alpha = 0.32f),
                start = Offset(cx + cos(a) * startR, cy + sin(a) * startR),
                end = Offset(cx + cos(a) * endR, cy + sin(a) * endR),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 3D Orbiting Laurel Halo Rings
        for (ringIdx in 0..1) {
            val rx = timeSec * (1.2f + ringIdx * 0.4f)
            val cosX = cos(rx)
            val ringR = r * (0.78f + ringIdx * 0.14f)
            val path = Path()
            for (s in 0..40) {
                val theta = (s.toFloat() / 40f) * 2f * PI.toFloat()
                val px = cx + ringR * cos(theta)
                val py = cy + ringR * sin(theta) * (0.45f + 0.45f * cosX)
                if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(
                path = path,
                color = (if (ringIdx == 0) primaryColor else secondaryColor).copy(alpha = 0.72f),
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        // Central Golden Shield Medallion
        drawCircle(
            color = primaryColor.copy(alpha = 0.24f),
            radius = r * 0.54f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = primaryColor,
            radius = r * 0.46f,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )

        // Trophy Cup / Crown Vector Silhouette inside medallion
        val cupW = r * 0.38f
        val cupH = r * 0.34f
        val cupPath = Path().apply {
            moveTo(cx - cupW * 0.5f, cy - cupH * 0.45f)
            lineTo(cx + cupW * 0.5f, cy - cupH * 0.45f)
            lineTo(cx + cupW * 0.32f, cy + cupH * 0.12f)
            lineTo(cx - cupW * 0.32f, cy + cupH * 0.12f)
            close()
        }
        drawPath(path = cupPath, color = primaryColor)
        // Trophy stem & base
        drawLine(
            color = primaryColor,
            start = Offset(cx, cy + cupH * 0.12f),
            end = Offset(cx, cy + cupH * 0.44f),
            strokeWidth = 4.dp.toPx()
        )
        drawLine(
            color = primaryColor,
            start = Offset(cx - cupW * 0.36f, cy + cupH * 0.44f),
            end = Offset(cx + cupW * 0.36f, cy + cupH * 0.44f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Orbiting Star Gems based on stars earned (1..3)
        val starGems = stars.coerceIn(1, 3)
        for (g in 0 until starGems) {
            val ga = timeSec * 1.6f + g * (2f * PI.toFloat() / starGems)
            val gx = cx + cos(ga) * (r * 0.86f)
            val gy = cy + sin(ga) * (r * 0.86f)
            drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = Offset(gx, gy))
            drawCircle(color = GameGold, radius = 3.5.dp.toPx(), center = Offset(gx, gy))
        }
    }
}
