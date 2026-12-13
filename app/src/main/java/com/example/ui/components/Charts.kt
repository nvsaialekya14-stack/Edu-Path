package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.Slate400
import com.example.ui.theme.Teal400
import com.example.ui.theme.Teal600

@Composable
fun GpaTrajectoryChart(
    semesterGpas: List<Double>,
    modifier: Modifier = Modifier
) {
    val points = if (semesterGpas.size >= 2) semesterGpas else listOf(3.40, 3.55, 3.68, 3.74, 3.78)
    val lineColor = Teal600
    val nodeBorderColor = Navy900
    val gridColor = Slate400.copy(alpha = 0.25f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            val leftPad = 14.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 16.dp.toPx()
            val bottomPad = 14.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val minGpa = 2.0
            val maxGpa = 4.0

            // Horizontal reference lines (2.5, 3.0, 3.5, 4.0)
            listOf(2.5, 3.0, 3.5, 4.0).forEach { ref ->
                val ratio = ((ref - minGpa) / (maxGpa - minGpa)).toFloat()
                val y = topPad + chartH * (1f - ratio)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = if (points.size > 1) chartW / (points.size - 1) else 0f
            val coords = points.mapIndexed { idx, gpa ->
                val clamped = gpa.coerceIn(minGpa, maxGpa)
                val ratio = ((clamped - minGpa) / (maxGpa - minGpa)).toFloat()
                Offset(
                    x = leftPad + idx * stepX,
                    y = topPad + chartH * (1f - ratio)
                )
            }

            // Area fill under curve
            val fillPath = Path().apply {
                moveTo(coords.first().x, topPad + chartH)
                coords.forEach { pt -> lineTo(pt.x, pt.y) }
                lineTo(coords.last().x, topPad + chartH)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Teal400.copy(alpha = 0.34f), Color.Transparent),
                    startY = topPad,
                    endY = topPad + chartH
                )
            )

            // Trajectory stroke
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Data point markers
            coords.forEach { pt ->
                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = nodeBorderColor,
                    radius = 6.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Teal400,
                    radius = 2.5.dp.toPx(),
                    center = pt
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { index, gpa ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format("%.2f", gpa),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sem ${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

data class SkillBarMetric(
    val label: String,
    val percent: Int
)

@Composable
fun CompetencyBarChart(
    metrics: List<SkillBarMetric>,
    modifier: Modifier = Modifier
) {
    val gridColor = Slate400.copy(alpha = 0.2f)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val topPad = 12.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { frac ->
                val y = topPad + chartH * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (metrics.isEmpty()) return@Canvas
            val slotW = size.width / metrics.size
            val barW = (slotW * 0.44f).coerceAtMost(36.dp.toPx())

            metrics.forEachIndexed { idx, item ->
                val ratio = (item.percent.coerceIn(0, 100)) / 100f
                val barH = chartH * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val top = topPad + (chartH - barH)

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (idx % 2 == 0) {
                            listOf(Teal400, Teal600)
                        } else {
                            listOf(Navy700, Navy900)
                        },
                        startY = top,
                        endY = top + barH
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            metrics.forEach { metric ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${metric.percent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = metric.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreGaugeRing(
    score: Int,
    label: String,
    accentColor: Color,
    ringSize: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val trackColor = Slate400.copy(alpha = 0.22f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.foundation.layout.Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(ringSize)
        ) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val strokeWidth = 8.dp.toPx()
                val pad = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * (score.coerceIn(0, 100) / 100f),
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
