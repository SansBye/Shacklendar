package com.shacklendar.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shacklendar.app.data.AppDatabase
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.EventRepository
import com.shacklendar.app.data.MonthlyWageEntity
import com.shacklendar.app.data.Settings
import com.shacklendar.app.util.BackgroundStore
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: EventRepository = EventRepository(
        AppDatabase.get(application).eventDao(),
        AppDatabase.get(application).settingsDao(),
        AppDatabase.get(application).monthlyWageDao()
    )

    val allEvents: StateFlow<List<EventEntity>> = repository.allEvents
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val settings: StateFlow<Settings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings.DEFAULT)

    val monthlyWages: StateFlow<List<MonthlyWageEntity>> = repository.monthlyWages
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    /** 拖动透明度滑块时的实时预览值；null 表示使用已保存的 settings.bgOpacity */
    private val _liveBgOpacity = MutableStateFlow<Float?>(null)
    val liveBgOpacity: StateFlow<Float?> = _liveBgOpacity.asStateFlow()

    fun showMessage(message: String) {
        viewModelScope.launch { _messages.emit(message) }
    }

    suspend fun addTimer(date: LocalDate, normalHours: Double, overtimeHours: Double): String? =
        repository.addTimerEvent(date, normalHours, overtimeHours)

    suspend fun updateTimer(
        id: Long,
        date: LocalDate,
        normalHours: Double,
        overtimeHours: Double
    ): String? = repository.updateTimerEvent(id, date, normalHours, overtimeHours)

    suspend fun addMoney(
        date: LocalDate,
        content: String,
        isIncome: Boolean,
        amount: Double,
        timeMinutes: Int
    ): String? = repository.addMoneyEvent(date, content, isIncome, amount, timeMinutes)

    suspend fun updateMoney(
        id: Long,
        date: LocalDate,
        content: String,
        isIncome: Boolean,
        amount: Double,
        timeMinutes: Int
    ): String? = repository.updateMoneyEvent(id, date, content, isIncome, amount, timeMinutes)

    suspend fun deleteEvent(id: Long): String? = repository.deleteEvent(id)

    suspend fun wageForMonth(yearMonth: String): Pair<Double, Double> =
        repository.wageForMonth(yearMonth)

    fun saveWagesForMonth(yearMonth: String, normalWage: Double, overtimeWage: Double) {
        viewModelScope.launch {
            repository.saveWagesForMonth(yearMonth, normalWage, overtimeWage)
            showMessage("时薪已保存")
        }
    }

    fun saveThemeMode(themeMode: String) {
        viewModelScope.launch { repository.saveThemeMode(themeMode) }
    }

    /** 拖动中：实时更新预览（不写库） */
    fun previewBgOpacity(opacity: Float) {
        _liveBgOpacity.value = opacity.coerceIn(0f, 1f)
    }

    /** 拖动结束：落库成功后清除实时预览值（避免回退闪烁） */
    fun commitBgOpacity(opacity: Float) {
        viewModelScope.launch {
            repository.saveBgOpacity(opacity)
            _liveBgOpacity.value = null
        }
    }

    fun saveBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                BackgroundStore.save(getApplication(), uri)
            }
            if (path != null) {
                repository.setBgImagePath(path)
                showMessage("背景图片已更新")
            } else {
                showMessage("图片处理失败，请重试")
            }
        }
    }

    fun clearBackgroundImage() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { BackgroundStore.clear(getApplication()) }
            repository.setBgImagePath(null)
            showMessage("已恢复默认背景")
        }
    }

    /** 导出全部数据为 JSON 到指定 Uri（与 iOS 版互通） */
    fun exportDataTo(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repository.exportDataJson()
                val stream = getApplication<Application>().contentResolver.openOutputStream(uri)
                    ?: error("无法打开输出流")
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                showMessage("数据已导出")
            } catch (e: Exception) {
                showMessage("导出失败：${e.message ?: "未知错误"}")
            }
        }
    }

    /** 从指定 Uri 导入 JSON 并替换全部数据 */
    fun importDataFrom(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("无法读取文件")
                val err = repository.importDataJson(text)
                if (err == null) showMessage("数据已导入") else showMessage(err)
            } catch (e: Exception) {
                showMessage("导入失败：${e.message ?: "未知错误"}")
            }
        }
    }
}
