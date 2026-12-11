package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ShimmerBase
import com.example.ui.theme.ShimmerHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun rememberShimmerPhase(): State<Float> {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        return remember { mutableFloatStateOf(0.5f) }
    }
    val transition = rememberInfiniteTransition(label = "auto_shimmer_phase")
    return transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
}

/**
 * Draw-phase metallic deep-blue shimmer skeleton box matching the zero-recomposition pattern.
 */
@Composable
fun ShimmerBox(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(ShimmerBase)
            .drawWithCache {
                val colors = listOf(
                    ShimmerBase,
                    ShimmerHighlight,
                    DeepCobalt.copy(alpha = 0.55f),
                    ShimmerHighlight,
                    ShimmerBase
                )
                onDrawBehind {
                    val phase = phaseProvider()
                    val width = size.width.coerceAtLeast(1f)
                    val height = size.height.coerceAtLeast(1f)
                    val startX = (phase - 0.45f) * width
                    val endX = (phase + 0.45f) * width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = colors,
                            start = Offset(startX, 0f),
                            end = Offset(endX, height * 0.65f)
                        )
                    )
                }
            }
    )
}

/**
 * Staggered entrance container revealing loaded sections sequentially using deferred graphicsLayer
 * reads (zero recomposition per frame).
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    stepDelayMillis: Long = 75L,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val offsetAnim = remember { Animatable(if (reducedMotion) 0f else 28f) }

    LaunchedEffect(index, reducedMotion) {
        if (reducedMotion) {
            alphaAnim.snapTo(1f)
            offsetAnim.snapTo(0f)
            return@LaunchedEffect
        }
        delay((index.coerceAtMost(8)) * stepDelayMillis)
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            offsetAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetAnim.value * density
        }
    ) {
        content()
    }
}

/**
 * Skeleton mirror of the Spotify-style Discovery Library Feed.
 */
@Composable
fun LibrarySkeletonFeed(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val phaseState = rememberShimmerPhase()
    val phaseProvider = { phaseState.value }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        userScrollEnabled = false
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(phaseProvider, Modifier.width(148.dp).height(30.dp))
                    ShimmerBox(phaseProvider, Modifier.width(190.dp).height(14.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShimmerBox(phaseProvider, Modifier.width(44.dp).height(44.dp), RoundedCornerShape(50))
                    ShimmerBox(phaseProvider, Modifier.width(44.dp).height(44.dp), RoundedCornerShape(50))
                }
            }
        }
        item {
            ShimmerBox(
                phaseProvider = phaseProvider,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp)
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = false
            ) {
                items(5) { idx ->
                    ShimmerBox(
                        phaseProvider = phaseProvider,
                        modifier = Modifier
                            .width((68 + (idx % 3) * 22).dp)
                            .height(36.dp),
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShimmerBox(phaseProvider, Modifier.width(140.dp).height(20.dp))
                ShimmerBox(
                    phaseProvider = phaseProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp),
                    shape = RoundedCornerShape(24.dp)
                )
            }
        }
        items(2) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerBox(
                    phaseProvider = phaseProvider,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .width(164.dp)
                        .height(20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    userScrollEnabled = false
                ) {
                    items(3) {
                        Column(
                            modifier = Modifier.width(134.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShimmerBox(
                                phaseProvider = phaseProvider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            ShimmerBox(phaseProvider, Modifier.width(110.dp).height(14.dp))
                            ShimmerBox(phaseProvider, Modifier.width(74.dp).height(11.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
