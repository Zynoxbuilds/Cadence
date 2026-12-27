package com.example.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/** Global composition local reflecting Android's system reduced-motion / animator scale preference. */
val LocalReducedMotion = staticCompositionLocalOf { false }

fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

/** Shared weighted spring & easing tokens for Cadence's calm, restrained editorial motion. */
object CadenceMotion {
    fun snappySpring() = spring<Float>(dampingRatio = 0.86f, stiffness = 360f)
    fun signalSpring() = spring<Float>(dampingRatio = 0.88f, stiffness = 280f)
    fun settleSpring() = spring<Float>(dampingRatio = 0.92f, stiffness = 190f)
    fun navTween(reduced: Boolean) = tween<Float>(durationMillis = if (reduced) 0 else 240)
}

/** Gentle staggered entrance animation honoring system reduced-motion settings. */
fun Modifier.staggerReveal(index: Int, offsetPx: Float = 18f): Modifier = composed {
    val reduced = LocalReducedMotion.current
    var visible by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            delay((index.coerceIn(0, 8) * 32L))
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(280),
        label = "stagger_alpha"
    )
    val translateY by animateFloatAsState(
        targetValue = if (visible) 0f else offsetPx,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = 0.90f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_y"
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = translateY
    }
}

/** Subtle weighted press feedback for interactive controls. */
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.98f
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = CadenceMotion.snappySpring(),
        label = "tactile_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
