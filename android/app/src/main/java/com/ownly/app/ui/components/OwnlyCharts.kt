package com.ownly.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ownly.app.data.remote.dto.CategoryAllocationDto
import com.ownly.app.data.remote.dto.MonthlySpendDto
import com.ownly.app.data.remote.dto.ValuationDto
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters

private val ChartPalette = listOf(
    RoyalNavy, AntiqueGold, MutedEmerald, DeepBlue,
    Color(0xFF4A6FA5), Color(0xFF9C7A3C), Color(0xFF2B6777), Slate
)

@Composable
fun CategoryDonutChart(
    items: List<CategoryAllocationDto>,
    currency: String,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val total = items.sumOf { it.totalCurrentValue }.coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(136.dp)) {
                var startAngle = -90f
                val strokeWidth = 28.dp.toPx()
                items.forEachIndexed { idx, item ->
                    val sweep = ((item.totalCurrentValue / total) * 360.0).toFloat()
                    drawArc(
                        color = ChartPalette[idx % ChartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = sweep.coerceAtLeast(2f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                        topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth)
                    )
                    startAngle += sweep
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.take(5).forEachIndexed { idx, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(ChartPalette[idx % ChartPalette.size])
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                Formatters.formatEnum(item.category),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1
                            )
                        }
                        Text(
                            Formatters.currency(item.totalCurrentValue, currency),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PurchaseVsCurrentBarChart(
    items: List<CategoryAllocationDto>,
    currency: String,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val topItems = items.take(5)
    val maxVal = topItems.maxOf { maxOf(it.totalPurchaseValue, it.totalCurrentValue) }.coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendChip("Purchase Value", Slate)
            LegendChip("Current Estimate", MutedEmerald)
        }
        topItems.forEach { item ->
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(Formatters.formatEnum(item.category), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${Formatters.currency(item.totalPurchaseValue, currency)} → ${Formatters.currency(item.totalCurrentValue, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                val pFrac = (item.totalPurchaseValue / maxVal).toFloat().coerceIn(0.03f, 1f)
                val cFrac = (item.totalCurrentValue / maxVal).toFloat().coerceIn(0.03f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pFrac)
                        .height(8.dp)
                        .background(Slate.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(cFrac)
                        .height(8.dp)
                        .background(MutedEmerald, MaterialTheme.shapes.small)
                )
            }
        }
    }
}

@Composable
fun MaintenanceSpendChart(
    points: List<MonthlySpendDto>,
    currency: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val recent = points.takeLast(6)
    val maxVal = recent.maxOf { it.amount }.coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            recent.forEach { pt ->
                val frac = (pt.amount / maxVal).toFloat().coerceIn(0.08f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        Formatters.currency(pt.amount, currency),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .fillMaxHeight(frac * 0.75f)
                            .background(AntiqueGold, MaterialTheme.shapes.small)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(pt.month.takeLast(5), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun ValuationLineChart(
    points: List<ValuationDto>,
    currency: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val minVal = points.minOf { it.amount }
    val maxVal = points.maxOf { it.amount }
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            if (points.size == 1) {
                drawCircle(AntiqueGold, radius = 6.dp.toPx(), center = Offset(size.width / 2f, size.height / 2f))
                return@Canvas
            }
            val stepX = size.width / (points.size - 1).toFloat()
            val path = Path()
            points.forEachIndexed { index, pt ->
                val x = index * stepX
                val yNorm = ((pt.amount - minVal) / span).toFloat()
                val y = size.height - (yNorm * size.height * 0.85f) - (size.height * 0.08f)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = MutedEmerald, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEachIndexed { index, pt ->
                val x = index * stepX
                val yNorm = ((pt.amount - minVal) / span).toFloat()
                val y = size.height - (yNorm * size.height * 0.85f) - (size.height * 0.08f)
                val dotColor = if (pt.sourceType == "EXTERNAL_APPRAISAL") AntiqueGold else RoyalNavy
                drawCircle(dotColor, radius = 5.dp.toPx(), center = Offset(x, y))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${points.first().valuationDate}: ${Formatters.currency(points.first().amount, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${points.last().valuationDate}: ${Formatters.currency(points.last().amount, currency)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
