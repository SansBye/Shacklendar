package com.shacklendar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 各月份的时薪记录（"2026-07" 形式）。
 * 统计薪资时优先使用事件所在月份的时薪；该月未设置时沿用当前时薪（settings 表）。
 */
@Entity(tableName = "monthly_wages")
data class MonthlyWageEntity(
    @PrimaryKey @ColumnInfo(name = "yearMonth") val yearMonth: String,
    @ColumnInfo(name = "normalWage") val normalWage: Double = 0.0,
    @ColumnInfo(name = "overtimeWage") val overtimeWage: Double = 0.0
)
