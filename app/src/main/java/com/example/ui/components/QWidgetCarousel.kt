package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.WidgetSizeOption
import com.example.data.WidgetTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/**
 * Horizontal widget size carousel with a shared "Tap to Pin" pill below the cards.
 * Note: Title and subtitle stay outside the blue selector card; "Tap to Pin" is common for 3x3 & 4x3.
 */
@Composable
fun QWidgetCarousel(
    currentMonth: YearMonth,
    today: LocalDate,
    firstDayOfWeek: Int,
    widgetTheme: WidgetTheme,
    isDark: Boolean,
    useTranslucent: Boolean,
    glassOpacityPercent: Int,
    onWidgetSelected: (WidgetSizeOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val widgetSizes = remember { listOf(WidgetSizeOption.SIZE_3X3, WidgetSizeOption.SIZE_4X3) }
    var selectedWidgetSize by remember { mutableStateOf(WidgetSizeOption.SIZE_4X3) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 1)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                1
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: 1
            }
        }
    }

    LaunchedEffect(centerIndex) {
        widgetSizes.getOrNull(centerIndex)?.let { centeredSize ->
            selectedWidgetSize = centeredSize
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("widget_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val horizontalCenterPadding = ((maxWidth - 204.dp) / 2).coerceAtLeast(12.dp)

            LazyRow(
                state = listState,
                flingBehavior = snapFlingBehavior,
                contentPadding = PaddingValues(
                    start = horizontalCenterPadding,
                    end = horizontalCenterPadding,
                    top = 6.dp,
                    bottom = 4.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = widgetSizes,
                    key = { _, item -> item.name }
                ) { index, sizeOption ->
                    QWidgetPreviewCard(
                        size = sizeOption,
                        isSelected = selectedWidgetSize == sizeOption,
                        currentMonth = currentMonth,
                        today = today,
                        firstDayOfWeek = firstDayOfWeek,
                        widgetTheme = widgetTheme,
                        isDark = isDark,
                        useTranslucent = useTranslucent,
                        glassOpacityPercent = glassOpacityPercent,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            selectedWidgetSize = sizeOption
                            coroutineScope.launch {
                                listState.animateScrollToItem(index)
                                delay(50L)
                                onWidgetSelected(sizeOption)
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Common "Tap to Pin" action pill shared by both 3x3 and 4x3 cards
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onWidgetSelected(selectedWidgetSize)
                }
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("common_tap_to_pin"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tap to Pin",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}
