package com.shacklendar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

const val THEME_LIGHT = "LIGHT"
const val THEME_DARK = "DARK"
const val DEFAULT_BG_OPACITY = 0.5f

/**
 * 应用设置（单行表）：
 * - 普通/加班时薪：仅对当前月份生效，历史事件保存添加时的时薪快照，不做回溯更新
 * - 背景图片路径：今日/日历/更多页自定义背景（裁剪填充、立即生效）
 * - 背景透明度：背景图片的不透明度（0~1）
 * - 主题模式：浅色（默认）/深色
 */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "normal_wage") val normalWage: Double = 0.0,
    @ColumnInfo(name = "overtime_wage") val overtimeWage: Double = 0.0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
    @ColumnInfo(name = "bg_image_path") val bgImagePath: String? = null,
    @ColumnInfo(name = "theme_mode") val themeMode: String = THEME_LIGHT,
    @ColumnInfo(name = "bg_opacity") val bgOpacity: Float = DEFAULT_BG_OPACITY
)

data class Settings(
    val normalWage: Double = 0.0,
    val overtimeWage: Double = 0.0,
    val updatedAt: Long = 0L,
    val bgImagePath: String? = null,
    val themeMode: String = THEME_LIGHT,
    val bgOpacity: Float = DEFAULT_BG_OPACITY
) {
    companion object {
        val DEFAULT = Settings()
    }
}

fun SettingsEntity.toSettings(): Settings =
    Settings(normalWage, overtimeWage, updatedAt, bgImagePath, themeMode, bgOpacity)
