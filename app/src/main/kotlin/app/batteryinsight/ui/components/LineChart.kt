package app.batteryinsight.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Line over evenly spaced [normalized] (0..1) values, with a text [description] for screen readers. */
@Composable
fun LineChart(
    normalized: List<Float>,
    color: Color,
    description: String,
    showPoints: Boolean = false,
    selectedIndex: Int? = null,
    onSelect: ((Int) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(12.dp)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val selected = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .border(1.dp, grid, shape)
            // Padding comes before pointerInput so taps line up with the plotted points.
            .padding(12.dp)
            .semantics { contentDescription = description }
            .pointerInput(normalized, onSelect) {
                if (onSelect == null) return@pointerInput
                detectTapGestures { offset ->
                    val step = size.width.toFloat() / (normalized.size - 1).coerceAtLeast(1)
                    onSelect((offset.x / step).roundToInt().coerceIn(0, normalized.size - 1))
                }
            },
    ) {
        for (i in 1..3) {
            val y = size.height * i / 4
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        val step = if (normalized.size > 1) size.width / (normalized.size - 1) else 0f
        val points = normalized.mapIndexed { i, n -> Offset(i * step, size.height * (1f - n)) }
        for (i in 0 until points.size - 1) {
            drawLine(color, points[i], points[i + 1], strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        if (showPoints) {
            points.forEachIndexed { i, p ->
                if (i == selectedIndex) drawCircle(selected, radius = 7.dp.toPx(), center = p)
                drawCircle(color, radius = 4.dp.toPx(), center = p)
            }
        }
    }
}
