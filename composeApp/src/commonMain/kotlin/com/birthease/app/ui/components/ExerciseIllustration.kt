package com.birthease.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.birthease.app.domain.model.ExerciseCategory

/**
 * Animated illustration placeholder: a softly breathing abstract form tinted by category.
 * Swap for artwork keyed by `Exercise.illustrationKey` when illustrations are commissioned.
 */
@Composable
fun ExerciseIllustration(
    category: ExerciseCategory,
    label: String,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
) {
    val colors = MaterialTheme.colorScheme
    val accent = when (category) {
        ExerciseCategory.PRENATAL_PREP -> colors.secondary
        ExerciseCategory.BIRTH_BALL -> colors.primary
        ExerciseCategory.LABOR_POSITIONS -> colors.tertiary
        ExerciseCategory.PELVIC_FLOOR_RELAXATION -> colors.secondary
    }
    val transition = rememberInfiniteTransition(label = "illustration")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.large)
            .background(colors.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension * 0.38f
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0.04f)), c, r * pulse * 1.3f),
                radius = r * pulse * 1.3f,
                center = c,
            )
            drawCircle(color = accent.copy(alpha = 0.55f), radius = r * 0.55f * pulse, center = c)
        }
        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
    }
}
