package com.personal.calorietracker.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * The calorie ring. It sweeps to its value rather than snapping, and turns amber then red as
 * the budget is used up and passed.
 */
@Composable
fun CalorieRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 34f,
    content: @Composable () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1.25f),
        animationSpec = tween(durationMillis = 900),
        label = "calorieRingSweep",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val scheme = MaterialTheme.colorScheme
    val ringColors = when {
        animatedProgress > 1f -> listOf(scheme.error, scheme.error)
        animatedProgress > 0.85f -> listOf(scheme.tertiary, scheme.error)
        else -> listOf(scheme.primary, scheme.secondary)
    }

    Box(modifier = modifier.size(170.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(170.dp)) {
            val inset = strokeWidth / 2
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            drawArc(
                brush = Brush.sweepGradient(ringColors),
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress.coerceAtMost(1f),
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        content()
    }
}
