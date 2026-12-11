package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.GlassBarFill
import com.example.ui.theme.GlassBarRimBottom
import com.example.ui.theme.GlassBarRimTop
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ShimmerBase
import com.example.ui.theme.ShimmerHighlight
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TrueBlack

/**
 * Shared monotonic sweep phase read exclusively in the draw phase so every visible skeleton tile
 * moves as a single uninterrupted diagonal beam of deep mystical blue across the OLED surface.
 */
@Composable
fun rememberShimmerPhase(): State<Float> {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        return remember { mutableFloatStateOf(0.5f) }
    }
    val transition = rememberInfiniteTransition(label = "unified_shimmer_phase")
    return transition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
}

/**
 * Screen-space synchronized dark-sapphire glass shimmer tile (zero per-frame recomposition).
 * Sweep direction adapts automatically to LTR and RTL layouts.
 */
@Composable
fun ShimmerBox(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    showRim: Boolean = true
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var originX by remember { mutableFloatStateOf(0f) }
    var originY by remember { mutableFloatStateOf(0f) }
    var viewportWidthPx by remember { mutableFloatStateOf(1080f) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val windowPos = coords.positionInWindow()
                originX = windowPos.x
                originY = windowPos.y
                var root = coords
                while (root.parentLayoutCoordinates != null) {
                    root = root.parentLayoutCoordinates!!
                }
                val rootW = root.size.width.toFloat()
                if (rootW > 1f) viewportWidthPx = rootW
            }
            .clip(shape)
            .background(ShimmerBase)
            .drawWithCache {
                val colors = listOf(
                    ShimmerBase,
                    ShimmerHighlight,
                    DeepCobalt.copy(alpha = 0.62f),
                    TemporalBlue.copy(alpha = 0.34f),
                    DeepCobalt.copy(alpha = 0.62f),
                    ShimmerHighlight,
                    ShimmerBase
                )
                onDrawBehind {
                    val rawPhase = phaseProvider()
                    val directedPhase = if (isRtl) 1f - rawPhase else rawPhase
                    val span = viewportWidthPx.coerceAtLeast(size.width.coerceAtLeast(1f))
                    val bandHalf = span * 0.32f
                    val slantOffset = originY * 0.22f
                    val centerInLocal = directedPhase * span - originX + (if (isRtl) slantOffset else -slantOffset)
                    val startX = centerInLocal - bandHalf
                    val endX = centerInLocal + bandHalf
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = colors,
                            start = Offset(startX, 0f),
                            end = Offset(endX, size.height * 0.55f + bandHalf * 0.35f)
                        )
                    )
                }
            }
            .then(
                if (showRim) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = GlassBarRimTop.copy(alpha = 0.14f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
    )
}

/**
 * In-place progressive swap replacing a dimension-matched skeleton block with its real content
 * once its sequential slot unlocks, preserving scroll anchor and surrounding shimmer tiles.
 */
@Composable
fun ProgressiveSkeletonSlot(
    isRevealed: Boolean,
    label: String,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = isRevealed,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(durationMillis = 520, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(durationMillis = 540, easing = FastOutSlowInEasing)) {
                        (it / 12).coerceIn(8, 36)
                    }) togetherWith fadeOut(tween(durationMillis = 320, easing = FastOutSlowInEasing))
            }
        },
        label = label,
        modifier = modifier
    ) { revealed ->
        if (revealed) {
            content()
        } else {
            skeleton()
        }
    }
}

@Composable
fun LibraryHeaderSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_slot_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(phaseProvider, Modifier.width(152.dp).height(30.dp), RoundedCornerShape(10.dp))
            ShimmerBox(phaseProvider, Modifier.width(196.dp).height(14.dp), RoundedCornerShape(8.dp))
        }
        ShimmerBox(phaseProvider, Modifier.size(48.dp), CircleShape)
    }
}

@Composable
fun LibrarySearchSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(GlassSurface.copy(alpha = 0.72f))
            .border(1.dp, GlassBarRimTop.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp)
            .testTag("skeleton_slot_search"),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShimmerBox(phaseProvider, Modifier.size(20.dp), CircleShape, showRim = false)
            ShimmerBox(phaseProvider, Modifier.width(188.dp).height(14.dp), RoundedCornerShape(8.dp), showRim = false)
        }
    }
}

