package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalReducedMotion

/**
 * Reusable Squash & Stretch elastic press modifier with subtle pointer hover lift.
 * Follows chrisbanes/skills deferred-read discipline: animated scales are read strictly inside
 * graphicsLayer during the draw phase to avoid per-frame recomposition.
 */
fun Modifier.elasticClickable(
    enabled: Boolean = true,
    boundedRipple: Boolean = true,
    role: Role? = null,
    pressScaleX: Float = 1.038f,
    pressScaleY: Float = 0.935f,
    hoverScale: Float = 1.024f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val reducedMotion = LocalReducedMotion.current

    val springSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val targetX = when {
        reducedMotion || !enabled -> 1f
        isPressed -> pressScaleX
        isHovered -> hoverScale
        else -> 1f
    }
    val targetY = when {
        reducedMotion || !enabled -> 1f
        isPressed -> pressScaleY
        isHovered -> hoverScale
        else -> 1f
    }

    val scaleXState = animateFloatAsState(
        targetValue = targetX,
        animationSpec = springSpec,
        label = "elastic_scale_x"
    )
    val scaleYState = animateFloatAsState(
        targetValue = targetY,
        animationSpec = springSpec,
        label = "elastic_scale_y"
    )

    this
        .graphicsLayer {
            scaleX = scaleXState.value
            scaleY = scaleYState.value
        }
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = boundedRipple, color = ElectricCyan.copy(alpha = 0.35f)),
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * Lightweight elastic press modifier for elements that already attach their own click handling
 * (such as Material buttons or custom pointerInput triggers).
 */
fun Modifier.elasticScale(
    interactionSource: MutableInteractionSource,
    pressScaleX: Float = 1.042f,
    pressScaleY: Float = 0.93f,
    hoverScale: Float = 1.025f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val reducedMotion = LocalReducedMotion.current

    val springSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val scaleXState = animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            isPressed -> pressScaleX
            isHovered -> hoverScale
            else -> 1f
        },
        animationSpec = springSpec,
        label = "elastic_btn_x"
    )
    val scaleYState = animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            isPressed -> pressScaleY
            isHovered -> hoverScale
            else -> 1f
        },
        animationSpec = springSpec,
        label = "elastic_btn_y"
    )

    this
        .graphicsLayer {
            scaleX = scaleXState.value
            scaleY = scaleYState.value
        }
        .hoverable(interactionSource = interactionSource)
}
