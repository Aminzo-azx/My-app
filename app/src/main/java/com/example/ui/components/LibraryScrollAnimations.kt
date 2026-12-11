package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AbyssalBlue
import com.example.ui.theme.AstralMist
import com.example.ui.theme.BranchBarkDark
import com.example.ui.theme.BranchBarkMid
import com.example.ui.theme.BranchBarkRim
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LeafDeep
import com.example.ui.theme.LeafEmerald
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePinkDeep
import com.example.ui.theme.RosePinkMid
import com.example.ui.theme.RosePinkSoft
import com.example.ui.theme.SpiderRim
import com.example.ui.theme.SpiderSilhouette
import com.example.ui.theme.SpiderSilk
import com.example.ui.theme.SpiderSilkFaint
import com.example.ui.theme.TrueBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Stable
class LibraryScrollMotionState {
    var scrollProgress by mutableFloatStateOf(0f)
    var scrollPixels by mutableFloatStateOf(0f)
    var isScrollingDown by mutableStateOf(true)
    var isSpiderAnchored by mutableStateOf(false)
    var anchoredWebExtent by mutableFloatStateOf(0f)
    var branchArmed by mutableStateOf(false)
    var branchPeakBottom by mutableFloatStateOf(0.65f)
    var branchTargetProgress by mutableFloatStateOf(0f)

    fun resetAfterSelection() {
        isSpiderAnchored = false
        branchArmed = false
        branchTargetProgress = 0f
    }
}

/**
 * Plain Compose state holder tracking scroll progress, pause-at-midpoint spider anchor, and
 * reversible upward tree-branch bloom/collapse progress.
 */
@Composable
fun rememberLibraryScrollMotionState(listState: LazyListState): LibraryScrollMotionState {
    val state = remember(listState) { LibraryScrollMotionState() }

    val progressAndPixels by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            if (totalItems <= 1 || visibleItems.isEmpty()) {
                0f to 0f
            } else {
                val avgItemHeight = visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
                val estimatedTotalPx = avgItemHeight * totalItems
                val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset)
                    .coerceAtLeast(1)
                val maxScrollPx = (estimatedTotalPx - viewportPx).coerceAtLeast(1f)
                val currentPx = (listState.firstVisibleItemIndex * avgItemHeight) +
                    listState.firstVisibleItemScrollOffset
                val rawProgress = if (!listState.canScrollForward && currentPx > 0f) {
                    1f
                } else {
                    (currentPx / maxScrollPx).coerceIn(0f, 1f)
                }
                rawProgress to currentPx
            }
        }
    }

    LaunchedEffect(listState) {
        var previousProgress = 0f
        snapshotFlow { progressAndPixels }
            .distinctUntilChanged()
            .collect { (progress, pixels) ->
                val delta = progress - previousProgress
                state.scrollProgress = progress
                state.scrollPixels = pixels

                if (delta > 0.002f) {
                    state.isScrollingDown = true
                    if (progress >= 0.56f) {
                        state.branchArmed = true
                        state.branchPeakBottom = max(state.branchPeakBottom, progress)
                    }
                    // Moving away significantly releases the anchored spider until the next pause
                    if (state.isSpiderAnchored && progress > state.anchoredWebExtent + 0.14f) {
                        state.isSpiderAnchored = false
                    }
                } else if (delta < -0.002f) {
                    state.isScrollingDown = false
                    // Returning near the very top retracts both spider and branch cleanly
                    if (progress <= 0.14f) {
                        state.isSpiderAnchored = false
                    }
                }

                // Reversible upward bloom: grows as user climbs from lower region, collapses along
                // the exact same trajectory if the user scrolls back down before reaching the top.
                if (state.branchArmed) {
                    val span = (state.branchPeakBottom - 0.06f).coerceAtLeast(0.28f)
                    val climb = ((state.branchPeakBottom - progress) / span).coerceIn(0f, 1f)
                    state.branchTargetProgress = climb
                    if (progress <= 0.03f) {
                        state.branchArmed = false
                        state.branchTargetProgress = 0f
                    }
                } else {
                    state.branchTargetProgress = 0f
                }

                previousProgress = progress
            }
    }

    // Stateful trigger: when user stops scrolling inside the middle stretch while heading down,
    // lock the spider silk web and drop the miniature spider with a pointing leg and '?' badge.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling) {
                    val p = state.scrollProgress
                    if (state.isScrollingDown && !state.branchArmed && p in 0.18f..0.78f) {
                        delay(420L)
                        if (!listState.isScrollInProgress && state.isScrollingDown) {
                            state.anchoredWebExtent = state.scrollProgress
                            state.isSpiderAnchored = true
                        }
                    } else if (p < 0.14f) {
                        state.isSpiderAnchored = false
                    }
                }
            }
    }

    return state
}

