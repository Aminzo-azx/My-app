package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AstralMist
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HeartCrimson
import com.example.ui.theme.HeartRose
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePinkSoft
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private const val IDLE_WAVE_DELAY_MS = 4_500L

/**
 * Interactive RTL-aware audio timeline scrubber. Rests straight during active interaction; after
 * remaining untouched for ~4.5 seconds it organically morphs into a continuous travelling
 * sine-wave ("snake undulation") with the luminous thumb riding smoothly along its crest.
 * Touching or dragging instantly flattens the bar back to a straight line.
 */
@Composable
fun IdleWaveSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onIdleWaveChanged: (Boolean) -> Unit = {}
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reducedMotion = LocalReducedMotion.current
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestOnIdleChanged by rememberUpdatedState(onIdleWaveChanged)

    var isInteracting by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var isIdleWave by remember { mutableStateOf(false) }

    LaunchedEffect(isInteracting, interactionTick, reducedMotion) {
        if (isInteracting || reducedMotion) {
            isIdleWave = false
            latestOnIdleChanged(false)
        } else {
            isIdleWave = false
            latestOnIdleChanged(false)
            delay(IDLE_WAVE_DELAY_MS)
            isIdleWave = true
            latestOnIdleChanged(true)
        }
    }

    val waveBlendState = animateFloatAsState(
        targetValue = if (isIdleWave && !reducedMotion) 1f else 0f,
        animationSpec = if (isIdleWave) {
            tween(durationMillis = 950, easing = LinearOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "idle_wave_blend"
    )
    val thumbScaleState = animateFloatAsState(
        targetValue = if (isInteracting) 1.32f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "seek_thumb_scale"
    )

    val phaseState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val transition = rememberInfiniteTransition(label = "snake_wave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "snake_wave_phase"
        )
    }

    val inactivePath = remember { Path() }
    val activePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(clampedProgress, 0f..1f)
                setProgress { target ->
                    interactionTick++
                    latestOnSeek(target.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(isRtl) {
                fun xToFraction(x: Float): Float {
                    val pad = 12.dp.toPx()
                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                    val physical = ((x - pad) / usable).coerceIn(0f, 1f)
                    return if (isRtl) 1f - physical else physical
                }
                detectTapGestures(
                    onPress = {
                        isInteracting = true
                        interactionTick++
                        tryAwaitRelease()
                        isInteracting = false
                        interactionTick++
                    },
                    onTap = { offset ->
                        latestOnSeek(xToFraction(offset.x))
                    }
                )
            }
            .pointerInput(isRtl) {
                fun xToFraction(x: Float): Float {
                    val pad = 12.dp.toPx()
                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                    val physical = ((x - pad) / usable).coerceIn(0f, 1f)
                    return if (isRtl) 1f - physical else physical
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isInteracting = true
                        interactionTick++
                        latestOnSeek(xToFraction(offset.x))
                    },
                    onDragEnd = {
                        isInteracting = false
                        interactionTick++
                    },
                    onDragCancel = {
                        isInteracting = false
                        interactionTick++
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        interactionTick++
                        latestOnSeek(xToFraction(change.position.x))
                    }
                )
            }
            .testTag("audio_idle_wave_seekbar")
    ) {
        val padPx = 12.dp.toPx()
        val trackWidth = (size.width - padPx * 2f).coerceAtLeast(1f)
        val centerY = size.height * 0.5f
        val blend = waveBlendState.value
        val phase = phaseState.value
        val maxAmpPx = 6.5.dp.toPx() * blend
        val cycles = 4.2f

        fun waveY(physicalNorm: Float): Float {
            if (maxAmpPx < 0.05f) return centerY
            val taper = sin(physicalNorm.coerceIn(0f, 1f) * PI.toFloat()).pow(0.42f)
            val direction = if (isRtl) 1f else -1f
            return centerY + sin(physicalNorm * cycles * (PI * 2f).toFloat() + phase * direction) * maxAmpPx * taper
        }

        val steps = 84
        inactivePath.reset()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = padPx + t * trackWidth
            val y = waveY(t)
            if (i == 0) inactivePath.moveTo(x, y) else inactivePath.lineTo(x, y)
        }

        // Inactive translucent base rail
        drawPath(
            path = inactivePath,
            color = AstralMist.copy(alpha = 0.22f),
            style = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Active path honors layout direction
        val startPhys = if (isRtl) 1f - clampedProgress else 0f
        val endPhys = if (isRtl) 1f else clampedProgress
        val activeSteps = ((endPhys - startPhys) * steps).toInt().coerceAtLeast(2)

        activePath.reset()
        for (i in 0..activeSteps) {
            val frac = i.toFloat() / activeSteps
            val phys = startPhys + (endPhys - startPhys) * frac
            val x = padPx + phys * trackWidth
            val y = waveY(phys)
            if (i == 0) activePath.moveTo(x, y) else activePath.lineTo(x, y)
        }

        val activeColors = if (isRtl) {
            listOf(ElectricCyan, accentColor, DeepMysticalBlue)
        } else {
            listOf(DeepMysticalBlue, accentColor, ElectricCyan)
        }
        val activeBrush = Brush.horizontalGradient(
            colors = activeColors,
            startX = padPx,
            endX = padPx + trackWidth
        )

        // Luminous mystical aura halo along active snake wave
        drawPath(
            path = activePath,
            brush = activeBrush,
            alpha = 0.34f + blend * 0.24f,
            style = Stroke(
                width = (9.dp + (blend * 3f).dp).toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Crisp foreground active waveform rail
        drawPath(
            path = activePath,
            brush = activeBrush,
            style = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Glowing thumb tracking crest height
        val thumbPhys = if (isRtl) 1f - clampedProgress else clampedProgress
        val thumbCenter = Offset(padPx + thumbPhys * trackWidth, waveY(thumbPhys))
        val thumbRadius = 7.dp.toPx() * thumbScaleState.value

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.58f), Color.Transparent),
                center = thumbCenter,
                radius = thumbRadius * 2.4f
            ),
            radius = thumbRadius * 2.4f,
            center = thumbCenter
        )
        drawCircle(
            color = PureWhite,
            radius = thumbRadius,
            center = thumbCenter
        )
        drawCircle(
            color = DeepMysticalBlue,
            radius = thumbRadius * 0.36f,
            center = thumbCenter
        )
    }
}

