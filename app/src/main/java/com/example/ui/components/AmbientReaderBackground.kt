package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.local.AmbientMode
import com.example.ui.theme.AbyssalBlue
import com.example.ui.theme.AstralMist
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.RainDropBright
import com.example.ui.theme.RainDropSoft
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TrueBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val FLAME_CYCLE_MS = 14_000
private const val TWO_PI = (PI * 2.0).toFloat()

private const val BLUE_FLAME_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float uCycleEnv;
uniform float uParallax;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + float2(1.0, 0.0)), u.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x),
        u.y
    );
}

float plume(float2 uv, float centerX, float baseWidth, float maxHeight, float phase, float speed) {
    float y = uv.y + uParallax * 0.04;
    float h = maxHeight * (0.18 + 0.82 * uCycleEnv);
    if (y < -0.05 || y > h + 0.16) return 0.0;
    float ny = clamp(y / max(h, 0.08), 0.0, 1.0);
    float gentleSway = sin(uTime * speed + ny * 3.8 + phase) * (0.018 + ny * 0.036);
    float n = noise(float2(uv.x * 6.5 + phase, y * 4.8 - uTime * (0.55 + speed * 0.18)));
    float microDrift = (n - 0.5) * (0.022 + ny * 0.05);
    float dist = abs(uv.x - centerX - gentleSway - microDrift);
    float taper = pow(1.0 - ny, 1.35) * (0.75 + 0.25 * sin(ny * 3.14159));
    float width = baseWidth * max(taper, 0.05);
    float body = smoothstep(width, width * 0.08, dist);
    float verticalFade = smoothstep(-0.02, 0.10, ny) * smoothstep(1.0, 0.52, ny);
    return body * verticalFade * (0.72 + 0.28 * n);
}