@Composable
fun LibraryFilterChipsSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_slot_chips"),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false
    ) {
        items(5) { idx ->
            ShimmerBox(
                phaseProvider = phaseProvider,
                modifier = Modifier
                    .width((64 + (idx % 3) * 24).dp)
                    .height(38.dp),
                shape = RoundedCornerShape(50)
            )
        }
    }
}

@Composable
fun ContinueReadingSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_slot_continue"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(phaseProvider, Modifier.width(148.dp).height(22.dp), RoundedCornerShape(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(GlassSurface.copy(alpha = 0.78f))
                .border(1.dp, GlassBarRimTop.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBox(
                    phaseProvider = phaseProvider,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.74f),
                    shape = RoundedCornerShape(16.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(phaseProvider, Modifier.width(86.dp).height(18.dp), RoundedCornerShape(50))
                        ShimmerBox(phaseProvider, Modifier.fillMaxWidth(0.86f).height(20.dp), RoundedCornerShape(8.dp))
                        ShimmerBox(phaseProvider, Modifier.fillMaxWidth(0.55f).height(13.dp), RoundedCornerShape(7.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShimmerBox(phaseProvider, Modifier.fillMaxWidth().height(5.dp), RoundedCornerShape(50), showRim = false)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShimmerBox(phaseProvider, Modifier.width(38.dp).height(12.dp), RoundedCornerShape(6.dp), showRim = false)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ShimmerBox(phaseProvider, Modifier.size(40.dp), CircleShape)
                                ShimmerBox(phaseProvider, Modifier.size(40.dp), CircleShape)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookshelfSwimlaneSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier,
    slotTag: String = "skeleton_slot_swimlane"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(slotTag),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(
            phaseProvider = phaseProvider,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .width(168.dp)
                .height(22.dp),
            shape = RoundedCornerShape(8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = false
        ) {
            items(3) {
                Column(
                    modifier = Modifier.width(138.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShimmerBox(
                        phaseProvider = phaseProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    ShimmerBox(phaseProvider, Modifier.width(112.dp).height(14.dp), RoundedCornerShape(7.dp))
                    ShimmerBox(phaseProvider, Modifier.width(76.dp).height(11.dp), RoundedCornerShape(6.dp))
                }
            }
        }
    }
}

@Composable
fun AllNovelsSectionSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier,
    rowCount: Int = 3
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("skeleton_slot_all_novels"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShimmerBox(phaseProvider, Modifier.width(178.dp).height(22.dp), RoundedCornerShape(8.dp))
        repeat(rowCount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassSurface.copy(alpha = 0.68f))
                    .border(1.dp, GlassBarRimTop.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShimmerBox(
                    phaseProvider = phaseProvider,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.75f),
                    shape = RoundedCornerShape(12.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShimmerBox(phaseProvider, Modifier.fillMaxWidth(0.72f).height(15.dp), RoundedCornerShape(7.dp))
                    ShimmerBox(phaseProvider, Modifier.fillMaxWidth(0.46f).height(12.dp), RoundedCornerShape(6.dp))
                }
                ShimmerBox(phaseProvider, Modifier.size(38.dp), CircleShape)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Pixel-matched floating glass capsule skeleton shown during the initial 7-second skeleton launch
 * hold before seamlessly crossfading into the interactive GlassmorphicTabBar.
 */
@Composable
fun GlassmorphicTabBarSkeleton(
    phaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val capsuleShape = RoundedCornerShape(34.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("glassmorphic_tab_bar_skeleton"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = capsuleShape,
                    ambientColor = DeepMysticalBlue,
                    spotColor = TrueBlack
                )
                .clip(capsuleShape)
                .background(GlassBarFill.copy(alpha = 0.88f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(GlassBarRimTop.copy(alpha = 0.35f), GlassBarRimBottom)),
                    shape = capsuleShape
                )
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ShimmerBox(phaseProvider, Modifier.size(22.dp), CircleShape, showRim = false)
                    ShimmerBox(phaseProvider, Modifier.width(44.dp).height(9.dp), RoundedCornerShape(50), showRim = false)
                }
            }
        }
    }
}