/**
 * Multi-layer parallax OLED black + deep mystical blue fog backdrop.
 */
@Composable
fun LibraryParallaxBackdrop(
    scrollPixelsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = TrueBlack)
        val scroll = if (reducedMotion) 0f else scrollPixelsProvider()

        // Layer 1 (slowest 0.15x)
        val topGlowCenter = Offset(size.width * 0.5f, size.height * 0.12f - scroll * 0.15f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DeepMysticalBlue.copy(alpha = 0.58f),
                    MidnightSapphire.copy(alpha = 0.28f),
                    Color.Transparent
                ),
                center = topGlowCenter,
                radius = size.maxDimension * 0.55f
            ),
            center = topGlowCenter,
            radius = size.maxDimension * 0.55f
        )

        // Layer 2 (mid 0.30x drifting sapphire pocket)
        val midY = ((size.height * 0.58f - scroll * 0.30f) % (size.height * 1.3f))
            .let { if (it < -size.height * 0.2f) it + size.height * 1.3f else it }
        val midGlowCenter = Offset(size.width * 0.16f, midY)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AbyssalBlue.copy(alpha = 0.72f),
                    ElectricCyan.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = midGlowCenter,
                radius = size.minDimension * 0.62f
            ),
            center = midGlowCenter,
            radius = size.minDimension * 0.62f,
            blendMode = BlendMode.Screen
        )

        // Layer 3 (faster 0.46x lower misty sheen)
        val lowY = ((size.height * 0.92f - scroll * 0.46f) % (size.height * 1.4f))
            .let { if (it < -size.height * 0.25f) it + size.height * 1.4f else it }
        val lowGlowCenter = Offset(size.width * 0.86f, lowY)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DeepMysticalBlue.copy(alpha = 0.38f),
                    AstralMist.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = lowGlowCenter,
                radius = size.minDimension * 0.54f
            ),
            center = lowGlowCenter,
            radius = size.minDimension * 0.54f,
            blendMode = BlendMode.Screen
        )
    }
}

private data class FallingPetalSeed(
    val branchFraction: Float,
    val phase: Float,
    val speed: Float,
    val driftDp: Float,
    val sizeDp: Float
)

/**
 * Non-intercepting overlay drawing:
 * 1) Scroll-driven extending/retracting corner spider web thread.
 * 2) Stateful descending spider with pointing front leg & glowing '?' bubble when paused mid-list.
 * 3) Reversible blooming tree branch with pink roses & drifting petals while climbing up from below.
 */
