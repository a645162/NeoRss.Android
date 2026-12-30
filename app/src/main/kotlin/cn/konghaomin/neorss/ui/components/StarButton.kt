package cn.konghaomin.rss.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Star toggle with a springy pop + slight wobble when toggled and a
 * cross-fading tint between outline grey and amber.
 */
@Composable
fun StarButton(
    starred: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Int = 22,
) {
    var first by remember { mutableStateOf(true) }
    var bump by remember { mutableStateOf(false) }
    LaunchedEffect(starred) {
        if (first) {
            first = false
        } else {
            bump = true
            delay(180)
            bump = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (bump) 1.35f else 1f,
        animationSpec = spring(dampingRatio = 0.32f, stiffness = Spring.StiffnessMedium),
        label = "starScale",
    )
    val rotation by animateFloatAsState(
        targetValue = if (bump) -14f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow),
        label = "starRotation",
    )
    val tint by animateColorAsState(
        targetValue = if (starred) Color(0xFFFFB300) else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(240),
        label = "starTint",
    )
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = if (starred) "取消星标" else "星标",
            tint = tint,
            modifier = Modifier
                .size(iconSize.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotation
                },
        )
    }
}
