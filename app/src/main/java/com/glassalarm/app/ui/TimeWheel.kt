package com.glassalarm.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@Composable
fun TimeWheel(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val hourState = rememberPagerState(initialPage = hour.coerceIn(0, 23), pageCount = { 24 })
    val minuteState = rememberPagerState(initialPage = minute.coerceIn(0, 59), pageCount = { 60 })

    LaunchedEffect(hourState) {
        snapshotFlow { hourState.currentPage }.collectLatest { onHourChange(it) }
    }
    LaunchedEffect(minuteState) {
        snapshotFlow { minuteState.currentPage }.collectLatest { onMinuteChange(it) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp * 3),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WheelColumn(state = hourState, modifier = Modifier.weight(1f))
            Text(
                text = ":",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            WheelColumn(state = minuteState, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun WheelColumn(
    state: PagerState,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val scope = rememberCoroutineScope()
    VerticalPager(
        state = state,
        modifier = modifier.height(56.dp * 3),
        contentPadding = PaddingValues(vertical = 56.dp),
        pageSize = PageSize.Fixed(56.dp),
        beyondViewportPageCount = 2,
    ) { page ->
        val distance = abs(page - state.currentPage)
        val selected = distance == 0
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    scope.launch { state.animateScrollToPage(page) }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = String.format(Locale.US, "%02d", page),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (selected) 32.sp else 26.sp,
                    lineHeight = 36.sp,
                ),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    selected -> c.textPrimary
                    distance == 1 -> c.textSecondary
                    else -> c.textTertiary.copy(alpha = 0.65f)
                },
                textAlign = TextAlign.Center,
            )
        }
    }
}