@Composable
fun LibraryScrollStoryOverlay(
    motionState: LibraryScrollMotionState,
    modifier: Modifier = Modifier
) {
    if (LocalReducedMotion.current) return

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val spiderDropState = animateFloatAsState(
        targetValue = if (motionState.isSpiderAnchored) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "spider_drop"
    )

    val branchSmoothState = animateFloatAsState(
        targetValue = motionState.branchTargetProgress,
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "branch_growth"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "library_story_loop")
    val ambientPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "story_phase"
    )

    val petalSeeds = remember {
        listOf(
            FallingPetalSeed(0.50f, 0.05f, 1.0f, 18f, 6.2f),
            FallingPetalSeed(0.62f, 0.24f, 0.85f, 22f, 5.2f),
            FallingPetalSeed(0.73f, 0.42f, 1.12f, 15f, 6.8f),
            FallingPetalSeed(0.84f, 0.61f, 0.92f, 25f, 5.6f),
            FallingPetalSeed(0.92f, 0.78f, 1.06f, 20f, 6.0f),
            FallingPetalSeed(0.67f, 0.90f, 0.78f, 16f, 4.9f)
        )
    }

    val measure = remember { PathMeasure() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val phase = ambientPhaseState.value
        val swayRad = phase * 2f * PI.toFloat()

        // 1 & 2: Spider silk strand & descending pointer spider on the trailing edge
        val effectiveWeb = when {
            motionState.isSpiderAnchored -> motionState.anchoredWebExtent
            motionState.branchArmed && branchSmoothState.value > 0.22f ->
                (motionState.scrollProgress * (1f - branchSmoothState.value)).coerceAtLeast(0f)
            else -> motionState.scrollProgress
        }
        if (effectiveWeb > 0.015f || spiderDropState.value > 0.01f) {
            drawSpiderWebAndCompanion(
                webProgress = effectiveWeb.coerceIn(0f, 1f),
                spiderPresence = spiderDropState.value.coerceIn(0f, 1f),
                swayRad = swayRad,
                onLeftEdge = isRtl
            )
        }

        // 3: Reversible blooming tree branch with pink roses & drifting petals on the leading lower edge
        val branchProgress = branchSmoothState.value.coerceIn(0f, 1f)
        if (branchProgress > 0.015f) {
            drawReversibleRoseBranch(
                progress = branchProgress,
                phase = phase,
                swayRad = swayRad,
                fromRightEdge = isRtl,
                measure = measure,
                petalSeeds = petalSeeds
            )
        }
    }
}

