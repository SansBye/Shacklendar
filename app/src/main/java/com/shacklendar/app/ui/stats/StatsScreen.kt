package com.shacklendar.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.Settings
import com.shacklendar.app.data.TYPE_MONEY
import com.shacklendar.app.ui.MainViewModel
import com.shacklendar.app.ui.components.EventDetailDialog
import com.shacklendar.app.ui.components.EventRow
import com.shacklendar.app.ui.components.SegmentedRow
import com.shacklendar.app.ui.components.SubPageTopBar
import com.shacklendar.app.ui.theme.expenseColor
import com.shacklendar.app.ui.theme.incomeColor
import com.shacklendar.app.util.fmtHours
import com.shacklendar.app.util.fmtMoney
import com.shacklendar.app.util.fmtPlain
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.distinctUntilChanged

private enum class Granularity { WEEK, MONTH, YEAR }

private const val MAX_MONTH_COUNT = 12

private data class MoneyDetailState(
    val title: String,
    val events: List<EventEntity>,
    val isIncome: Boolean
)

/**
 * 统计页：
 * - 默认"按月"视图（本月 + 上月），"查看更久以前"逐月扩展，最多显示过去12个月
 * - 按周：默认最近4周，"展开更多"一次显示前4周（第5~8周），可继续往前
 * - 年报：今年1月1日至今日 + 可展开的"去年全年对比"
 * - 支持左右滑动切换：周 ↔ 月 ↔ 年（也可点击顶部标签）
 * - 薪资按事件所在月份的时薪实时计算（该月未设置时沿用当前时薪），并显示时薪来源
 * - 收入/支出数字可点击查看明细
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val events by vm.allEvents.collectAsState()
    val settings by vm.settings.collectAsState()
    val monthlyWages by vm.monthlyWages.collectAsState()
    val today = remember { LocalDate.now() }
    var granularity by rememberSaveable { mutableStateOf(Granularity.MONTH) }
    var weekCount by rememberSaveable { mutableIntStateOf(4) }
    var monthCount by rememberSaveable { mutableIntStateOf(2) }
    var showLastYear by rememberSaveable { mutableStateOf(false) }
    var moneyDetail by remember { mutableStateOf<MoneyDetailState?>(null) }
    var detailEvent by remember { mutableStateOf<EventEntity?>(null) }

    val wageMap = remember(monthlyWages) {
        monthlyWages.associate { it.yearMonth to (it.normalWage to it.overtimeWage) }
    }
    val wageForMonth: (String) -> Pair<Double, Double> = remember(wageMap, settings) {
        { yearMonth: String -> wageMap[yearMonth] ?: (settings.normalWage to settings.overtimeWage) }
    }
    val currentYmKey = remember { YearMonth.now().toString() }
    val (currentNormalWage, currentOvertimeWage) = wageForMonth(currentYmKey)
    val currentWageNote =
        "薪资按事件所在月份的时薪计算（本月：普通 ¥${fmtPlain(currentNormalWage)}/时 · 加班 ¥${fmtPlain(currentOvertimeWage)}/时）"

    // 周 ↔ 月 ↔ 年 左右滑动切换
    val pagerState = rememberPagerState(initialPage = granularity.ordinal, pageCount = { 3 })
    LaunchedEffect(granularity) {
        if (pagerState.currentPage != granularity.ordinal) {
            pagerState.animateScrollToPage(granularity.ordinal)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { granularity = Granularity.entries[it] }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar("统计", onBack, Modifier.padding(horizontal = 16.dp))
        SegmentedRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            options = listOf("按周", "按月", "按年"),
            selectedIndex = granularity.ordinal,
            onSelect = { granularity = Granularity.entries[it] }
        )
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> WeekStats(
                    events = events,
                    today = today,
                    weekCount = weekCount,
                    wageForMonth = wageForMonth,
                    currentWageNote = currentWageNote,
                    onLoadMore = { weekCount += 4 },
                    onMoneyDetail = { title, bucketEvents, isIncome ->
                        moneyDetail = MoneyDetailState(title, bucketEvents, isIncome)
                    }
                )
                1 -> MonthStats(
                    events = events,
                    today = today,
                    monthCount = monthCount,
                    wageForMonth = wageForMonth,
                    wageMap = wageMap,
                    settings = settings,
                    onLoadMore = { monthCount += 1 },
                    onMoneyDetail = { title, bucketEvents, isIncome ->
                        moneyDetail = MoneyDetailState(title, bucketEvents, isIncome)
                    }
                )
                else -> YearStats(
                    events = events,
                    today = today,
                    wageForMonth = wageForMonth,
                    wageMap = wageMap,
                    settings = settings,
                    currentWageNote = currentWageNote,
                    showLastYear = showLastYear,
                    onToggleLastYear = { showLastYear = !showLastYear },
                    onMoneyDetail = { title, bucketEvents, isIncome ->
                        moneyDetail = MoneyDetailState(title, bucketEvents, isIncome)
                    }
                )
            }
        }
    }

    moneyDetail?.let { detail ->
        MoneyDetailDialog(
            state = detail,
            onEventClick = { detailEvent = it },
            onDismiss = { moneyDetail = null }
        )
    }
    detailEvent?.let { event ->
        EventDetailDialog(vm, event, onDismiss = { detailEvent = null })
    }
}

/** 按周统计（默认最近4周，每次展开+4周） */
@Composable
private fun WeekStats(
    events: List<EventEntity>,
    today: LocalDate,
    weekCount: Int,
    wageForMonth: (String) -> Pair<Double, Double>,
    currentWageNote: String,
    onLoadMore: () -> Unit,
    onMoneyDetail: (String, List<EventEntity>, Boolean) -> Unit
) {
    val buckets = remember(events, weekCount, today, wageForMonth) {
        buildWeekBuckets(events, today, weekCount, wageForMonth)
    }
    val summaryEvents = remember(buckets) { buckets.flatMap { it.events } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PeriodCard(
                label = "近${weekCount}周汇总",
                events = summaryEvents,
                stats = aggStats(summaryEvents, wageForMonth),
                wageNote = currentWageNote,
                highlight = true,
                onMoneyDetail = onMoneyDetail
            )
        }
        items(buckets) { bucket ->
            PeriodCard(bucket.label, bucket.events, bucket.stats, onMoneyDetail = onMoneyDetail)
        }
        item {
            LoadMoreButton(
                enabled = canLoadMoreWeeks(events, today, weekCount),
                label = if (weekCount == 4) "展开更多" else "查看更久以前",
                disabledText = "已显示全部数据",
                onClick = onLoadMore
            )
        }
    }
}