private data class FloatingHeartParticle(
    val xSpreadDp: Float,
    val riseDp: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val startDelay: Float,
    val peakSizeDp: Float,
    val tiltDeg: Float,
    val color: Color
)

/**
 * Accessible 48.dp favorite heart toggle button that turns crimson (#FF2E63) with elastic bounce
 * and releases a delicate burst of miniature crimson/rose hearts drifting upward, swaying side to
 * side, shrinking, and evaporating smoothly into the air.
 */
@Composable
fun FavoriteHeartButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    var burstGeneration by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(1f) }
    val popScale = remember { Animatable(1f) }

    val particles = remember {
        listOf(
            FloatingHeartParticle(-18f, 92f, 8f, 2.2f, 0.00f, 11.5f, -16f, HeartCrimson),
            FloatingHeartParticle(16f, 108f, 9f, 2.0f, 0.03f, 12.5f, 14f, HeartRose),
            FloatingHeartParticle(0f, 126f, 6f, 2.5f, 0.06f, 13.5f, -5f, HeartCrimson),
            FloatingHeartParticle(-28f, 76f, 7f, 2.8f, 0.09f, 8.8f, -24f, RosePinkSoft),
            FloatingHeartParticle(27f, 82f, 8f, 2.6f, 0.11f, 9.2f, 22f, HeartCrimson),
            FloatingHeartParticle(-9f, 114f, 10f, 2.1f, 0.14f, 9.8f, -10f, HeartRose),
            FloatingHeartParticle(10f, 96f, 7f, 2.9f, 0.16f, 8.2f, 18f, RosePinkSoft),
            FloatingHeartParticle(-21f, 122f, 9f, 1.9f, 0.19f, 7.6f, -14f, HeartRose),
            FloatingHeartParticle(22f, 116f, 8f, 2.3f, 0.21f, 7.2f, 12f, HeartCrimson)
        )
    }
    val heartPath = remember { Path() }

    LaunchedEffect(burstGeneration, reducedMotion) {
        if (burstGeneration == 0 || reducedMotion) return@LaunchedEffect
        burstProgress.snapTo(0f)
        popScale.snapTo(0.76f)
        popScale.animateTo(
            targetValue = 1.28f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessHigh)
        )
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        )
    }

    LaunchedEffect(burstGeneration, reducedMotion) {
        if (burstGeneration == 0 || reducedMotion) return@LaunchedEffect
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1_450, easing = LinearEasing)
        )
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .elasticScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 26.dp, color = HeartCrimson),
                role = Role.Switch,
                onClick = {
                    if (!isFavorite) {
                        burstGeneration++
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggle()
                }
            )
            .testTag("audio_favorite_button"),
        contentAlignment = Alignment.Center
    ) {
        // Non-clipped evaporating floating hearts layer
        if (burstGeneration > 0 && !reducedMotion) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val master = burstProgress.value
                if (master >= 0.999f) return@Canvas
                val originX = size.width * 0.5f
                val originY = size.height * 0.44f

                particles.forEach { p ->
                    val local = ((master - p.startDelay) / (1f - p.startDelay)).coerceIn(0f, 1f)
                    if (local <= 0f || local >= 1f) return@forEach

                    val easedRise = 1f - (1f - local).pow(2.1f)
                    val sway = sin(local * p.swayFreq * PI.toFloat()) * p.swayAmpDp.dp.toPx()
                    val x = originX + p.xSpreadDp.dp.toPx() * easedRise + sway
                    val y = originY - p.riseDp.dp.toPx() * easedRise

                    // Bloom quickly on launch, then gradually shrink as it evaporates
                    val scale = if (local < 0.22f) {
                        local / 0.22f
                    } else {
                        1f - ((local - 0.22f) / 0.78f) * 0.62f
                    }
                    val alpha = if (local < 0.14f) {
                        local / 0.14f
                    } else {
                        (1f - ((local - 0.14f) / 0.86f)).pow(1.45f)
                    }
                    val heartSizePx = p.peakSizeDp.dp.toPx() * scale
                    if (alpha > 0.02f && heartSizePx > 0.5f) {
                        buildHeartPath(heartPath, heartSizePx)
                        withTransform({
                            translate(left = x, top = y)
                            rotate(degrees = p.tiltDeg * (0.4f + 0.6f * local))
                        }) {
                            drawPath(
                                path = heartPath,
                                color = p.color.copy(alpha = alpha)
                            )
                        }
                    }
                }
            }
        }

        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint = if (isFavorite) HeartCrimson else PureWhite.copy(alpha = 0.88f),
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    val s = if (reducedMotion) 1f else popScale.value
                    scaleX = s
                    scaleY = s
                }
        )
    }
}

private fun buildHeartPath(path: Path, size: Float) {
    val half = size * 0.5f
    path.reset()
    path.moveTo(0f, half * 0.82f)
    path.cubicTo(
        -half * 1.15f, half * 0.12f,
        -half * 1.12f, -half * 0.86f,
        0f, -half * 0.28f
    )
    path.cubicTo(
        half * 1.12f, -half * 0.86f,
        half * 1.15f, half * 0.12f,
        0f, half * 0.82f
    )
    path.close()
}
