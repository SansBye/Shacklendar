package com.shacklendar.app.data

import com.shacklendar.app.util.MSG_DAY_LOCKED
import com.shacklendar.app.util.MSG_DUP_TIMER
import com.shacklendar.app.util.MSG_EVENT_LOCKED
import com.shacklendar.app.util.isLockedDay
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 事件仓库：集中处理业务规则
 * - 同一天只能存在一个计时事件
 * - 超过90天的事件不可修改/删除，也不可补录
 * - 时薪按月份管理：统计优先使用事件所在月份的时薪，该月未设置时沿用当前时薪；
 *   计时事件添加/移动时快照其所在月份的时薪
 */
class EventRepository(
    private val eventDao: EventDao,
    private val settingsDao: SettingsDao,
    private val monthlyWageDao: MonthlyWageDao
) {

    val allEvents: Flow<List<EventEntity>> = eventDao.observeAll()

    val settings: Flow<Settings> =
        settingsDao.observe().map { it?.toSettings() ?: Settings.DEFAULT }

    val monthlyWages: Flow<List<MonthlyWageEntity>> = monthlyWageDao.observeAll()

    /** 某月份时薪：优先该月设置值，否则沿用当前时薪（settings 表） */
    suspend fun wageForMonth(yearMonth: String): Pair<Double, Double> {
        val monthly = monthlyWageDao.get(yearMonth)
        if (monthly != null) return monthly.normalWage to monthly.overtimeWage
        val current = settingsDao.get()
        return (current?.normalWage ?: 0.0) to (current?.overtimeWage ?: 0.0)
    }

    suspend fun addTimerEvent(date: LocalDate, normalHours: Double, overtimeHours: Double): String? {
        if (isLockedDay(date.toEpochDay())) return MSG_DAY_LOCKED
        if (eventDao.getTimerByDay(date.toEpochDay()) != null) return MSG_DUP_TIMER
        val (normalWage, overtimeWage) = wageForMonth(YearMonth.from(date).toString())
        eventDao.insert(
            EventEntity(
                type = TYPE_TIMER,
                epochDay = date.toEpochDay(),
                createdAt = System.currentTimeMillis(),
                normalHours = normalHours,
                overtimeHours = overtimeHours,
                normalWage = normalWage,
                overtimeWage = overtimeWage,
                timerDay = date.toEpochDay()
            )
        )
        return null
    }

    suspend fun updateTimerEvent(
        id: Long,
        date: LocalDate,
        normalHours: Double,
        overtimeHours: Double
    ): String? {
        val existing = eventDao.getById(id) ?: return "事件不存在"
        if (isLockedDay(existing.epochDay)) return MSG_EVENT_LOCKED
        if (existing.epochDay != date.toEpochDay() &&
            eventDao.getTimerByDayExcluding(date.toEpochDay(), id) != null
        ) {
            return MSG_DUP_TIMER
        }
        // 移动到新日期时，快照同步为新日期所在月份的时薪
        val (normalWage, overtimeWage) = wageForMonth(YearMonth.from(date).toString())
        eventDao.update(
            existing.copy(
                epochDay = date.toEpochDay(),
                normalHours = normalHours,
                overtimeHours = overtimeHours,
                normalWage = normalWage,
                overtimeWage = overtimeWage,
                timerDay = date.toEpochDay()
            )
        )
        return null
    }

    suspend fun addMoneyEvent(
        date: LocalDate,
        content: String,
        isIncome: Boolean,
        amount: Double,
        timeMinutes: Int
    ): String? {
        if (isLockedDay(date.toEpochDay())) return MSG_DAY_LOCKED
        eventDao.insert(
            EventEntity(
                type = TYPE_MONEY,
                epochDay = date.toEpochDay(),
                createdAt = System.currentTimeMillis(),
                content = content,
                isIncome = isIncome,
                amount = amount,
                timeMinutes = timeMinutes,
                timerDay = null
            )
        )
        return null
    }

    suspend fun updateMoneyEvent(
        id: Long,
        date: LocalDate,
        content: String,
        isIncome: Boolean,
        amount: Double,
        timeMinutes: Int
    ): String? {
        val existing = eventDao.getById(id) ?: return "事件不存在"
        if (isLockedDay(existing.epochDay)) return MSG_EVENT_LOCKED
        eventDao.update(
            existing.copy(
                epochDay = date.toEpochDay(),
                content = content,
                isIncome = isIncome,
                amount = amount,
                timeMinutes = timeMinutes
            )
        )
        return null
    }

    suspend fun deleteEvent(id: Long): String? {
        val existing = eventDao.getById(id) ?: return "事件不存在"
        if (isLockedDay(existing.epochDay)) return MSG_EVENT_LOCKED
        eventDao.delete(existing)
        return null
    }

    /** 读取当前设置行（不存在时按默认值构造），各保存方法基于它复制更新，避免丢失其他字段 */
    private suspend fun currentOrDefault(): SettingsEntity {
        val current = settingsDao.get()
        return SettingsEntity(
            id = 1,
            normalWage = current?.normalWage ?: 0.0,
            overtimeWage = current?.overtimeWage ?: 0.0,
            updatedAt = System.currentTimeMillis(),
            bgImagePath = current?.bgImagePath,
            themeMode = current?.themeMode ?: THEME_LIGHT,
            bgOpacity = current?.bgOpacity ?: DEFAULT_BG_OPACITY
        )
    }

    /** 保存指定月份的时薪；若是当前月份，同时同步 settings 中的当前时薪 */
    suspend fun saveWagesForMonth(yearMonth: String, normalWage: Double, overtimeWage: Double) {
        monthlyWageDao.upsert(MonthlyWageEntity(yearMonth, normalWage, overtimeWage))
        if (yearMonth == YearMonth.now().toString()) {
            settingsDao.upsert(
                currentOrDefault().copy(normalWage = normalWage, overtimeWage = overtimeWage)
            )
        }
    }

    suspend fun setBgImagePath(path: String?) {
        settingsDao.upsert(currentOrDefault().copy(bgImagePath = path))
    }

    suspend fun saveThemeMode(themeMode: String) {
        settingsDao.upsert(currentOrDefault().copy(themeMode = themeMode))
    }

    suspend fun saveBgOpacity(opacity: Float) {
        settingsDao.upsert(currentOrDefault().copy(bgOpacity = opacity.coerceIn(0f, 1f)))
    }

    // MARK: 数据导出/导入（JSON，与 iOS 版互通）

    /** 导出全部数据为 JSON（键名与 iOS 版一致：id 为字符串，null 用 JSONObject.NULL） */
    suspend fun exportDataJson(): String {
        val root = org.json.JSONObject()
        root.put("format", "shacklendar")
        root.put("version", 1)

        val s = settingsDao.get()
        val settingsObj = org.json.JSONObject().apply {
            put("normalWage", s?.normalWage ?: 0.0)
            put("overtimeWage", s?.overtimeWage ?: 0.0)
            put("themeMode", s?.themeMode ?: THEME_LIGHT)
            put("bgOpacity", (s?.bgOpacity ?: DEFAULT_BG_OPACITY).toDouble())
        }
        root.put("settings", settingsObj)

        val mwArr = org.json.JSONArray()
        for (w in monthlyWageDao.getAll()) {
            mwArr.put(
                org.json.JSONObject().apply {
                    put("yearMonth", w.yearMonth)
                    put("normalWage", w.normalWage)
                    put("overtimeWage", w.overtimeWage)
                }
            )
        }
        root.put("monthlyWages", mwArr)

        val evArr = org.json.JSONArray()
        for (e in eventDao.getAll()) {
            evArr.put(
                org.json.JSONObject().apply {
                    put("id", e.id.toString())
                    put("type", e.type)
                    put("epochDay", e.epochDay)
                    put("createdAt", e.createdAt)
                    put("normalHours", e.normalHours)
                    put("overtimeHours", e.overtimeHours)
                    put("normalWage", e.normalWage)
                    put("overtimeWage", e.overtimeWage)
                    put("content", e.content)
                    put("isIncome", e.isIncome)
                    put("amount", e.amount)
                    put("timeMinutes", e.timeMinutes ?: org.json.JSONObject.NULL)
                    put("timerDay", e.timerDay ?: org.json.JSONObject.NULL)
                }
            )
        }
        root.put("events", evArr)
        return root.toString()
    }

    /** 导入 JSON 并替换全部数据（先完整解析校验，全部通过后落库）；返回 null 表示成功 */
    suspend fun importDataJson(json: String): String? {
        val root = try {
            org.json.JSONObject(json)
        } catch (_: Exception) {
            return "数据文件解析失败"
        }
        if (root.optString("format") != "shacklendar") return "数据文件格式不支持"

        val evArr = root.optJSONArray("events") ?: return "数据文件缺少 events 字段"
        val events = mutableListOf<EventEntity>()
        for (i in 0 until evArr.length()) {
            val o = evArr.getJSONObject(i)
            val type = o.optString("type")
            if (type != TYPE_TIMER && type != TYPE_MONEY) return "数据校验失败：未知事件类型"
            events.add(
                EventEntity(
                    type = type,
                    epochDay = o.optLong("epochDay"),
                    createdAt = o.optLong("createdAt"),
                    normalHours = o.optDouble("normalHours", 0.0),
                    overtimeHours = o.optDouble("overtimeHours", 0.0),
                    normalWage = o.optDouble("normalWage", 0.0),
                    overtimeWage = o.optDouble("overtimeWage", 0.0),
                    content = o.optString("content"),
                    isIncome = o.optBoolean("isIncome", true),
                    amount = o.optDouble("amount", 0.0),
                    timeMinutes = if (o.isNull("timeMinutes")) null else o.optInt("timeMinutes"),
                    timerDay = if (type == TYPE_TIMER) o.optLong("epochDay") else null
                )
            )
        }
        val timerDays = mutableSetOf<Long>()
        for (e in events) {
            if (e.type == TYPE_TIMER && !timerDays.add(e.epochDay)) {
                return "数据校验失败：同一天存在多个计时事件"
            }
        }

        val mwArr = root.optJSONArray("monthlyWages") ?: org.json.JSONArray()
        val monthly = mutableListOf<MonthlyWageEntity>()
        for (i in 0 until mwArr.length()) {
            val o = mwArr.getJSONObject(i)
            monthly.add(
                MonthlyWageEntity(
                    yearMonth = o.optString("yearMonth"),
                    normalWage = o.optDouble("normalWage", 0.0),
                    overtimeWage = o.optDouble("overtimeWage", 0.0)
                )
            )
        }

        val sObj = root.optJSONObject("settings")

        // 全部解析校验通过后落库
        eventDao.deleteAll()
        for (e in events) eventDao.insert(e)
        monthlyWageDao.deleteAll()
        for (m in monthly) monthlyWageDao.upsert(m)
        if (sObj != null) {
            val current = settingsDao.get()
            settingsDao.upsert(
                SettingsEntity(
                    id = 1,
                    normalWage = sObj.optDouble("normalWage", 0.0),
                    overtimeWage = sObj.optDouble("overtimeWage", 0.0),
                    updatedAt = System.currentTimeMillis(),
                    bgImagePath = current?.bgImagePath,
                    themeMode = if (sObj.optString("themeMode") == THEME_DARK) THEME_DARK else THEME_LIGHT,
                    bgOpacity = sObj.optDouble("bgOpacity", DEFAULT_BG_OPACITY.toDouble()).toFloat()
                )
            )
        }
        return null
    }
}
