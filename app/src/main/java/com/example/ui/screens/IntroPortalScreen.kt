package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DimensionalPortalCanvas
import com.example.ui.theme.AstralMist
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TrueBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash screen featuring a true OLED black start, deep mystical blue misty ripples and volumetric
 * rays, and the app emblem emerging from — then dissolving back into — a moving fog veil.
 */
@Composable
fun IntroPortalScreen(
    onIntroFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val latestOnFinished by rememberUpdatedState(onIntroFinished)

    val revealAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val warpAnim = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(if (reducedMotion) 1f else 0.78f) }
    val emblemAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val fogVeilDrift = remember { Animatable(0f) }
    val fogVeilAlpha = remember { Animatable(if (reducedMotion) 0f else 0.78f) }

    var canSkip by remember { mutableStateOf(reducedMotion) }
    var hasNavigated by remember { mutableStateOf(false) }

    fun finishIntro() {
        if (!hasNavigated) {
            hasNavigated = true
            latestOnFinished()
        }
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(850L)
            finishIntro()
            return@LaunchedEffect
        }
        // Pitch-black cinema beat
        delay(320L)
        launch {
            revealAnim.animateTo(1f, tween(durationMillis = 1650, easing = FastOutSlowInEasing))
        }
        launch {
            fogVeilDrift.animateTo(1f, tween(durationMillis = 3600, easing = FastOutSlowInEasing))
        }
        // Part the fog to reveal the emblem
        delay(560L)
        canSkip = true
        launch {
            fogVeilAlpha.animateTo(0.18f, tween(durationMillis = 950, easing = LinearOutSlowInEasing))
        }
        launch {
            emblemAlpha.animateTo(1f, tween(durationMillis = 820, easing = LinearOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(1.0f, tween(durationMillis = 1150, easing = FastOutSlowInEasing))
        }
        delay(1050L)
        // Dissolve the emblem gracefully back into the rising misty veil before the threshold screen
        launch {
            fogVeilAlpha.animateTo(0.82f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
        }
        launch {
            emblemAlpha.animateTo(0f, tween(durationMillis = 640, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(1.12f, tween(durationMillis = 740, easing = FastOutSlowInEasing))
        }
        warpAnim.animateTo(1f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
        finishIntro()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = canSkip,
                onClick = ::finishIntro
            )
            .testTag("intro_portal_container"),
        contentAlignment = Alignment.Center
    ) {
        DimensionalPortalCanvas(
            revealIntensity = { revealAnim.value },
            warpProgress = { warpAnim.value },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = emblemAlpha.value
                    scaleX = emblemScale.value
                    scaleY = emblemScale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ElectricCyan.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mynovels_logo_1796928311406),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 1.6.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.intro_dimension_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = AstralMist.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
        }

        // Moving foreground fog veil sweeping over the logo during reveal & disappear phases
        Canvas(modifier = Modifier.fillMaxSize()) {
            val veilAlpha = fogVeilAlpha.value.coerceIn(0f, 1f)
            if (veilAlpha <= 0.01f) return@Canvas
            val drift = fogVeilDrift.value
            val leftCenter = Offset(size.width * (0.22f + drift * 0.34f), size.height * 0.44f)
            val rightCenter = Offset(size.width * (0.82f - drift * 0.34f), size.height * 0.52f)
            val radius = size.minDimension * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepMysticalBlue.copy(alpha = veilAlpha * 0.72f),
                        TrueBlack.copy(alpha = veilAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = leftCenter,
                    radius = radius
                ),
                center = leftCenter,
                radius = radius
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AstralMist.copy(alpha = veilAlpha * 0.24f),
                        DeepMysticalBlue.copy(alpha = veilAlpha * 0.62f),
                        Color.Transparent
                    ),
                    center = rightCenter,
                    radius = radius * 0.95f
                ),
                center = rightCenter,
                radius = radius * 0.95f
            )
        }

        AnimatedVisibility(
            visible = canSkip,
            enter = fadeIn(tween(450)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(R.string.intro_skip_hint),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted.copy(alpha = 0.85f)
            )
        }
    }
}
