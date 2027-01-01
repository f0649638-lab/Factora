package com.example.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyFormatter
import java.math.BigDecimal
import kotlin.math.abs

data class ChartDataPoint(
    val label: String,
    val value: BigDecimal,
    val color: Color? = null,
)

@Composable
fun SmoothLineAreaChart(
    points: List<ChartDataPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    currency: String = "تومان",
    usePersianDigits: Boolean = true,
) {
    if (points.isEmpty()) {
        EmptyState(
            title = "داده‌ای برای نمایش وجود ندارد",
            subtitle = "با ثبت فاکتورها و تراکنش‌ها، نمودار به‌صورت زنده رسم می‌شود.",
            modifier = modifier,
        )
        return
    }

    var selectedIndex by remember(points) {
        mutableStateOf(points.indices.maxByOrNull { points[it].value } ?: points.lastIndex)
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = remember(points) {
        val m = points.maxOf { it.value.toFloat() }
        if (m <= 0f) 1f else m * 1.2f
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Tooltip pill for active data point (matches Factora mockup)
        val active = points.getOrNull(selectedIndex.coerceIn(0, points.lastIndex))
        if (active != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary,
                    shape = RoundedCornerShape(50.dp),
                ) {
                    Text(
                        text = "${active.label}: ${MoneyFormatter.format(active.value, currency, usePersianDigits)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Text(
                    text = "بیشینه: ${MoneyFormatter.formatCompact(points.maxOf { it.value }, usePersianDigits)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size == 1) {
                            selectedIndex = 0
                            return@detectTapGestures
                        }
                        val padX = 16.dp.toPx()
                        val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                        val step = usableW / (points.size - 1)
                        val idx = ((offset.x - padX) / step).let {
                            kotlin.math.round(it).toInt().coerceIn(0, points.lastIndex)
                        }
                        selectedIndex = idx
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 16.dp.toPx()
                val padTop = 12.dp.toPx()
                val padBottom = 14.dp.toPx()
                val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                // Horizontal dashed grid lines
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                for (i in 0..3) {
                    val y = padTop + chartH * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) {
                        size.width / 2f
                    } else {
                        padX + chartW * (idx.toFloat() / (points.size - 1))
                    }
                    val ratio = (pt.value.toFloat().coerceAtLeast(0f) / maxVal).coerceIn(0f, 1f)
                    val y = padTop + chartH * (1f - ratio)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, padTop + chartH)
                        lineTo(coords.first().x, padTop + chartH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.01f)),
                            startY = padTop,
                            endY = padTop + chartH,
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Draw dots & highlight vertical indicator
                coords.forEachIndexed { idx, c ->
                    val isActive = idx == selectedIndex
                    if (isActive) {
                        drawLine(
                            color = lineColor.copy(alpha = 0.45f),
                            start = Offset(c.x, c.y),
                            end = Offset(c.x, padTop + chartH),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                        drawCircle(color = lineColor.copy(alpha = 0.2f), radius = 10.dp.toPx(), center = c)
                    }
                    drawCircle(color = Color.White, radius = if (isActive) 6.dp.toPx() else 4.dp.toPx(), center = c)
                    drawCircle(color = lineColor, radius = if (isActive) 4.dp.toPx() else 2.5.dp.toPx(), center = c)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val step = if (points.size > 7) (points.size / 6).coerceAtLeast(1) else 1
            points.forEachIndexed { index, pt ->
                if (index % step == 0 || index == points.lastIndex) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == selectedIndex) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun BarComparisonChart(
    points: List<ChartDataPoint>,
    barColor: Color,
    modifier: Modifier = Modifier,
    usePersianDigits: Boolean = true,
) {
    if (points.isEmpty()) return
    val maxVal = remember(points) {
        val m = points.maxOf { abs(it.value.toFloat()) }
        if (m <= 0f) 1f else m
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val gap = 10.dp.toPx()
            val barW = ((size.width - gap * (points.size + 1)) / points.size).coerceAtLeast(6.dp.toPx())
            val maxH = size.height - 10.dp.toPx()

            points.forEachIndexed { idx, pt ->
                val ratio = (abs(pt.value.toFloat()) / maxVal).coerceIn(0.04f, 1f)
                val h = maxH * ratio
                val left = gap + idx * (barW + gap)
                val top = size.height - h
                drawRoundRect(
                    color = pt.color ?: barColor,
                    topLeft = Offset(left, top),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { pt ->
                Text(
                    text = MoneyFormatter.formatCompact(pt.value, usePersianDigits),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun DonutExpenseChart(
    slices: List<ChartDataPoint>,
    modifier: Modifier = Modifier,
    currency: String = "تومان",
    usePersianDigits: Boolean = true,
) {
    val total = remember(slices) { slices.fold(BigDecimal.ZERO) { acc, s -> acc + s.value } }
    if (slices.isEmpty() || total.signum() <= 0) {
        EmptyState(
            title = "هزینه‌ای ثبت نشده",
            subtitle = "نمودار توزیع هزینه‌ها پس از ثبت اولین هزینه نمایش داده می‌شود.",
            modifier = modifier,
        )
        return
    }
    val palette = listOf(
        Color(0xFF155EEF),
        Color(0xFF0D9459),
        Color(0xFF6B3EE8),
        Color(0xFFDD6B1B),
        Color(0xFFD92D20),
        Color(0xFF13C2E9),
        Color(0xFF64748B),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 20.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                var startAngle = -90f
                slices.forEachIndexed { idx, slice ->
                    val sweep = (slice.value.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = slice.color ?: palette[idx % palette.size],
                        startAngle = startAngle,
                        sweepAngle = sweep.coerceAtLeast(1.5f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "جمع",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = MoneyFormatter.formatCompact(total, usePersianDigits),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            slices.forEachIndexed { idx, slice ->
                val color = slice.color ?: palette[idx % palette.size]
                val pct = ((slice.value.toFloat() / total.toFloat()) * 100f).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (usePersianDigits) "${pct.toString().replace(Regex("[0-9]")) { "۰۱۲۳۴۵۶۷۸۹"[it.value.toInt()].toString() }}%" else "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