/** 按月统计（默认直接显示本月+上月，逐月扩展，最多12个月） */
@Composable
private fun MonthStats(
    events: List<EventEntity>,
    today: LocalDate,
    monthCount: Int,
    wageForMonth: (String) -> Pair<Double, Double>,
    wageMap: Map<String, Pair<Double, Double>>,
    settings: Settings,
    onLoadMore: () -> Unit,
    onMoneyDetail: (String, List<EventEntity>, Boolean) -> Unit
) {
    val buckets = remember(events, monthCount, today, wageForMonth) {
        buildMonthBuckets(events, today, monthCount, wageForMonth)
    }
    val currentYm = YearMonth.from(today)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(buckets) { index, bucket ->
            val ym = currentYm.minusMonths(index.toLong())
            val (nw, ow) = wageMap[ym.toString()] ?: (settings.normalWage to settings.overtimeWage)
            val source = if (wageMap.containsKey(ym.toString())) "该月设置" else "沿用当前时薪"
            PeriodCard(
                label = bucket.label,
                events = bucket.events,
                stats = bucket.stats,
                wageNote = "时薪：普通 ¥${fmtPlain(nw)}/时 · 加班 ¥${fmtPlain(ow)}/时（$source）",
                onMoneyDetail = onMoneyDetail
            )
        }
        item {
            LoadMoreButton(
                enabled = monthCount < MAX_MONTH_COUNT,
                label = "查看更久以前",
                disabledText = "已显示过去${MAX_MONTH_COUNT}个月的数据",
                onClick = onLoadMore
            )
        }
    }
}

