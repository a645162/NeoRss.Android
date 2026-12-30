package cn.konghaomin.rss.ui.anim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Staggered entrance: fades in while rising slightly and settling from a
 * near-1.0 scale. Used for list items and reader sections.
 */
@Composable
fun Modifier.staggeredEnter(
    key: Any?,
    index: Int = 0,
    stepMillis: Int = 30,
    maxStaggerSteps: Int = 8,
    durationMillis: Int = 320,
): Modifier {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        val stagger = index.coerceAtMost(maxStaggerSteps) * stepMillis
        if (stagger > 0) delay(stagger.toLong())
        progress.animateTo(1f, tween(durationMillis, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 36f
        val s = 0.985f + 0.015f * p
        scaleX = s
        scaleY = s
    }
}