half4 main(float2 fragCoord) {
    float2 uv = float2(fragCoord.x / max(uResolution.x, 1.0), 1.0 - fragCoord.y / max(uResolution.y, 1.0));

    // Deliberately spaced tranquil blue flame tongues leaving generous dark still air between them
    float f1 = plume(uv, 0.16, 0.095, 0.58, 0.4, 0.68);
    float f2 = plume(uv, 0.41, 0.110, 0.72, 2.1, 0.56);
    float f3 = plume(uv, 0.67, 0.100, 0.64, 4.3, 0.62);
    float f4 = plume(uv, 0.86, 0.082, 0.49, 5.4, 0.74);

    float intensity = clamp(max(max(f1, f2), max(f3, f4)) + (f1 + f2 + f3 + f4) * 0.14, 0.0, 1.25);
    intensity *= uCycleEnv;

    // Quiet low-horizon mystical bed glow that breathes with the cycle
    float bed = exp(-uv.y * 5.2) * (0.10 + 0.24 * uCycleEnv);

    float3 abyssal = float3(0.020, 0.067, 0.180);
    float3 mystical = float3(0.043, 0.165, 0.435);
    float3 temporal = float3(0.118, 0.353, 0.878);
    float3 cyanCore = float3(0.220, 0.741, 0.973);

    float3 col = float3(0.0);
    col += abyssal * bed;
    col = mix(col, mystical, smoothstep(0.06, 0.42, intensity) * 0.85);
    col = mix(col, temporal, smoothstep(0.36, 0.78, intensity) * 0.82);
    col += cyanCore * smoothstep(0.68, 1.12, intensity) * 0.42;

    // Keep upper still air pure OLED True Black
    float topStillness = smoothstep(0.94, 0.62, uv.y);
    col *= topStillness;
    return half4(col, 1.0);
}
"""

private data class FlamePlumeSpec(
    val anchorX: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val swayAmpFrac: Float,
    val speed: Float,
    val phase: Float
)

private data class EmberSpec(
    val baseX: Float,
    val speed: Float,
    val phase: Float,
    val radiusDp: Float,
    val driftAmpDp: Float
)

private data class RainDropSpec(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val lengthDp: Float,
    val strokeDp: Float,
    val layer: Int // 0 = far mist, 1 = mid, 2 = near bright
)

private data class RippleSpec(
    val xFrac: Float,
    val yFrac: Float,
    val phase: Float,
    val maxRadiusDp: Float
)

/**
 * Ambient animated background displayed behind the translucent glass reading overlay.
 * - BLUE_FLAME: tranquil mystical blue flames rising with generous dark still air between tongues,
 *   softly subsiding and reigniting over a repeating 14-second cycle (AGSL on API 33+, Bézier fallback).
 * - RAIN: 3-layer parallax silver-blue night rainfall with delicate lower splash ripples.
 * - OFF: pure OLED True Black with a subtle midnight upper vignette.
 */
@Composable
fun AmbientReaderBackground(
    mode: AmbientMode,
    scrollPixelsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current

    val cycleProgressState: State<Float>
    val ambientClockState: State<Float>

    if (reducedMotion || mode == AmbientMode.OFF) {
        cycleProgressState = remember { mutableFloatStateOf(0.42f) }
        ambientClockState = remember { mutableFloatStateOf(1.2f) }
    } else {
        val transition = rememberInfiniteTransition(label = "reader_ambient")
        cycleProgressState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = FLAME_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "flame_cycle"
        )
        ambientClockState = transition.animateFloat(
            initialValue = 0f,
            targetValue = TWO_PI * 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 36_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ambient_clock"
        )
    }

    val plumes = remember {
        listOf(
            FlamePlumeSpec(0.15f, 0.14f, 0.54f, 0.030f, 1.0f, 0.3f),
            FlamePlumeSpec(0.40f, 0.17f, 0.70f, 0.036f, 0.83f, 2.0f),
            FlamePlumeSpec(0.67f, 0.15f, 0.62f, 0.032f, 0.92f, 4.1f),
            FlamePlumeSpec(0.87f, 0.12f, 0.46f, 0.025f, 1.12f, 5.2f)
        )
    }
    val embers = remember {
        val rng = Random(2026)
        List(12) {
            EmberSpec(
                baseX = 0.10f + rng.nextFloat() * 0.80f,
                speed = 0.06f + rng.nextFloat() * 0.08f,
                phase = rng.nextFloat(),
                radiusDp = 1.1f + rng.nextFloat() * 1.4f,
                driftAmpDp = 6f + rng.nextFloat() * 14f
            )
        }
    }
    val raindrops = remember {
        val rng = Random(7741)
        List(56) { index ->
            val layer = when {
                index < 22 -> 0
                index < 42 -> 1
                else -> 2
            }
            RainDropSpec(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = when (layer) {
                    0 -> 0.55f + rng.nextFloat() * 0.25f
                    1 -> 0.90f + rng.nextFloat() * 0.35f
                    else -> 1.35f + rng.nextFloat() * 0.45f
                },
                lengthDp = when (layer) {
                    0 -> 14f + rng.nextFloat() * 10f
                    1 -> 22f + rng.nextFloat() * 14f
                    else -> 32f + rng.nextFloat() * 18f
                },
                strokeDp = when (layer) {
                    0 -> 0.8f
                    1 -> 1.15f
                    else -> 1.55f
                },
                layer = layer
            )
        }
    }
    val ripples = remember {
        val rng = Random(9182)
        List(9) {
            RippleSpec(
                xFrac = 0.08f + rng.nextFloat() * 0.84f,
                yFrac = 0.86f + rng.nextFloat() * 0.12f,
                phase = rng.nextFloat(),
                maxRadiusDp = 10f + rng.nextFloat() * 12f
            )
        }
    }

    val flameShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(BLUE_FLAME_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val reusablePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = TrueBlack)
        val parallaxNorm = ((scrollPixelsProvider() / size.height.coerceAtLeast(1f)) * 0.25f)
            .coerceIn(0f, 1.5f)

        when (mode) {
            AmbientMode.BLUE_FLAME -> {
                val cycle = cycleProgressState.value
                val envelope = computeFlameCycleEnvelope(cycle)
                val clock = ambientClockState.value

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && flameShader != null) {
                    flameShader.setFloatUniform("uResolution", size.width, size.height)
                    flameShader.setFloatUniform("uTime", clock)
                    flameShader.setFloatUniform("uCycleEnv", envelope)
                    flameShader.setFloatUniform("uParallax", parallaxNorm)
                    drawRect(brush = ShaderBrush(flameShader))
                } else {
                    drawBlueFlameFallback(
                        plumes = plumes,
                        envelope = envelope,
                        clock = clock,
                        parallaxNorm = parallaxNorm,
                        path = reusablePath
                    )
                }
                drawBlueEmbers(embers = embers, cycle = cycle, envelope = envelope)
            }

            AmbientMode.RAIN -> {
                drawAmbientRain(
                    drops = raindrops,
                    ripples = ripples,
                    cycle = cycleProgressState.value,
                    parallaxPx = scrollPixelsProvider()
                )
            }

            AmbientMode.OFF -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AbyssalBlue.copy(alpha = 0.28f),
                            TrueBlack
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }
        }
    }
}

/**
 * Calm ignite -> quiet burn -> graceful subside -> hushed pause envelope in [0.06, 1.0].
 */
private fun computeFlameCycleEnvelope(cycle: Float): Float {
    val raw = when {
        cycle < 0.18f -> smoothStep(0f, 0.18f, cycle)
        cycle < 0.58f -> 1f - 0.08f * sin(((cycle - 0.18f) / 0.40f) * PI.toFloat())
        cycle < 0.85f -> 1f - smoothStep(0.58f, 0.85f, cycle)
        else -> 0f
    }
    return 0.06f + raw * 0.94f
}

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun DrawScope.drawBlueFlameFallback(
    plumes: List<FlamePlumeSpec>,
    envelope: Float,
    clock: Float,
    parallaxNorm: Float,
    path: Path
) {
    // Low breathing horizon ember bed
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                AbyssalBlue.copy(alpha = 0.26f * envelope),
                MidnightSapphire.copy(alpha = 0.48f * envelope)
            ),
            startY = size.height * 0.48f,
            endY = size.height
        )
    )

    val baseY = size.height + size.height * (0.04f + parallaxNorm * 0.04f)
    plumes.forEach { plume ->
        val cx = size.width * plume.anchorX
        val halfW = size.width * plume.widthFrac * (0.68f + 0.32f * envelope)
        val height = size.height * plume.heightFrac * (0.20f + 0.80f * envelope)
        val swayMid = sin(clock * plume.speed + plume.phase) * size.width * plume.swayAmpFrac
        val swayTip = sin(clock * plume.speed * 1.15f + plume.phase + 1.3f) * size.width * plume.swayAmpFrac * 1.65f
        val tipY = (baseY - height).coerceAtLeast(size.height * 0.14f)

        // Outer mystical blue aura tongue
        drawSingleFlameTongue(
            path = path,
            baseX = cx,
            baseY = baseY,
            halfWidth = halfW * 1.25f,
            tipX = cx + swayTip,
            tipY = tipY,
            swayMid = swayMid,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    DeepMysticalBlue.copy(alpha = 0.44f * envelope),
                    AbyssalBlue.copy(alpha = 0.72f * envelope)
                ),
                startY = tipY,
                endY = baseY
            )
        )

        // Mid cobalt-temporal ribbon
        drawSingleFlameTongue(
            path = path,
            baseX = cx,
            baseY = baseY,
            halfWidth = halfW * 0.72f,
            tipX = cx + swayTip * 0.88f,
            tipY = tipY + height * 0.14f,
            swayMid = swayMid * 0.82f,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    TemporalBlue.copy(alpha = 0.56f * envelope),
                    DeepCobalt.copy(alpha = 0.76f * envelope)
                ),
                startY = tipY + height * 0.14f,
                endY = baseY
            )
        )

        // Delicate luminous cyan spine
        drawSingleFlameTongue(
            path = path,
            baseX = cx,
            baseY = baseY,
            halfWidth = halfW * 0.28f,
            tipX = cx + swayTip * 0.65f,
            tipY = tipY + height * 0.36f,
            swayMid = swayMid * 0.55f,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    ElectricCyan.copy(alpha = 0.42f * envelope),
                    TemporalBlue.copy(alpha = 0.55f * envelope)
                ),
                startY = tipY + height * 0.36f,
                endY = baseY
            )
        )
    }
}

private fun DrawScope.drawSingleFlameTongue(
    path: Path,
    baseX: Float,
    baseY: Float,
    halfWidth: Float,
    tipX: Float,
    tipY: Float,
    swayMid: Float,
    brush: Brush
) {
    val span = baseY - tipY
    path.reset()
    path.moveTo(baseX - halfWidth, baseY)
    path.cubicTo(
        baseX - halfWidth * 0.92f + swayMid * 0.35f,
        baseY - span * 0.36f,
        baseX - halfWidth * 0.34f + swayMid,
        baseY - span * 0.72f,
        tipX,
        tipY
    )
    path.cubicTo(
        baseX + halfWidth * 0.34f + swayMid,
        baseY - span * 0.72f,
        baseX + halfWidth * 0.92f + swayMid * 0.35f,
        baseY - span * 0.36f,
        baseX + halfWidth,
        baseY
    )
    path.close()
    drawPath(path = path, brush = brush)
}

private fun DrawScope.drawBlueEmbers(
    embers: List<EmberSpec>,
    cycle: Float,
    envelope: Float
) {
    embers.forEach { ember ->
        val progress = (cycle * 2.2f * (ember.speed / 0.10f) + ember.phase) % 1f
        val y = size.height * (0.95f - progress * 0.66f)
        val drift = cos(progress * TWO_PI + ember.phase * 6f) * ember.driftAmpDp.dp.toPx()
        val x = size.width * ember.baseX + drift
        val lifeAlpha = sin(progress * PI.toFloat()).pow(1.4f) * envelope
        if (lifeAlpha > 0.03f) {
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.52f * lifeAlpha),
                radius = ember.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

private fun DrawScope.drawAmbientRain(
    drops: List<RainDropSpec>,
    ripples: List<RippleSpec>,
    cycle: Float,
    parallaxPx: Float
) {
    // Deep nocturnal blue rain mist canopy melting cleanly into true black
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                AbyssalBlue.copy(alpha = 0.42f),
                TrueBlack.copy(alpha = 0.96f),
                MidnightSapphire.copy(alpha = 0.28f)
            )
        )
    )

    val slantRatio = -0.13f
    drops.forEach { drop ->
        val layerParallax = when (drop.layer) {
            0 -> 0.04f
            1 -> 0.09f
            else -> 0.15f
        }
        val travel = (cycle * 9f * drop.speed + drop.yOffset - (parallaxPx * layerParallax / size.height.coerceAtLeast(1f))) % 1f
        val normY = if (travel < 0f) travel + 1f else travel
        val lenPx = drop.lengthDp.dp.toPx()
        val endY = normY * (size.height + lenPx)
        val startY = endY - lenPx
        val endX = drop.xFrac * size.width
        val startX = endX - lenPx * slantRatio

        val color = when (drop.layer) {
            0 -> RainDropSoft.copy(alpha = 0.18f)
            1 -> RainDropSoft.copy(alpha = 0.36f)
            else -> RainDropBright.copy(alpha = 0.46f)
        }

        drawLine(
            color = color,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = drop.strokeDp.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Subtle expanding splash ripples along the lower dark mist horizon
    ripples.forEach { ripple ->
        val t = (cycle * 7f + ripple.phase) % 1f
        val rx = (2f + t * ripple.maxRadiusDp).dp.toPx()
        val ry = rx * 0.28f
        val alpha = (1f - t).pow(1.6f) * 0.32f
        val cx = size.width * ripple.xFrac
        val cy = size.height * ripple.yFrac
        drawOval(
            color = AstralMist.copy(alpha = alpha),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
