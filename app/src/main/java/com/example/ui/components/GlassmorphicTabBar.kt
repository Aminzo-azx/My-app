package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBarFill
import com.example.ui.theme.GlassBarRimBottom
import com.example.ui.theme.GlassBarRimTop
import com.example.ui.theme.GlassLensBorder
import com.example.ui.theme.GlassLensBottom
import com.example.ui.theme.GlassLensTop
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TrueBlack
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MainTab(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
) {
    LIBRARY(R.string.tab_library, Icons.Rounded.LocalLibrary, "nav_tab_library"),
    LISTEN(R.string.tab_listen, Icons.Rounded.Headphones, "nav_tab_listen"),
    READ(R.string.tab_read, Icons.AutoMirrored.Rounded.MenuBook, "nav_tab_read")
}

/**
 * Floating glassmorphic bottom tab bar supporting tap and RTL-aware horizontal drag-to-select
 * scrubbing with spring bounce settlement. Unselected icons/labels are pure white and transition
 * into Deep Mystical Blue (#0B2A6F) as the frosted liquid-glass indicator settles over them.
 */
@Composable
fun GlassmorphicTabBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = MainTab.entries
    val tabCount = tabs.size
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val latestOnSelect by rememberUpdatedState(onSelectTab)

    val bounceSpring = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    // Visual slot runs 0..(tabCount-1) in logical layout direction
    val indicatorPos = remember { Animatable(selectedTab.ordinal.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }
    var lastHapticSlot by remember { mutableIntStateOf(selectedTab.ordinal) }

    LaunchedEffect(selectedTab, isDragging, reducedMotion) {
        if (!isDragging) {
            lastHapticSlot = selectedTab.ordinal
            if (reducedMotion) {
                indicatorPos.snapTo(selectedTab.ordinal.toFloat())
            } else {
                indicatorPos.animateTo(selectedTab.ordinal.toFloat(), bounceSpring)
            }
        }
    }

    val capsuleShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 24.dp,
                    shape = capsuleShape,
                    ambientColor = DeepMysticalBlue,
                    spotColor = TrueBlack
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            GlassBarFill.copy(alpha = 0.88f),
                            GlassBarFill.copy(alpha = 0.96f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(GlassBarRimTop, GlassBarRimBottom)
                    ),
                    shape = capsuleShape
                )
                .padding(6.dp)
                .testTag("glassmorphic_tab_bar")
        ) {
            val innerWidthDp = maxWidth
            val slotWidthDp = innerWidthDp / tabCount
            val innerWidthPx = with(density) { innerWidthDp.toPx() }.coerceAtLeast(1f)
            val slotWidthPx = innerWidthPx / tabCount

            fun rawXToLogicalFloat(rawX: Float): Float {
                val normalized = ((rawX - slotWidthPx * 0.5f) / slotWidthPx)
                    .coerceIn(0f, (tabCount - 1).toFloat())
                return if (isRtl) (tabCount - 1) - normalized else normalized
            }

            fun rawXToTabIndex(rawX: Float): Int {
                val physical = (rawX / slotWidthPx).toInt().coerceIn(0, tabCount - 1)
                return if (isRtl) (tabCount - 1) - physical else physical
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isRtl, slotWidthPx) {
                        detectTapGestures { offset ->
                            val targetIdx = rawXToTabIndex(offset.x)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSelect(tabs[targetIdx])
                            scope.launch {
                                if (reducedMotion) {
                                    indicatorPos.snapTo(targetIdx.toFloat())
                                } else {
                                    indicatorPos.animateTo(targetIdx.toFloat(), bounceSpring)
                                }
                            }
                        }
                    }
                    .pointerInput(isRtl, slotWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                val targetFloat = rawXToLogicalFloat(startOffset.x)
                                scope.launch { indicatorPos.snapTo(targetFloat) }
                            },
                            onDragEnd = {
                                val settledIdx = indicatorPos.value.roundToInt().coerceIn(0, tabCount - 1)
                                isDragging = false
                                dragVelocityStretch = 0f
                                latestOnSelect(tabs[settledIdx])
                                scope.launch {
                                    if (reducedMotion) {
                                        indicatorPos.snapTo(settledIdx.toFloat())
                                    } else {
                                        indicatorPos.animateTo(settledIdx.toFloat(), bounceSpring)
                                    }
                                }
                            },
                            onDragCancel = {
                                val settledIdx = indicatorPos.value.roundToInt().coerceIn(0, tabCount - 1)
                                isDragging = false
                                dragVelocityStretch = 0f
                                scope.launch {
                                    indicatorPos.animateTo(settledIdx.toFloat(), bounceSpring)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaSlot = dragAmount / slotWidthPx
                                val signedDelta = if (isRtl) -deltaSlot else deltaSlot
                                val next = (indicatorPos.value + signedDelta)
                                    .coerceIn(-0.12f, (tabCount - 1) + 0.12f)
                                dragVelocityStretch = (abs(dragAmount) / 36f).coerceIn(0f, 0.14f)
                                val nearest = next.roundToInt().coerceIn(0, tabCount - 1)
                                if (nearest != lastHapticSlot) {
                                    lastHapticSlot = nearest
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch { indicatorPos.snapTo(next) }
                            }
                        )
                    }
            ) {
                // Draggable frosted liquid-glass indicator pill (deferred graphicsLayer translation)
                val pillShape = RoundedCornerShape(28.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            val logical = indicatorPos.value
                            val signedOffset = if (isRtl) -logical * slotWidthPx else logical * slotWidthPx
                            translationX = signedOffset
                            if (!reducedMotion) {
                                scaleX = 1f + dragVelocityStretch
                                scaleY = 1f - dragVelocityStretch * 0.45f
                            }
                        }
                        .shadow(
                            elevation = 10.dp,
                            shape = pillShape,
                            ambientColor = ElectricCyan,
                            spotColor = ElectricCyan.copy(alpha = 0.55f)
                        )
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(GlassLensTop, GlassLensBottom)
                            )
                        )
                        .border(1.dp, GlassLensBorder, pillShape)
                )

                // Crisp tab icons & labels shifting White -> Deep Mystical Blue under the glass lens
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val proximity = (1f - abs(indicatorPos.value - tab.ordinal)).coerceIn(0f, 1f)
                        val contentTint = lerp(PureWhite, DeepMysticalBlue, proximity)
                        val labelText = stringResource(tab.labelRes)
                        val isActive = tab == selectedTab

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    role = Role.Tab
                                    selected = isActive
                                    contentDescription = labelText
                                }
                                .testTag(tab.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        if (!reducedMotion) {
                                            val pop = 1f + proximity * 0.1f
                                            scaleX = pop
                                            scaleY = pop
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (proximity > 0.55f) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = contentTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
