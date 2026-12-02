package com.shacklendar.app.ui.stats

import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.TYPE_MONEY
import com.shacklendar.app.data.TYPE_TIMER
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** 单周期统计结果（薪资按事件所在月份的时薪实时计算） */
data class AggStats(
    val normalHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val salary: Double = 0.0,
    val income: Double = 0.0,
    val expense: Double = 0.0
) {
    val totalHours: Double get() = normalHours + overtimeHours
    val profit: Double get() = income - expense
}

data class PeriodBucket(
    val label: String,
    val events: List<EventEntity>,
    val stats: AggStats
)

/**
 * 汇总统计。wageForMonth(yearMonth) 返回某月份的（普通时薪, 加班时薪）：
 * 优先该月设置值，未设置时由调用方兜底为当前时薪。
 */
fun aggStats(
    events: List<EventEntity>,
    wageForMonth: (String) -> Pair<Double, Double>
): AggStats {
    var normal = 0.0
    var overtime = 0.0
    var salary = 0.0
    var income = 0.0
    var expense = 0.0
    for (event in events) {
        when (event.type) {
            TYPE_TIMER -> {
                val yearMonth = YearMonth.from(LocalDate.ofEpochDay(event.epochDay)).toString()
                val (normalWage, overtimeWage) = wageForMonth(yearMonth)
                normal += event.normalHours
                overtime += event.overtimeHours
                salary += event.normalHours * normalWage + event.overtimeHours * overtimeWage
            }
            TYPE_MONEY -> {
                if (event.isIncome) income += event.amount else expense += event.amount
            }
        }
    }
    return AggStats(normal, overtime, salary, income, expense)
}

private fun weekStart(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private fun inRange(day: LocalDate, start: LocalDate, endInclusive: LocalDate): Boolean =
    !day.isBefore(start) && !day.isAfter(endInclusive)

private fun eventsIn(
    events: List<EventEntity>,
    start: LocalDate,
    endInclusive: LocalDate
): List<EventEntity> =
    events.filter { inRange(LocalDate.ofEpochDay(it.epochDay), start, endInclusive) }

private fun rangeLabel(start: LocalDate, end: LocalDate, suffix: String): String {
    val s = if (start.year == end.year) {
        "${start.monthValue}月${start.dayOfMonth}日"
    } else {
        "${start.year}年${start.monthValue}月${start.dayOfMonth}日"
    }
    val e = if (start.year == end.year) {
        "${end.monthValue}月${end.dayOfMonth}日"
    } else {
        "${end.year}年${end.monthValue}月${end.dayOfMonth}日"
    }
    return "$s - $e$suffix"
}

/** 按周统计：当前周在前，共 count 周 */
fun buildWeekBuckets(
    events: List<EventEntity>,
    today: LocalDate,
    count: Int,
    wageForMonth: (String) -> Pair<Double, Double>
): List<PeriodBucket> {
    val currentWeekStart = weekStart(today)
    return (0 until count).map { i ->
        val start = currentWeekStart.minusWeeks(i.toLong())
        val end = start.plusDays(6)
        val bucketEvents = eventsIn(events, start, end)
        PeriodBucket(
            label = rangeLabel(start, end, if (i == 0) "（本周）" else ""),
            events = bucketEvents,
            stats = aggStats(bucketEvents, wageForMonth)
        )
    }
}

/** 是否还能往前加载更早的周（直到最早有数据的周为止） */
fun canLoadMoreWeeks(events: List<EventEntity>, today: LocalDate, count: Int): Boolean {
    val earliest = events.minOfOrNull { weekStart(LocalDate.ofEpochDay(it.epochDay)) }
        ?: return false
    val oldestShown = weekStart(today).minusWeeks((count - 1).toLong())
    return oldestShown.isAfter(earliest)
}

/** 按月统计：当前月在前，共 count 月 */
fun buildMonthBuckets(
    events: List<EventEntity>,
    today: LocalDate,
    count: Int,
    wageForMonth: (String) -> Pair<Double, Double>
): List<PeriodBucket> {
    val currentMonth = YearMonth.from(today)
    return (0 until count).map { i ->
        val month = currentMonth.minusMonths(i.toLong())
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        val bucketEvents = eventsIn(events, start, end)
        PeriodBucket(
            label = "${month.year}年${month.monthValue}月" + if (i == 0) "（本月）" else "",
            events = bucketEvents,
            stats = aggStats(bucketEvents, wageForMonth)
        )
    }
}

/** 年报：今年1月1日至今日，按月拆分展示（倒序：本月最上，1月最下；不含未来事件） */
fun buildYearBuckets(
    events: List<EventEntity>,
    today: LocalDate,
    wageForMonth: (String) -> Pair<Double, Double>
): List<PeriodBucket> {
    val year = today.year
    val currentMonthValue = YearMonth.from(today).monthValue
    return (currentMonthValue downTo 1).map { m ->
        val month = YearMonth.of(year, m)
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        val bucketEvents = eventsIn(events, start, end)
            .filter { !LocalDate.ofEpochDay(it.epochDay).isAfter(today) }
        PeriodBucket(
            label = "${year}年${m}月",
            events = bucketEvents,
            stats = aggStats(bucketEvents, wageForMonth)
        )
    }
}