/** 年报（截至今日 + 可展开的去年对比） */
@Composable
private fun YearStats(
    events: List<EventEntity>,
    today: LocalDate,
    wageForMonth: (String) -> Pair<Double, Double>,
    wageMap: Map<String, Pair<Double, Double>>,
    settings: Settings,
    currentWageNote: String,
    showLastYear: Boolean,
    onToggleLastYear: () -> Unit,
    onMoneyDetail: (String, List<EventEntity>, Boolean) -> Unit
) {
    val buckets = remember(events, today, wageForMonth) {
        buildYearBuckets(events, today, wageForMonth)
    }
    val summaryEvents = remember(buckets) { buckets.flatMap { it.events } }
    val lastYearEvents = remember(events, today) {
        events.filter { LocalDate.ofEpochDay(it.epochDay).year == today.year - 1 }
    }
    val currentMonthValue = YearMonth.from(today).monthValue
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PeriodCard(
                label = "${today.year}年（截至今日）",
                events = summaryEvents,
                stats = aggStats(summaryEvents, wageForMonth),
                wageNote = currentWageNote,
                highlight = true,
                onMoneyDetail = onMoneyDetail
            )
        }
        itemsIndexed(buckets) { index, bucket ->
            // 倒序展示：index 0 = 本月，index 越大月份越小
            val ym = YearMonth.of(today.year, currentMonthValue - index)
            val (nw, ow) = wageMap[ym.toString()] ?: (settings.normalWage to settings.overtimeWage)
            val source = if (wageMap.containsKey(ym.toString())) "该月设置" else "沿用当前时薪"
            PeriodCard(
                label = bucket.label,
                events = bucket.events,
                stats = bucket.stats,
                wageNote = "时薪：普通 ¥${fmtPlain(nw)}/时 · 加班 ¥${fmtPlain(ow)}/时（$source）",
                onMoneyDetail = onMoneyDetail
            )
        }
        item {
            Text(
                "年报统计范围：${today.year}年1月1日 至 今日",
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
        item {
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                OutlinedButton(onClick = onToggleLastYear) {
                    Text(if (showLastYear) "隐藏去年对比" else "显示去年对比")
                }
            }
        }
        if (showLastYear) {
            item {
                PeriodCard(
                    label = "去年（${today.year - 1}年）全年总数据",
                    events = lastYearEvents,
                    stats = aggStats(lastYearEvents, wageForMonth),
                    onMoneyDetail = onMoneyDetail
                )
            }
        }
    }
}

/** 单个周期统计卡片：计时汇总 + 收支汇总；收入/支出可点击查看明细 */
@Composable
private fun PeriodCard(
    label: String,
    events: List<EventEntity>,
    stats: AggStats,
    highlight: Boolean = false,
    wageNote: String? = null,
    onMoneyDetail: ((String, List<EventEntity>, Boolean) -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (highlight) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                if (events.isEmpty()) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        "暂无数据",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            StatLine("普通工时", "${fmtHours(stats.normalHours)} 小时")
            StatLine("加班工时", "${fmtHours(stats.overtimeHours)} 小时")
            StatLine("总工时", "${fmtHours(stats.totalHours)} 小时")
            StatLine(
                "薪资",
                fmtMoney(stats.salary),
                valueColor = MaterialTheme.colorScheme.primary,
                bold = true
            )
            wageNote?.let {
                StatLine("时薪来源", it, valueColor = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoneyChip(
                    label = "收入",
                    value = stats.income,
                    color = incomeColor(),
                    modifier = Modifier.weight(1f),
                    onClick = onMoneyDetail?.let { cb -> { cb(label, events, true) } }
                )
                MoneyChip(
                    label = "支出",
                    value = stats.expense,
                    color = expenseColor(),
                    modifier = Modifier.weight(1f),
                    onClick = onMoneyDetail?.let { cb -> { cb(label, events, false) } }
                )
                MoneyChip(
                    "利润",
                    stats.profit,
                    if (stats.profit >= 0) incomeColor() else expenseColor(),
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = valueColor
        )
    }
}

@Composable
private fun MoneyChip(
    label: String,
    value: Double,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier
            .then(clickModifier)
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            fmtMoney(value),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun LoadMoreButton(
    enabled: Boolean,
    label: String,
    disabledText: String,
    onClick: () -> Unit
) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        if (enabled) {
            OutlinedButton(onClick = onClick) { Text(label) }
        } else {
            Text(
                disabledText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

/** 收入/支出明细弹窗：仅列出周期内对应方向的收支事件（按发生时间新→旧），点击查看详情 */
@Composable
private fun MoneyDetailDialog(
    state: MoneyDetailState,
    onEventClick: (EventEntity) -> Unit,
    onDismiss: () -> Unit
) {
    // 仅保留指定方向的收支事件（过滤掉另一方向与计时事件）
    val sorted = remember(state.events, state.isIncome) {
        state.events
            .filter { it.type == TYPE_MONEY && it.isIncome == state.isIncome }
            .sortedByDescending { it.timeMinutes ?: -1 }
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${state.title} · ${if (state.isIncome) "收入明细" else "支出明细"}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isIncome) incomeColor() else expenseColor()
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "关闭")
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                if (sorted.isEmpty()) {
                    Text(
                        "该周期内暂无相关事件",
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(sorted, key = { it.id }) { event ->
                            EventRow(
                                event = event,
                                onClick = { onEventClick(event) },
                                showDate = true
                            )
                        }
                    }
                }
            }
        }
    }
}