private fun DrawScope.drawSpiderWebAndCompanion(
    webProgress: Float,
    spiderPresence: Float,
    swayRad: Float,
    onLeftEdge: Boolean
) {
    val edgeMargin = 22.dp.toPx()
    val anchorX = if (onLeftEdge) edgeMargin else size.width - edgeMargin
    val cornerX = if (onLeftEdge) 0f else size.width
    val inwardSign = if (onLeftEdge) 1f else -1f

    // Delicate corner cobweb fanning subtly with scroll extension
    val webFanRadius = (28f + webProgress * 38f).dp.toPx()
    val spokes = 5
    for (i in 0..spokes) {
        val frac = i / spokes.toFloat()
        val angle = frac * (PI.toFloat() * 0.48f)
        val end = Offset(
            x = cornerX + inwardSign * cos(angle) * webFanRadius,
            y = sin(angle) * webFanRadius
        )
        drawLine(
            color = SpiderSilkFaint.copy(alpha = (0.35f + webProgress * 0.45f).coerceAtMost(0.8f)),
            start = Offset(cornerX, 0f),
            end = end,
            strokeWidth = 0.9.dp.toPx()
        )
    }
    for (ring in 1..3) {
        val r = webFanRadius * (ring / 3.2f)
        val ringPath = Path()
        for (i in 0..spokes) {
            val angle = (i / spokes.toFloat()) * (PI.toFloat() * 0.48f)
            val sag = if (i in 1 until spokes) 0.90f else 1f
            val pt = Offset(
                x = cornerX + inwardSign * cos(angle) * r * sag,
                y = sin(angle) * r * sag
            )
            if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = ringPath,
            color = SpiderSilkFaint.copy(alpha = (0.3f + webProgress * 0.4f).coerceAtMost(0.75f)),
            style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Vertical silk drop thread extending proportionally down the library feed
    val maxThreadLength = size.height * 0.78f
    val threadEndY = (24.dp.toPx() + webProgress * maxThreadLength).coerceAtMost(size.height * 0.82f)
    val swayX = sin(swayRad * 1.4f) * (3.5.dp.toPx() * webProgress)
    val threadPath = Path().apply {
        moveTo(anchorX, 0f)
        quadraticTo(
            anchorX + swayX * 0.6f,
            threadEndY * 0.52f,
            anchorX + swayX,
            threadEndY
        )
    }
    drawPath(
        path = threadPath,
        brush = Brush.verticalGradient(
            colors = listOf(SpiderSilk, SpiderSilk.copy(alpha = 0.68f), ElectricCyan.copy(alpha = 0.75f)),
            startY = 0f,
            endY = threadEndY
        ),
        style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
    )

    // Tiny luminous dewdrop on the silk tip while moving
    val tip = Offset(anchorX + swayX, threadEndY)
    drawCircle(
        color = AstralMist.copy(alpha = 0.85f),
        radius = 2.6.dp.toPx(),
        center = tip
    )

    if (spiderPresence <= 0.02f) return

    // Descending miniature gothic spider positioned along the anchored thread pointing to a book
    val spiderCenter = Offset(
        x = anchorX + swayX,
        y = (threadEndY - 34.dp.toPx() * (1f - spiderPresence)).coerceIn(78.dp.toPx(), size.height * 0.68f)
    )
    val bodyR = 8.dp.toPx() * spiderPresence
    val headCenter = Offset(spiderCenter.x + inwardSign * 2.dp.toPx(), spiderCenter.y + bodyR * 0.92f)
    val headR = 5.2.dp.toPx() * spiderPresence
    val legStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Three folded side legs + opposite four legs
    val outerOffsets = listOf(-0.9f, -0.3f, 0.35f, 0.95f)
    outerOffsets.forEachIndexed { idx, slope ->
        val wiggle = sin(swayRad * 3.2f + idx) * 1.4.dp.toPx()
        val knee = Offset(
            spiderCenter.x - inwardSign * (11.dp.toPx() * spiderPresence),
            spiderCenter.y + slope * 8.dp.toPx() + wiggle
        )
        val foot = Offset(
            spiderCenter.x - inwardSign * (14.5.dp.toPx() * spiderPresence),
            spiderCenter.y + slope * 13.dp.toPx() + 3.dp.toPx()
        )
        val leg = Path().apply {
            moveTo(spiderCenter.x, spiderCenter.y + slope * 2.dp.toPx())
            lineTo(knee.x, knee.y)
            lineTo(foot.x, foot.y)
        }
        drawPath(leg, SpiderRim.copy(alpha = 0.9f * spiderPresence), style = legStroke)
    }
    listOf(-0.85f, -0.2f, 0.45f).forEachIndexed { idx, slope ->
        val wiggle = cos(swayRad * 3.0f + idx) * 1.3.dp.toPx()
        val knee = Offset(
            spiderCenter.x + inwardSign * (10.dp.toPx() * spiderPresence),
            spiderCenter.y + slope * 8.dp.toPx() + wiggle
        )
        val foot = Offset(
            spiderCenter.x + inwardSign * (13.dp.toPx() * spiderPresence),
            spiderCenter.y + slope * 13.dp.toPx() + 2.dp.toPx()
        )
        val leg = Path().apply {
            moveTo(spiderCenter.x, spiderCenter.y + slope * 2.dp.toPx())
            lineTo(knee.x, knee.y)
            lineTo(foot.x, foot.y)
        }
        drawPath(leg, SpiderRim.copy(alpha = 0.9f * spiderPresence), style = legStroke)
    }

    // Extended pointing front leg gesturing playfully toward the adjacent book card
    val pointBounce = sin(swayRad * 4.5f) * 2.8.dp.toPx()
    val pointerTip = Offset(
        headCenter.x + inwardSign * (24.dp.toPx() * spiderPresence + pointBounce),
        headCenter.y + 1.dp.toPx()
    )
    drawLine(
        color = ElectricCyan.copy(alpha = spiderPresence),
        start = headCenter,
        end = pointerTip,
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = PureWhite.copy(alpha = spiderPresence),
        radius = 2.2.dp.toPx(),
        center = pointerTip
    )

    // Abdomen & head
    drawCircle(
        color = SpiderSilhouette.copy(alpha = 0.96f * spiderPresence),
        radius = bodyR,
        center = spiderCenter
    )
    drawCircle(
        color = SpiderRim.copy(alpha = 0.85f * spiderPresence),
        radius = bodyR,
        center = spiderCenter,
        style = Stroke(width = 1.2.dp.toPx())
    )
    drawCircle(
        color = SpiderSilhouette.copy(alpha = 0.96f * spiderPresence),
        radius = headR,
        center = headCenter
    )
    // Two glowing cyan eyes gazing toward the book
    val eyeY = headCenter.y + 0.8.dp.toPx()
    drawCircle(
        color = ElectricCyan.copy(alpha = spiderPresence),
        radius = 1.5.dp.toPx(),
        center = Offset(headCenter.x + inwardSign * 2.1.dp.toPx(), eyeY - 1.dp.toPx())
    )
    drawCircle(
        color = ElectricCyan.copy(alpha = spiderPresence),
        radius = 1.5.dp.toPx(),
        center = Offset(headCenter.x + inwardSign * 2.3.dp.toPx(), eyeY + 1.6.dp.toPx())
    )

    // Glowing '?' question-mark medallion hovering above the anchored spider
    val badgeBob = sin(swayRad * 3.0f) * 2.6.dp.toPx()
    val badgeCenter = Offset(
        x = spiderCenter.x + inwardSign * 14.dp.toPx(),
        y = spiderCenter.y - 24.dp.toPx() + badgeBob
    )
    val badgeRadius = 11.5.dp.toPx() * spiderPresence
    drawCircle(
        color = DeepMysticalBlue.copy(alpha = 0.92f * spiderPresence),
        radius = badgeRadius,
        center = badgeCenter
    )
    drawCircle(
        color = ElectricCyan.copy(alpha = 0.92f * spiderPresence),
        radius = badgeRadius,
        center = badgeCenter,
        style = Stroke(width = 1.3.dp.toPx())
    )
    // Vector '?' glyph drawn natively so it renders razor-sharp across densities
    val qScale = spiderPresence * density
    val qPath = Path().apply {
        moveTo(badgeCenter.x - 3.2f * qScale, badgeCenter.y - 2.6f * qScale)
        cubicTo(
            badgeCenter.x - 3.2f * qScale, badgeCenter.y - 6.4f * qScale,
            badgeCenter.x + 3.6f * qScale, badgeCenter.y - 6.4f * qScale,
            badgeCenter.x + 3.4f * qScale, badgeCenter.y - 2.2f * qScale
        )
        cubicTo(
            badgeCenter.x + 3.2f * qScale, badgeCenter.y + 0.2f * qScale,
            badgeCenter.x, badgeCenter.y + 0.4f * qScale,
            badgeCenter.x, badgeCenter.y + 2.7f * qScale
        )
    }
    drawPath(
        path = qPath,
        color = PureWhite.copy(alpha = spiderPresence),
        style = Stroke(width = 2.dp.toPx() * spiderPresence, cap = StrokeCap.Round)
    )
    drawCircle(
        color = PureWhite.copy(alpha = spiderPresence),
        radius = 1.35.dp.toPx() * spiderPresence,
        center = Offset(badgeCenter.x, badgeCenter.y + 5.6f * qScale)
    )
}

private fun DrawScope.drawReversibleRoseBranch(
    progress: Float,
    phase: Float,
    swayRad: Float,
    fromRightEdge: Boolean,
    measure: PathMeasure,
    petalSeeds: List<FallingPetalSeed>
) {
    val startX = if (fromRightEdge) size.width + 6.dp.toPx() else -6.dp.toPx()
    val inward = if (fromRightEdge) -1f else 1f
    val baseY = size.height * 0.86f
    val breeze = sin(swayRad * 1.2f) * 4.dp.toPx() * progress

    // Graceful sweeping organic primary bough climbing upward and inward
    val fullTrunk = Path().apply {
        moveTo(startX, baseY)
        cubicTo(
            startX + inward * size.width * 0.14f, baseY - size.height * 0.14f,
            startX + inward * size.width * 0.04f, baseY - size.height * 0.36f,
            startX + inward * size.width * 0.24f + breeze, baseY - size.height * 0.56f
        )
    }

    measure.setPath(fullTrunk, false)
    val trunkLen = measure.length
    val grownTrunk = Path()
    measure.getSegment(0f, trunkLen * progress, grownTrunk, true)

    drawPath(
        path = grownTrunk,
        brush = Brush.verticalGradient(
            colors = listOf(BranchBarkMid, BranchBarkDark),
            startY = baseY - size.height * 0.58f,
            endY = baseY
        ),
        style = Stroke(width = (5.5f * (0.4f + 0.6f * progress)).dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = grownTrunk,
        color = BranchBarkRim.copy(alpha = 0.55f * progress),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Secondary twigs emerging at staggered reversible thresholds
    data class TwigSpec(val attachFrac: Float, val dxFrac: Float, val dyFrac: Float, val startAt: Float)
    val twigs = listOf(
        TwigSpec(0.36f, 0.13f, -0.07f, 0.28f),
        TwigSpec(0.58f, 0.16f, -0.10f, 0.46f),
        TwigSpec(0.76f, -0.07f, -0.09f, 0.62f),
        TwigSpec(0.90f, 0.11f, -0.07f, 0.74f)
    )

    twigs.forEach { twig ->
        val localP = ((progress - twig.startAt) / 0.26f).coerceIn(0f, 1f)
        if (localP <= 0.01f) return@forEach
        val origin = measure.getPosition(trunkLen * twig.attachFrac)
        val end = Offset(
            origin.x + inward * size.width * twig.dxFrac * localP + breeze * 0.5f,
            origin.y + size.height * twig.dyFrac * localP
        )
        val ctrl = Offset(
            (origin.x + end.x) * 0.5f,
            origin.y + size.height * twig.dyFrac * 0.22f * localP
        )
        val twigPath = Path().apply {
            moveTo(origin.x, origin.y)
            quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
        }
        drawPath(
            path = twigPath,
            color = BranchBarkMid,
            style = Stroke(width = (2.8f * localP).dp.toPx(), cap = StrokeCap.Round)
        )
        // Companion emerald leaf
        val leafP = ((localP - 0.25f) / 0.75f).coerceIn(0f, 1f)
        if (leafP > 0.02f) {
            drawLeaf(
                anchor = ctrl,
                angleDeg = if (fromRightEdge) -145f else -35f,
                scale = leafP
            )
            drawLeaf(
                anchor = Offset((ctrl.x + end.x) * 0.5f, (ctrl.y + end.y) * 0.5f),
                angleDeg = if (fromRightEdge) 135f else 45f,
                scale = leafP * 0.85f
            )
        }
        // Blooming layered pink rose at twig tip
        val roseP = ((localP - 0.42f) / 0.58f).coerceIn(0f, 1f)
        if (roseP > 0.02f) {
            drawPinkRose(center = end, bloom = roseP, radiusDp = 11.5f)
        }
    }

    // Crown pink rose blossoming at the very tip of the branch
    val tipBloom = ((progress - 0.78f) / 0.22f).coerceIn(0f, 1f)
    if (tipBloom > 0.02f) {
        val tipPos = measure.getPosition(trunkLen * progress)
        drawPinkRose(center = tipPos, bloom = tipBloom, radiusDp = 13.5f)
    }

    // Gently falling pink rose petals visible while blossoms are open
    val petalAlphaFactor = ((progress - 0.44f) / 0.40f).coerceIn(0f, 1f)
    if (petalAlphaFactor > 0.02f) {
        petalSeeds.forEach { seed ->
            val fallT = (seed.phase + phase * seed.speed) % 1f
            val sourcePos = measure.getPosition(trunkLen * (seed.branchFraction * progress))
            val px = sourcePos.x + inward * (fallT * 28.dp.toPx()) +
                sin(fallT * 2f * PI.toFloat() + seed.phase * 9f) * seed.driftDp.dp.toPx()
            val py = sourcePos.y + fallT * (size.height * 0.34f)
            val fade = sin(fallT * PI.toFloat()).coerceIn(0f, 1f) * petalAlphaFactor * 0.86f
            if (fade > 0.02f) {
                val pSize = seed.sizeDp.dp.toPx()
                rotate(degrees = fallT * 220f + seed.phase * 180f, pivot = Offset(px, py)) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(RosePinkSoft.copy(alpha = fade), RosePinkMid.copy(alpha = fade)),
                            center = Offset(px, py),
                            radius = pSize
                        ),
                        topLeft = Offset(px - pSize * 0.75f, py - pSize * 0.45f),
                        size = Size(pSize * 1.5f, pSize * 0.9f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawLeaf(anchor: Offset, angleDeg: Float, scale: Float) {
    val len = 13.dp.toPx() * scale
    val wid = 5.5.dp.toPx() * scale
    rotate(degrees = angleDeg, pivot = anchor) {
        val path = Path().apply {
            moveTo(anchor.x, anchor.y)
            quadraticTo(anchor.x + len * 0.5f, anchor.y - wid, anchor.x + len, anchor.y)
            quadraticTo(anchor.x + len * 0.5f, anchor.y + wid, anchor.x, anchor.y)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(LeafDeep, LeafEmerald),
                start = anchor,
                end = Offset(anchor.x + len, anchor.y)
            )
        )
    }
}

private fun DrawScope.drawPinkRose(center: Offset, bloom: Float, radiusDp: Float) {
    val maxR = radiusDp.dp.toPx() * bloom
    // Soft ambient rose glow against the dark OLED obsidian canvas
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(RosePinkMid.copy(alpha = 0.35f * bloom), Color.Transparent),
            center = center,
            radius = maxR * 1.9f
        ),
        center = center,
        radius = maxR * 1.9f,
        blendMode = BlendMode.Screen
    )
    // Outer ring of 5 lush deep-pink petals
    for (i in 0 until 5) {
        val angle = (i * 72f) * (PI.toFloat() / 180f)
        val petalOffset = Offset(
            center.x + cos(angle) * maxR * 0.46f,
            center.y + sin(angle) * maxR * 0.46f
        )
        drawCircle(
            color = RosePinkDeep.copy(alpha = 0.92f),
            radius = maxR * 0.56f,
            center = petalOffset
        )
    }
    // Middle ring of 4 soft mid-pink petals
    for (i in 0 until 4) {
        val angle = (i * 90f + 24f) * (PI.toFloat() / 180f)
        val petalOffset = Offset(
            center.x + cos(angle) * maxR * 0.28f,
            center.y + sin(angle) * maxR * 0.28f
        )
        drawCircle(
            color = RosePinkMid,
            radius = maxR * 0.42f,
            center = petalOffset
        )
    }
    // Delicate blush core highlight
    drawCircle(
        color = RosePinkSoft,
        radius = maxR * 0.26f,
        center = center
    )
}
