package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.WidgetSizeOption
import com.example.data.GridDay
import com.example.data.WidgetTheme
import com.example.util.LucentGlassUtil
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Displays a single widget size preview in the carousel.
 * Note: Keep ONLY the calendar inside the blue selection border;
 * the title and subtitle sit strictly outside and below the selector box.
 */
@Composable
fun QWidgetPreviewCard(
    size: WidgetSizeOption,
    isSelected: Boolean,
    currentMonth: YearMonth,
    today: LocalDate,
    firstDayOfWeek: Int,
    widgetTheme: WidgetTheme,
    isDark: Boolean,
    useTranslucent: Boolean,
    glassOpacityPercent: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 0.96f,
        animationSpec = tween(durationMillis = 180),
        label = "preview_card_scale"
    )

    val aspectRatio = when (size) {
        WidgetSizeOption.SIZE_3X3 -> 1.0f
        WidgetSizeOption.SIZE_4X3 -> 4f / 3f
    }

    val solidSurfaceColor = if (isDark) Color(0xFF1B1C1E) else Color(0xFFF4F4F6)
    val textPrimary = if (isDark) Color.White else Color(0xFF18191C)
    val textSecondary = if (isDark) Color(0xFFA0A3A8) else Color(0xFF4A4C52)
    val textMuted = if (isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF18191C).copy(alpha = 0.38f)
    val accentColor = Color(widgetTheme.primaryColor)

    val previewWidthDp = 320f
    val previewHeightDp = previewWidthDp / aspectRatio
    val opticalGlassBitmap = remember(isDark, glassOpacityPercent, useTranslucent, size) {
        if (useTranslucent) {
            LucentGlassUtil.getOrCreateOpticalGlassBitmap(
                context = context,
                isDark = isDark,
                opacityPercent = glassOpacityPercent,
                widthDp = previewWidthDp,
                heightDp = previewHeightDp
            ).asImageBitmap()
        } else {
            null
        }
    }

    val headers = remember(firstDayOfWeek) {
        if (firstDayOfWeek == 1) {
            listOf("M", "T", "W", "T", "F", "S", "S")
        } else {
            listOf("S", "M", "T", "W", "T", "F", "S")
        }
    }
    val gridDays = remember(currentMonth, firstDayOfWeek) {
        buildCarouselMiniGrid(currentMonth, firstDayOfWeek)
    }

    val cardTag = if (size == WidgetSizeOption.SIZE_3X3) "widget_card_3x3" else "widget_card_4x3"
    val subtitleText = when (size) {
        WidgetSizeOption.SIZE_3X3 -> "Compact"
        WidgetSizeOption.SIZE_4X3 -> "Wide"
    }
    val selectorShape = RoundedCornerShape(22.dp)
    val innerPreviewShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(cardTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Larger outer selector ring wraps ONLY the calendar preview with an 8dp gap and zero outer clipping
        Box(
            modifier = Modifier
                .height(144.dp)
                .aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .background(
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    } else {
                        Color.Transparent
                    },
                    shape = selectorShape
                )
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    },
                    shape = selectorShape
                )
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(innerPreviewShape)
                    .then(
                        if (!useTranslucent) {
                            Modifier.background(solidSurfaceColor)
                        } else {
                            Modifier.background(
                                if (isDark) Color(0xFF0F172A).copy(alpha = 0.55f)
                                else Color(0xFFE2E8F0).copy(alpha = 0.65f)
                            )
                        }
                    )
            ) {
                if (useTranslucent && opticalGlassBitmap != null) {
                    Image(
                        bitmap = opticalGlassBitmap,
                        contentDescription = "${size.displayName} preview",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            ),
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_left),
                            contentDescription = null,
                            tint = textPrimary,
                            modifier = Modifier.size(10.dp)
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = textPrimary,
                            modifier = Modifier.size(10.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        headers.forEachIndexed { idx, h ->
                            val isSunday = if (firstDayOfWeek == 1) idx == 6 else idx == 0
                            Text(
                                text = h,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 6.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSunday) Color(0xFFFF3B30) else textSecondary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (row in 0 until 6) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (col in 0 until 7) {
                                    val cell = gridDays[row * 7 + col]
                                    val isSunday = if (firstDayOfWeek == 1) col == 6 else col == 0
                                    val isToday = cell.localDate.isEqual(today) && cell.isCurrentMonth
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isToday) accentColor else Color.Transparent
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cell.dayNumber.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 6.5.sp,
                                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    isToday -> Color.White
                                                    !cell.isCurrentMonth -> textMuted
                                                    isSunday -> Color(0xFFFF3B30)
                                                    else -> textPrimary
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Title and subtitle sit strictly outside and below the blue selector box
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = size.displayName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.5.sp
            ),
            color = if (isSelected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )

        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}

private fun buildCarouselMiniGrid(targetYearMonth: YearMonth, firstDayOfWeek: Int): List<GridDay> {
    val lengthOfMonth = targetYearMonth.lengthOfMonth()
    val firstOfMonth = targetYearMonth.atDay(1)
    val dayOfWeekVal = firstOfMonth.dayOfWeek.value

    val startOffset = if (firstDayOfWeek == 1) {
        dayOfWeekVal - 1
    } else {
        if (dayOfWeekVal == 7) 0 else dayOfWeekVal
    }

    val cellsList = ArrayList<GridDay>(42)
    val prevMonth = targetYearMonth.minusMonths(1)
    val prevMonthLength = prevMonth.lengthOfMonth()
    for (i in (prevMonthLength - startOffset + 1)..prevMonthLength) {
        cellsList.add(GridDay(i, false, prevMonth.atDay(i)))
    }
    for (i in 1..lengthOfMonth) {
        cellsList.add(GridDay(i, true, targetYearMonth.atDay(i)))
    }
    val remaining = 42 - cellsList.size
    val nextMonth = targetYearMonth.plusMonths(1)
    for (i in 1..remaining) {
        cellsList.add(GridDay(i, false, nextMonth.atDay(i)))
    }
    return cellsList
}
