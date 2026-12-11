package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AbyssalBlue
import com.example.ui.theme.AstralMist
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TrueBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val PORTAL_AGSL_SHADER = """
uniform float2 uResolution;
uniform float uTime;
uniform float uIntensity;
uniform float uWarp;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i + float2(0.0, 0.0)), hash(i + float2(1.0, 0.0)), u.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x),
        u.y
    );
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.05;
        a *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - 0.5 * uResolution) / min(uResolution.x, uResolution.y);
    float dist = length(uv);
    float angle = atan(uv.y, uv.x);

    float swirlAngle = angle + (0.38 * sin(uTime * 0.42) / (dist + 0.34)) + uWarp * 0.68;
    float2 mistUv = float2(cos(swirlAngle), sin(swirlAngle)) * (dist * 2.35 - uTime * 0.22);

    // Layered deep mystical blue fog clouds
    float mist1 = fbm(mistUv + float2(uTime * 0.14, -uTime * 0.08));
    float mist2 = fbm(uv * 3.0 - float2(uTime * 0.19, uTime * 0.11) + mist1 * 0.85);
    float combinedMist = smoothstep(0.16, 0.88, mist1 * 0.6 + mist2 * 0.55);

    // Concentric misty portal ripples
    float rippleWave = sin(dist * 15.0 - uTime * 2.5 + mist1 * 2.4);
    float rippleGlow = smoothstep(0.54, 1.0, rippleWave) * exp(-dist * 1.85);

    // Volumetric deep radial light shafts
    float rays1 = pow(0.5 + 0.5 * sin(angle * 7.0 + uTime * 0.38 + mist1 * 1.4), 3.0);
    float rays2 = pow(0.5 + 0.5 * cos(angle * 11.0 - uTime * 0.30), 4.0);
    float volumetricRays = (rays1 * 0.65 + rays2 * 0.45) * exp(-dist * 1.32);

    float core = exp(-dist * (4.1 - uWarp * 1.55));
    float vignette = smoothstep(1.38, 0.14, dist);

    float3 blackVoid = float3(0.0, 0.0, 0.0);
    float3 deepBlue = float3(0.022, 0.085, 0.27);
    float3 mysticalBlue = float3(0.06, 0.24, 0.72);
    float3 electricCyan = float3(0.22, 0.74, 0.98);

    float3 col = blackVoid;
    col += deepBlue * combinedMist * vignette * 1.25;
    col += mysticalBlue * (volumetricRays * 0.9 + rippleGlow * 0.8);
    col += electricCyan * (core * 0.85 + rippleGlow * 0.32 + volumetricRays * 0.22);

    col = mix(blackVoid, col, clamp(uIntensity, 0.0, 1.0));
    return half4(col, 1.0);
}
"""

private data class PortalParticle(
    val angleRad: Float,
    val radialSpeed: Float,
    val phaseOffset: Float,
    val sizeDp: Float,
    val isCyan: Boolean
)

/**
 * Hardware-accelerated pitch-black to deep mystical blue fog/mist ripple & volumetric rays renderer.
 * All animated parameters are passed as lambdas and read solely inside the draw phase so the
 * composable never recomposes per frame.
 */
