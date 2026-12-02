package com.shacklendar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val TYPE_TIMER = "TIMER"
const val TYPE_MONEY = "MONEY"

/**
 * 事件实体：
 * - 计时事件：type=TIMER，记录普通/加班工时，并在添加时快照当时的时薪（保证历史统计准确）
 * - 收支事件：type=MONEY，记录正文、收支类型、金额与发生时间（分钟数）
 * timer_day 用于保证同一天只能存在一条计时事件（数据库唯一索引 + 仓库层双重校验）
 */
@Entity(
    tableName = "events",
    indices = [Index(value = ["timer_day"], unique = true)]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "normal_hours") val normalHours: Double = 0.0,
    @ColumnInfo(name = "overtime_hours") val overtimeHours: Double = 0.0,
    @ColumnInfo(name = "normal_wage") val normalWage: Double = 0.0,
    @ColumnInfo(name = "overtime_wage") val overtimeWage: Double = 0.0,
    @ColumnInfo(name = "content") val content: String = "",
    @ColumnInfo(name = "is_income") val isIncome: Boolean = true,
    @ColumnInfo(name = "amount") val amount: Double = 0.0,
    @ColumnInfo(name = "time_minutes") val timeMinutes: Int? = null,
    @ColumnInfo(name = "timer_day") val timerDay: Long? = null
)
