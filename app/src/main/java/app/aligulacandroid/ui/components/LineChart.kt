package app.aligulacandroid.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** One line of a [LineChart]: y values by x (here, rating by period). */
data class ChartSeries(val label: String, val color: Color, val points: List<Pair<Int, Int>>)

/**
 * Mid-tone colours that read on light, dark and black backgrounds alike, for lines told apart by
 * colour and by their legend entry.
 */
val ChartPalette = listOf(
    Color(0xFF4F9DDE),
    Color(0xFFE0A32E),
    Color(0xFF3DB57A),
    Color(0xFFC864C8),
    Color(0xFFE5654B),
    Color(0xFF8C8CE6),
    Color(0xFF2FB5B5),
    Color(0xFFB48C5A),
)

/**
 * A plain line chart drawn on a Canvas: gridlines with rating labels on the left, [xLabel] ticks
 * along the bottom. Touching it marks the nearest x and lists each line's value there.
 */
@Composable
fun LineChart(
    series: List<ChartSeries>,
    xLabel: (Int) -> String,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    selectedLabel: (Int) -> String = xLabel,
) {
    val visible = series.filter { it.points.isNotEmpty() }
    if (visible.isEmpty()) return
    val minX = visible.minOf { s -> s.points.minOf { it.first } }
    val maxX = visible.maxOf { s -> s.points.maxOf { it.first } }
    val minYRaw = visible.minOf { s -> s.points.minOf { it.second } }
    val maxYRaw = visible.maxOf { s -> s.points.maxOf { it.second } }
    val step = niceStep(maxYRaw - minYRaw)
    val minY = floor(minYRaw / step.toDouble()).toInt() * step
    val maxY = maxOf(ceil(maxYRaw / step.toDouble()).toInt() * step, minY + step)

    var selectedX by remember(series) { mutableStateOf<Int?>(null) }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val markerColor = MaterialTheme.colorScheme.onSurface

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { contentDescription = description }
                .pointerInput(series) {
                    val left = 44.dp.toPx()
                    fun pick(offset: Offset) {
                        val width = size.width - left
                        if (width <= 0f || maxX == minX) return
                        val fraction = ((offset.x - left) / width).coerceIn(0f, 1f)
                        selectedX = minX + ((maxX - minX) * fraction).toInt()
                    }
                    detectTapGestures { pick(it) }
                }
                .pointerInput(series) {
                    val left = 44.dp.toPx()
                    detectDragGestures { change, _ ->
                        val width = size.width - left
                        if (width > 0f && maxX != minX) {
                            val fraction = ((change.position.x - left) / width).coerceIn(0f, 1f)
                            selectedX = minX + ((maxX - minX) * fraction).toInt()
                        }
                    }
                },
        ) {
            val left = 44.dp.toPx()
            val bottom = size.height - 18.dp.toPx()
            val top = 6.dp.toPx()
            val width = size.width - left
            fun px(x: Int) = left + if (maxX == minX) width / 2 else width * (x - minX) / (maxX - minX).toFloat()
            fun py(y: Int) = bottom - (bottom - top) * (y - minY) / (maxY - minY).toFloat()

            var y = minY
            while (y <= maxY) {
                drawLine(gridColor, Offset(left, py(y)), Offset(size.width, py(y)), strokeWidth = 1f)
                val text = measurer.measure(y.toString(), labelStyle)
                drawText(text, topLeft = Offset(left - text.size.width - 6.dp.toPx(), py(y) - text.size.height / 2))
                y += step
            }

            // About five x labels, at evenly spaced positions.
            val ticks = 5
            for (i in 0..ticks) {
                val x = minX + (maxX - minX) * i / ticks
                val text = measurer.measure(xLabel(x), labelStyle)
                val cx = (px(x) - text.size.width / 2).coerceIn(left, maxOf(left, size.width - text.size.width))
                drawText(text, topLeft = Offset(cx, bottom + 3.dp.toPx()))
            }

            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            visible.forEach { s ->
                val path = Path()
                s.points.forEachIndexed { i, (x, value) ->
                    if (i == 0) path.moveTo(px(x), py(value)) else path.lineTo(px(x), py(value))
                }
                drawPath(path, s.color, style = stroke)
            }

            selectedX?.let { sx ->
                drawLine(markerColor, Offset(px(sx), top), Offset(px(sx), bottom), strokeWidth = 1.dp.toPx())
                visible.forEach { s ->
                    nearest(s.points, sx)?.let { (x, value) -> drawCircle(s.color, 4.dp.toPx(), Offset(px(x), py(value))) }
                }
            }
        }
        val sx = selectedX
        // Each entry in its line's colour, with the value at the marked x when there is one.
        val legend = buildAnnotatedString {
            if (sx != null) append(selectedLabel(sx) + "  ")
            visible.forEachIndexed { i, s ->
                if (i > 0) append("   ")
                withStyle(SpanStyle(color = s.color, fontWeight = FontWeight.Bold)) { append("● " + s.label) }
                sx?.let { nearest(s.points, it) }?.let { append(" " + it.second) }
            }
        }
        Text(legend, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

/** The point whose x is closest to [x], but only if the line has data within a few periods of it. */
private fun nearest(points: List<Pair<Int, Int>>, x: Int): Pair<Int, Int>? =
    points.minByOrNull { abs(it.first - x) }?.takeIf { abs(it.first - x) <= 4 }

/** 50, 100, 200, 250, 500… so there are four to eight gridlines. */
private fun niceStep(range: Int): Int {
    val candidates = listOf(25, 50, 100, 200, 250, 500, 1000)
    return candidates.firstOrNull { range / it <= 6 } ?: 1000
}