@Composable
fun DimensionalPortalCanvas(
    revealIntensity: () -> Float,
    warpProgress: () -> Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val timeState = if (reducedMotion) {
        remember { mutableFloatStateOf(4.2f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "portal_infinite")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 100f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 48_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "portal_time"
        )
    }

    val particles = remember {
        List(40) { idx ->
            val angle = (idx * 137.5f) * (PI.toFloat() / 180f)
            PortalParticle(
                angleRad = angle,
                radialSpeed = 0.22f + (idx % 7) * 0.055f,
                phaseOffset = (idx * 0.17f) % 1f,
                sizeDp = 1.4f + (idx % 4) * 0.8f,
                isCyan = idx % 3 == 0
            )
        }
    }

    val shaderHelper = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Api33PortalShader() else null
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = TrueBlack)

        val clampedIntensity = revealIntensity().coerceIn(0f, 1f)
        if (clampedIntensity <= 0.001f) return@Canvas

        val warp = warpProgress().coerceIn(0f, 1f)
        val continuousTime = timeState.value
        val center = Offset(size.width * 0.5f, size.height * 0.46f)
        val minDim = min(size.width, size.height)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderHelper != null) {
            drawRect(
                brush = shaderHelper.createBrush(
                    width = size.width,
                    height = size.height,
                    time = continuousTime * 1.4f,
                    intensity = clampedIntensity,
                    warp = warp
                )
            )
        } else {
            val breath = 0.92f + 0.08f * sin(continuousTime * 1.2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepCobalt.copy(alpha = 0.72f * clampedIntensity),
                        MidnightSapphire.copy(alpha = 0.58f * clampedIntensity),
                        AbyssalBlue.copy(alpha = 0.35f * clampedIntensity),
                        TrueBlack
                    ),
                    center = center,
                    radius = minDim * (0.82f + warp * 0.32f) * breath
                ),
                center = center,
                radius = minDim * 1.18f
            )
        }

        // Expanding misty blue ripples
        val rippleCount = 5
        for (i in 0 until rippleCount) {
            val cycle = ((continuousTime * 0.27f) + i / rippleCount.toFloat()) % 1f
            val rippleRadius = minDim * (0.06f + cycle * (0.85f + warp * 0.25f))
            val rippleAlpha = (1f - cycle) * 0.32f * clampedIntensity
            if (rippleAlpha > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            DeepMysticalBlue.copy(alpha = rippleAlpha * 0.7f),
                            ElectricCyan.copy(alpha = rippleAlpha * 0.65f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = rippleRadius
                    ),
                    center = center,
                    radius = rippleRadius,
                    blendMode = BlendMode.Screen
                )
                drawCircle(
                    color = AstralMist.copy(alpha = rippleAlpha * 0.38f),
                    center = center,
                    radius = rippleRadius * 0.92f,
                    style = Stroke(width = (1.4f + (1f - cycle) * 2.4f).dp.toPx()),
                    blendMode = BlendMode.Screen
                )
            }
        }

        // Volumetric light shafts radiating out of the aperture
        val rayCount = 10
        val baseRotation = continuousTime * 0.14f
        for (r in 0 until rayCount) {
            val theta = baseRotation + (r * (2f * PI.toFloat() / rayCount))
            val halfSpread = 0.065f + 0.025f * sin(continuousTime * 0.9f + r)
            val beamLength = minDim * (0.84f + warp * 0.44f)
            val rayPath = Path().apply {
                moveTo(center.x, center.y)
                lineTo(
                    center.x + cos(theta - halfSpread) * beamLength,
                    center.y + sin(theta - halfSpread) * beamLength
                )
                lineTo(
                    center.x + cos(theta + halfSpread) * beamLength,
                    center.y + sin(theta + halfSpread) * beamLength
                )
                close()
            }
            val rayAlpha = (0.075f + 0.05f * sin(continuousTime * 1.4f + r * 1.3f)) * clampedIntensity
            drawPath(
                path = rayPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = rayAlpha * 1.35f),
                        TemporalBlue.copy(alpha = rayAlpha * 0.82f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = beamLength
                ),
                blendMode = BlendMode.Screen
            )
        }

        // Soft drifting foreground mist wisps sweeping horizontally for fog reveal depth
        for (m in 0..2) {
            val driftX = size.width * (0.25f + 0.25f * m + 0.18f * sin(continuousTime * (0.35f + m * 0.12f) + m))
            val driftY = center.y + (m - 1) * minDim * 0.22f
            val mistRadius = minDim * (0.48f + m * 0.08f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AstralMist.copy(alpha = 0.11f * clampedIntensity),
                        DeepMysticalBlue.copy(alpha = 0.16f * clampedIntensity),
                        Color.Transparent
                    ),
                    center = Offset(driftX, driftY),
                    radius = mistRadius
                ),
                center = Offset(driftX, driftY),
                radius = mistRadius,
                blendMode = BlendMode.Screen
            )
        }

        // Floating temporal stardust
        particles.forEach { particle ->
            val progress = (particle.phaseOffset + continuousTime * particle.radialSpeed * 0.34f) % 1f
            val spiral = particle.angleRad + progress * 0.55f + warp * 0.4f
            val dist = minDim * (0.04f + progress * 0.78f)
            val px = center.x + cos(spiral) * dist
            val py = center.y + sin(spiral) * dist
            val pAlpha = (sin(progress * PI.toFloat()) * 0.72f * clampedIntensity).coerceIn(0f, 1f)
            drawCircle(
                color = (if (particle.isCyan) ElectricCyan else AstralMist).copy(alpha = pAlpha),
                radius = particle.sizeDp.dp.toPx() * (0.6f + progress * 0.6f),
                center = Offset(px, py),
                blendMode = BlendMode.Screen
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class Api33PortalShader {
    private val shader = RuntimeShader(PORTAL_AGSL_SHADER)

    fun createBrush(
        width: Float,
        height: Float,
        time: Float,
        intensity: Float,
        warp: Float
    ): ShaderBrush {
        shader.setFloatUniform("uResolution", width, height)
        shader.setFloatUniform("uTime", time)
        shader.setFloatUniform("uIntensity", intensity)
        shader.setFloatUniform("uWarp", warp)
        return ShaderBrush(shader)
    }
}
