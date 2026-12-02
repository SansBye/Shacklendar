package com.shacklendar.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.TYPE_MONEY
import com.shacklendar.app.data.TYPE_TIMER
import com.shacklendar.app.ui.MainViewModel
import com.shacklendar.app.ui.components.AddEventSheet
import com.shacklendar.app.ui.components.EventDetailDialog
import com.shacklendar.app.ui.components.EventList
import com.shacklendar.app.util.fmtDateFull
import com.shacklendar.app.util.fmtDateShort
import com.shacklendar.app.util.isLockedDay
import com.shacklendar.app.util.weekdayName
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.distinctUntilChanged

private enum class CalView { MONTH, YEAR, DAY }

private val BASE_MONTH = YearMonth.of(2000, 1)

private fun monthsBetween(from: YearMonth, to: YearMonth): Int =
    ChronoUnit.MONTHS.between(from, to).toInt()

private data class EventFlags(val hasMoney: Boolean, val hasTimer: Boolean)

/**
 * 日历页：
 * - 月视图（默认）：日历网格 + 点击日期在下方展示当日事件（先收支后计时）
 * - 年视图：12个月份格子，点击月份跳转月视图
 * - 日视图：当日事件列表
 * - 月/年/日视图内左右滑动分别切换月/年/日；标题栏按钮与下拉菜单亦可切换
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPage(vm: MainViewModel) {
    val events by vm.allEvents.collectAsState()
    val today = remember { LocalDate.now() }
    var view by rememberSaveable { mutableStateOf(CalView.MONTH) }
    var monthIdx by rememberSaveable {
        mutableIntStateOf(monthsBetween(BASE_MONTH, YearMonth.from(today)))
    }
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var selectedDayEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var menuExpanded by remember { mutableStateOf(false) }
    var detailEvent by remember { mutableStateOf<EventEntity?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val selectedDay = LocalDate.ofEpochDay(selectedDayEpoch)
    val selectedMonth = BASE_MONTH.plusMonths(monthIdx.toLong())
    val selectedDayEvents = remember(events, selectedDayEpoch) {
        events.filter { it.epochDay == selectedDayEpoch }
    }

    fun alignSelectionToMonth() {
        val month = BASE_MONTH.plusMonths(monthIdx.toLong())
        val sel = LocalDate.ofEpochDay(selectedDayEpoch)
        if (YearMonth.from(sel) != month) {
            selectedDayEpoch = (if (YearMonth.from(today) == month) today else month.atDay(1)).toEpochDay()
        }
    }

    fun goToday() {
        val now = LocalDate.now()
        monthIdx = monthsBetween(BASE_MONTH, YearMonth.from(now))
        year = now.year
        selectedDayEpoch = now.toEpochDay()
    }

    fun navigate(delta: Int) {
        when (view) {
            CalView.MONTH -> {
                monthIdx = (monthIdx + delta).coerceAtLeast(0)
                alignSelectionToMonth()
            }
            CalView.YEAR -> year = (year + delta).coerceAtLeast(2000)
            CalView.DAY -> selectedDayEpoch += delta
        }
    }

    val titleText = when (view) {
        CalView.MONTH -> "${selectedMonth.year}年${selectedMonth.monthValue}月"
        CalView.YEAR -> "${year}年"
        CalView.DAY -> "${fmtDateFull(selectedDay)} ${weekdayName(selectedDay)}"
    }

    Column(Modifier.fillMaxSize()) {
        // 顶部工具栏
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navigate(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一个")
            }
            Text(
                titleText,
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { navigate(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一个")
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "切换视图")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("月视图${if (view == CalView.MONTH) " ✓" else ""}") },
                        onClick = { view = CalView.MONTH; menuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("年视图${if (view == CalView.YEAR) " ✓" else ""}") },
                        onClick = { view = CalView.YEAR; menuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("日视图${if (view == CalView.DAY) " ✓" else ""}") },
                        onClick = { view = CalView.DAY; menuExpanded = false }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("回到今天") },
                        onClick = { goToday(); menuExpanded = false }
                    )
                }
            }
        }

        when (view) {
            CalView.MONTH -> MonthView(
                events = events,
                monthIdx = monthIdx,
                selectedDayEpoch = selectedDayEpoch,
                today = today,
                onMonthChanged = { idx ->
                    monthIdx = idx
                    alignSelectionToMonth()
                },
                onDaySelected = { selectedDayEpoch = it },
                dayPanel = {
                    DayPanel(
                        day = selectedDay,
                        eventsForDay = selectedDayEvents,
                        onAddClick = { showAdd = true },
                        onEventClick = { detailEvent = it }
                    )
                }
            )
            CalView.YEAR -> YearView(
                events = events,
                year = year,
                today = today,
                onYearChanged = { year = it },
                onMonthClick = { idx ->
                    monthIdx = idx
                    alignSelectionToMonth()
                    view = CalView.MONTH
                }
            )
            CalView.DAY -> DayView(
                events = events,
                dayEpoch = selectedDayEpoch,
                today = today,
                onAddClick = { showAdd = true },
                onEventClick = { detailEvent = it }
            )
        }
    }

    if (showAdd) {
        AddEventSheet(vm, initialDate = selectedDay, onDismiss = { showAdd = false })
    }
    detailEvent?.let { event ->
        EventDetailDialog(vm, event, onDismiss = { detailEvent = null })
    }
}

/** 月视图：滑动翻月 + 月份网格 + 选中日期事件面板 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthView(
    events: List<EventEntity>,
    monthIdx: Int,
    selectedDayEpoch: Long,
    today: LocalDate,
    onMonthChanged: (Int) -> Unit,
    onDaySelected: (Long) -> Unit,
    dayPanel: @Composable () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = monthIdx, pageCount = { 3000 })
    LaunchedEffect(monthIdx) {
        if (pagerState.currentPage != monthIdx) pagerState.animateScrollToPage(monthIdx)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { onMonthChanged(it) }
    }
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val month = BASE_MONTH.plusMonths(page.toLong())
            val flags = remember(events, month) {
                events.filter { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) == month }
                    .groupBy { it.epochDay }
                    .mapValues { (_, list) ->
                        EventFlags(
                            hasMoney = list.any { it.type == TYPE_MONEY },
                            hasTimer = list.any { it.type == TYPE_TIMER }
                        )
                    }
            }
            MonthGrid(
                month = month,
                selectedDayEpoch = selectedDayEpoch,
                today = today,
                flags = flags,
                onDaySelected = onDaySelected
            )
        }
        HorizontalDivider()
        dayPanel()
    }
}

/** 月份网格：周一开头，高亮今日与选中日期，事件圆点标记，90天前日期淡化 */
@Composable
private fun MonthGrid(
    month: YearMonth,
    selectedDayEpoch: Long,
    today: LocalDate,
    flags: Map<Long, EventFlags>,
    onDaySelected: (Long) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Row(Modifier.fillMaxWidth().height(26.dp)) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                Text(
                    label,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val cells = mutableListOf<LocalDate?>()
        repeat(offset) { cells.add(null) }
        for (d in 1..month.lengthOfMonth()) cells.add(month.atDay(d))
        while (cells.size % 7 != 0) cells.add(null)
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().height(44.dp)) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                selectedDayEpoch = selectedDayEpoch,
                                today = today,
                                flags = flags[date.toEpochDay()],
                                onClick = { onDaySelected(date.toEpochDay()) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    selectedDayEpoch: Long,
    today: LocalDate,
    flags: EventFlags?,
    onClick: () -> Unit
) {
    val isToday = date == today
    val isSelected = date.toEpochDay() == selectedDayEpoch
    val locked = isLockedDay(date.toEpochDay())
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val circleModifier = if (isToday) {
            Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
        } else if (isSelected) {
            Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
        } else {
            Modifier
        }
        Box(Modifier.size(30.dp).then(circleModifier), contentAlignment = Alignment.Center) {
            Text(
                "${date.dayOfMonth}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isToday -> MaterialTheme.colorScheme.onPrimary
                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                    locked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Row(Modifier.height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (flags?.hasMoney == true) {
                Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
            }
            if (flags?.hasTimer == true) {
                Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
            }
        }
    }
}

/** 选中日期事件面板：标题 + 添加按钮（90天前禁用）+ 事件列表 */
@Composable
private fun DayPanel(
    day: LocalDate,
    eventsForDay: List<EventEntity>,
    onAddClick: () -> Unit,
    onEventClick: (EventEntity) -> Unit
) {
    val locked = isLockedDay(day.toEpochDay())
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${fmtDateShort(day)} ${weekdayName(day)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (locked) {
                    Text(
                        "该日期超过90天，无法新增事件",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            TextButton(onClick = onAddClick, enabled = !locked) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加")
            }
        }
        EventList(
            events = eventsForDay,
            onEventClick = onEventClick,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
        )
    }
}

/** 年视图：滑动换年 + 12个月份格子 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun YearView(
    events: List<EventEntity>,
    year: Int,
    today: LocalDate,
    onYearChanged: (Int) -> Unit,
    onMonthClick: (Int) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = year - 2000, pageCount = { 200 })
    LaunchedEffect(year) {
        if (pagerState.currentPage != year - 2000) pagerState.animateScrollToPage(year - 2000)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { onYearChanged(it + 2000) }
    }
    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
        val y = page + 2000
        val counts = remember(events, y) {
            events.filter { LocalDate.ofEpochDay(it.epochDay).year == y }
                .groupingBy { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) }
                .eachCount()
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (row in 0..3) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (col in 0..2) {
                        val month = YearMonth.of(y, row * 3 + col + 1)
                        YearMonthCell(
                            month = month,
                            count = counts[month] ?: 0,
                            isCurrent = month == YearMonth.from(today),
                            modifier = Modifier.weight(1f),
                            onClick = { onMonthClick(monthsBetween(BASE_MONTH, month)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YearMonthCell(
    month: YearMonth,
    count: Int,
    isCurrent: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        border = if (isCurrent) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("${month.monthValue}月", style = MaterialTheme.typography.titleSmall)
            Text(
                if (count > 0) "$count 条事件" else "无事件",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 日视图：通过顶部箭头切换日期，页面区域左滑返回今日页 */
@Composable
private fun DayView(
    events: List<EventEntity>,
    dayEpoch: Long,
    today: LocalDate,
    onAddClick: () -> Unit,
    onEventClick: (EventEntity) -> Unit
) {
    val day = LocalDate.ofEpochDay(dayEpoch)
    val dayEvents = remember(events, day) { events.filter { it.epochDay == day.toEpochDay() } }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    fmtDateFull(day),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    weekdayName(day) + if (day == today) " · 今天" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onAddClick, enabled = !isLockedDay(day.toEpochDay())) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加")
            }
        }
        if (isLockedDay(day.toEpochDay())) {
            Text(
                "该日期超过90天，无法新增事件",
                Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        EventList(
            events = dayEvents,
            onEventClick = onEventClick,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
        )
    }
}
