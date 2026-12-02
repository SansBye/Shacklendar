package com.shacklendar.app.util

import com.shacklendar.app.data.EventEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

const val MSG_DUP_TIMER = "该日已有计时事件，请勿重复添加"
const val MSG_EVENT_LOCKED = "该事件超过90天，无法修改或删除"
const val MSG_DAY_LOCKED = "该日期已超过90天，无法新增事件"

/**
 * 90天时效规则：距今天数 >= 90 的事件（或日期）不可修改/删除/补录。
 * 例如 2026-07-26 时，2026-04-27（恰好90天）及更早的事件均被锁定。
 */
fun isLockedDay(epochDay: Long): Boolean =
    ChronoUnit.DAYS.between(LocalDate.ofEpochDay(epochDay), LocalDate.now()) >= 90

/**
 * 事件排序：先收支事件，后计时事件；同一类型内按发生/创建时间从新到旧。
 */
fun sortEvents(events: List<EventEntity>): List<EventEntity> =
    events.sortedWith(
        compareBy<EventEntity> { it.type }
            .thenByDescending { it.timeMinutes ?: -1 }
            .thenByDescending { it.createdAt }
    )

fun fmtMoney(v: Double): String = "¥" + String.format(Locale.US, "%.2f", v)

fun fmtPlain(v: Double): String = String.format(Locale.US, "%.2f", v)

fun fmtHours(v: Double): String {
    val s = String.format(Locale.US, "%.2f", v)
    return s.trimEnd('0').trimEnd('.')
}

fun fmtTime(timeMinutes: Int): String =
    String.format(Locale.US, "%02d:%02d", timeMinutes / 60, timeMinutes % 60)

fun fmtDateFull(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

fun fmtDateShort(date: LocalDate): String =
    "${date.monthValue}月${date.dayOfMonth}日"

private val WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

fun weekdayName(date: LocalDate): String = WEEKDAYS[date.dayOfWeek.value - 1]

fun fmtDateTime(millis: Long): String {
    val dt = java.time.Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return String.format(
        Locale.US,
        "%d年%d月%d日 %02d:%02d",
        dt.year,
        dt.monthValue,
        dt.dayOfMonth,
        dt.hour,
        dt.minute
    )
}
