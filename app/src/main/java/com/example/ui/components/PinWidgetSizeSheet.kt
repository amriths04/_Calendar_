package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.WidgetSizeOption
import com.example.data.GridDay
import com.example.data.WidgetTheme
import com.example.util.LucentGlassUtil
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinWidgetSizeSheet(
    currentMonth: YearMonth,
    today: LocalDate,
    firstDayOfWeek: Int,
    widgetTheme: WidgetTheme,
    isDark: Boolean,
    useTranslucent: Boolean,
    glassOpacityPercent: Int,
    onDismiss: () -> Unit,
    onSelectSize: (WidgetSizeOption) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Choose Widget Size",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select 3×3 or 4×3 to pin it directly to your home screen.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                WidgetSizePreviewOptionCard(
                    label = "3 × 3",
                    subtitle = "Compact",
                    aspectRatio = 1.0f,
                    currentMonth = currentMonth,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                    widgetTheme = widgetTheme,
                    isDark = isDark,
                    useTranslucent = useTranslucent,
                    glassOpacityPercent = glassOpacityPercent,
                    testTagName = "pin_size_3x3",
                    onClick = { onSelectSize(WidgetSizeOption.SIZE_3X3) },
                    modifier = Modifier.weight(1f)
                )

                WidgetSizePreviewOptionCard(
                    label = "4 × 3",
                    subtitle = "Wide",
                    aspectRatio = 4f / 3f,
                    currentMonth = currentMonth,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                    widgetTheme = widgetTheme,
                    isDark = isDark,
                    useTranslucent = useTranslucent,
                    glassOpacityPercent = glassOpacityPercent,
                    testTagName = "pin_size_4x3",
                    onClick = { onSelectSize(WidgetSizeOption.SIZE_4X3) },
                    modifier = Modifier.weight(1.22f)
                )
            }
        }
    }
}

@Composable
private fun WidgetSizePreviewOptionCard(
    label: String,
    subtitle: String,
    aspectRatio: Float,
    currentMonth: YearMonth,
    today: LocalDate,
    firstDayOfWeek: Int,
    widgetTheme: WidgetTheme,
    isDark: Boolean,
    useTranslucent: Boolean,
    glassOpacityPercent: Int,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val solidSurfaceColor = if (isDark) Color(0xFF1B1C1E) else Color(0xFFF4F4F6)
    val backdropColor = if (isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF18191C)
    val textSecondary = if (isDark) Color(0xFFA0A3A8) else Color(0xFF4A4C52)
    val textMuted = if (isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF18191C).copy(alpha = 0.38f)
    val accentColor = Color(widgetTheme.primaryColor)

    val previewWidthDp = 160f
    val previewHeightDp = previewWidthDp / aspectRatio
    val glassBitmap = remember(isDark, glassOpacityPercent, useTranslucent, aspectRatio) {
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

    val days = remember(currentMonth, firstDayOfWeek) {
        buildMiniMonthGrid(currentMonth, firstDayOfWeek)
    }

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
                    .clip(RoundedCornerShape(16.dp))
                    .background(backdropColor)
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (!useTranslucent) {
                                Modifier.background(solidSurfaceColor)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (useTranslucent && glassBitmap != null) {
                        Image(
                            bitmap = glassBitmap,
                            contentDescription = null,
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
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(modifier = Modifier.fillMaxWidth()) {
                            headers.forEachIndexed { idx, h ->
                                val isSunday = if (firstDayOfWeek == 1) idx == 6 else idx == 0
                                Text(
                                    text = h,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 7.sp,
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
                                        val cell = days[row * 7 + col]
                                        val isSunday = if (firstDayOfWeek == 1) col == 6 else col == 0
                                        val isToday = cell.localDate.isEqual(today) && cell.isCurrentMonth
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isToday) accentColor else Color.Transparent
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = cell.dayNumber.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 7.5.sp,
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

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun buildMiniMonthGrid(targetYearMonth: YearMonth, firstDayOfWeek: Int): List<GridDay> {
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
