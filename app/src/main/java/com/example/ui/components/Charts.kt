package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ProjectionPoint
import com.example.model.WeightEntry
import com.example.ui.theme.NutriCarbs
import com.example.ui.theme.NutriHydration
import com.example.ui.theme.NutriPrimary
import com.example.ui.theme.NutriProtein
import com.example.ui.theme.tabular
import com.example.utils.NutritionEngine
import kotlin.math.max
import kotlin.math.min

@Composable
fun CalorieProgressRing(
    consumed: Int,
    target: Int,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp
) {
    val safeTarget = target.coerceAtLeast(1)
    val rawProgress = consumed.toFloat() / safeTarget.toFloat()
    val overTarget = consumed > safeTarget
    val animatedSweep by animateFloatAsState(
        targetValue = (rawProgress.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(600),
        label = "calorie_ring"
    )
    val trackColor = MaterialTheme.colorScheme.primaryContainer
    val arcColor = if (overTarget) NutriProtein else MaterialTheme.colorScheme.primary
    val remaining = (safeTarget - consumed).coerceAtLeast(0)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 11.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (overTarget) "+${NutritionEngine.formatNumber(consumed - safeTarget)}" else NutritionEngine.formatNumber(remaining),
                style = MaterialTheme.typography.headlineSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (overTarget) NutriProtein else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (overTarget) "kkal berlebih" else "kkal tersisa",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeightProjectionChart(
    points: List<ProjectionPoint>,
    targetWeightKg: Double,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return

    val dietColor = NutriHydration
    val comboColor = NutriPrimary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val targetLineColor = NutriProtein

    val allWeights = points.flatMap { listOf(it.dietOnlyWeightKg, it.dietAndWorkoutWeightKg) } + targetWeightKg
    val minW = (allWeights.minOrNull() ?: 50.0) - 1.0
    val maxW = (allWeights.maxOrNull() ?: 65.0) + 1.0
    val weightRange = max(1.0, maxW - minW)
    val maxWeek = max(1, points.last().week)

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(color = dietColor, label = "Defisit Makan Saja")
            ChartLegendItem(color = comboColor, label = "Makan + Olahraga")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-Axis labels
            Column(
                modifier = Modifier
                    .height(175.dp)
                    .width(42.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${NutritionEngine.formatDecimal(maxW)} kg",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${NutritionEngine.formatDecimal((maxW + minW) / 2.0)} kg",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${NutritionEngine.formatDecimal(minW)} kg",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(175.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val w = size.width
                val h = size.height

                // Horizontal grid lines
                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Target weight dashed line
                val targetY = h - (((targetWeightKg - minW) / weightRange).toFloat().coerceIn(0f, 1f) * h)
                drawLine(
                    color = targetLineColor.copy(alpha = 0.7f),
                    start = Offset(0f, targetY),
                    end = Offset(w, targetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )

                fun buildLinePath(selector: (ProjectionPoint) -> Double): Path {
                    val path = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = (pt.week.toFloat() / maxWeek.toFloat()) * w
                        val y = h - (((selector(pt) - minW) / weightRange).toFloat().coerceIn(0f, 1f) * h)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    return path
                }

                // Soft fill under combo line
                val comboPath = buildLinePath { it.dietAndWorkoutWeightKg }
                val fillPath = Path().apply {
                    addPath(comboPath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(comboColor.copy(alpha = 0.16f), Color.Transparent)
                    )
                )

                // Diet-only line
                drawPath(
                    path = buildLinePath { it.dietOnlyWeightKg },
                    color = dietColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Combo line
                drawPath(
                    path = comboPath,
                    color = comboColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Start & End dots for combo
                val first = points.first()
                val last = points.last()
                val startY = h - (((first.dietAndWorkoutWeightKg - minW) / weightRange).toFloat().coerceIn(0f, 1f) * h)
                val endY = h - (((last.dietAndWorkoutWeightKg - minW) / weightRange).toFloat().coerceIn(0f, 1f) * h)
                drawCircle(color = comboColor, radius = 4.dp.toPx(), center = Offset(0f, startY))
                drawCircle(color = comboColor, radius = 4.dp.toPx(), center = Offset(w, endY))
            }
        }

        // X-Axis labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Mgg 0",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Mgg ${maxWeek / 2}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Mgg $maxWeek",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Garis putus-putus oranye = Target BB (${NutritionEngine.formatDecimal(targetWeightKg)} kg)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WeightTrendChart(
    entries: List<WeightEntry>,
    targetWeightKg: Double,
    modifier: Modifier = Modifier
) {
    val lineColor = NutriPrimary
    val targetColor = NutriProtein
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    if (entries.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Catat berat badan pertamamu untuk melihat grafik tren mingguan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val sorted = entries.sortedBy { it.dateIso }
    val allValues = sorted.map { it.weightKg } + targetWeightKg
    val minW = (allValues.minOrNull() ?: 50.0) - 1.2
    val maxW = (allValues.maxOrNull() ?: 65.0) + 1.2
    val range = max(1.0, maxW - minW)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(150.dp)
                    .width(42.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = NutritionEngine.formatDecimal(maxW),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = NutritionEngine.formatDecimal((maxW + minW) / 2.0),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = NutritionEngine.formatDecimal(minW),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(150.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                val w = size.width
                val h = size.height

                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val targetY = h - (((targetWeightKg - minW) / range).toFloat().coerceIn(0f, 1f) * h)
                drawLine(
                    color = targetColor.copy(alpha = 0.7f),
                    start = Offset(0f, targetY),
                    end = Offset(w, targetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val coords = sorted.mapIndexed { idx, entry ->
                    val x = if (sorted.size == 1) w / 2f else (idx.toFloat() / (sorted.size - 1).toFloat()) * w
                    val y = h - (((entry.weightKg - minW) / range).toFloat().coerceIn(0f, 1f) * h)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        coords.forEachIndexed { i, pt ->
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, h)
                        lineTo(coords.first().x, h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.2f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = NutritionEngine.formatShortDate(sorted.first().dateIso),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (sorted.size > 1) {
                Text(
                    text = NutritionEngine.formatShortDate(sorted.last().dateIso),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun IsiPiringkuDiagram(modifier: Modifier = Modifier) {
    val vegColor = NutriPrimary
    val proteinColor = NutriProtein
    val carbColor = NutriCarbs
    val plateBorder = MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(modifier = Modifier.size(136.dp)) {
            val diameter = min(size.width, size.height)
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            // Left half: 1/2 Sayur & Buah
            drawArc(
                color = vegColor,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize
            )
            // Top-right quarter: 1/4 Protein
            drawArc(
                color = proteinColor,
                startAngle = -90f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize
            )
            // Bottom-right quarter: 1/4 Karbohidrat
            drawArc(
                color = carbColor,
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize
            )

            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = diameter / 2f
            // Crisp white divider lines
            drawLine(
                color = Color.White,
                start = Offset(center.x, center.y - radius),
                end = Offset(center.x, center.y + radius),
                strokeWidth = 3.dp.toPx()
            )
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(center.x + radius, center.y),
                strokeWidth = 3.dp.toPx()
            )
            // Subtle outer rim
            drawCircle(
                color = plateBorder,
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlateSectionRow(
                color = vegColor,
                ratio = "1/2 Piring",
                title = "Sayur & Buah",
                desc = "Serat tinggi, bikin cepat kenyang & segar."
            )
            PlateSectionRow(
                color = proteinColor,
                ratio = "1/4 Piring",
                title = "Lauk Protein",
                desc = "Ayam, ikan, telur, tahu, atau tempe."
            )
            PlateSectionRow(
                color = carbColor,
                ratio = "1/4 Piring",
                title = "Karbohidrat",
                desc = "Nasi (~100g), kentang, ubi, atau oat."
            )
        }
    }
}

@Composable
private fun PlateSectionRow(color: Color, ratio: String, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column {
            Text(
                text = "$ratio · $title",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
