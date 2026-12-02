package com.shacklendar.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.shacklendar.app.data.THEME_DARK
import com.shacklendar.app.data.THEME_LIGHT
import com.shacklendar.app.ui.MainViewModel
import com.shacklendar.app.ui.components.AppBackground
import com.shacklendar.app.ui.components.SegmentedRow
import com.shacklendar.app.ui.components.SubPageTopBar
import com.shacklendar.app.util.fmtPlain
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * 设置页：
 * - 主题设置：浅色（默认）/深色
 * - 时薪设置：支持按月份设置（默认当前月，可回溯任意历史月份）；
 *   统计优先使用事件所在月份的时薪，该月未设置时沿用当前时薪
 * - 背景设置：自定义三主页面背景图片（裁剪填充），透明度实时可调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val monthlyWages by vm.monthlyWages.collectAsState()
    val currentYm = remember { YearMonth.now() }
    var selectedYm by rememberSaveable { mutableStateOf(currentYm.toString()) }
    var loadedSignature by remember { mutableStateOf("") }
    var normalWageText by remember { mutableStateOf("") }
    var overtimeWageText by remember { mutableStateOf("") }
    var wageError by remember { mutableStateOf<String?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var opacityLocal by remember { mutableFloatStateOf(settings.bgOpacity) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    // 选中月份的时薪：优先该月设置值，否则沿用当前时薪
    val selectedWages = remember(monthlyWages, settings, selectedYm) {
        monthlyWages.firstOrNull { it.yearMonth == selectedYm }
            ?.let { it.normalWage to it.overtimeWage }
            ?: (settings.normalWage to settings.overtimeWage)
    }

    // 月份或时薪数据变化时重新载入输入框（用户编辑期间数据未变则不覆盖）
    LaunchedEffect(selectedYm, selectedWages) {
        val signature = "$selectedYm:${selectedWages.first}:${selectedWages.second}"
        if (loadedSignature != signature) {
            loadedSignature = signature
            normalWageText = fmtPlain(selectedWages.first)
            overtimeWageText = fmtPlain(selectedWages.second)
            wageError = null
        }
    }
    LaunchedEffect(settings.bgOpacity) {
        opacityLocal = settings.bgOpacity
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.saveBackgroundImage(uri)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportDataTo(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SubPageTopBar("设置", onBack)
        Spacer(Modifier.height(8.dp))

        Text(
            "主题设置",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "切换软件配色主题：浅色（默认）或深色，立即生效。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                SegmentedRow(
                    options = listOf("浅色", "深色"),
                    selectedIndex = if (settings.themeMode == THEME_DARK) 1 else 0,
                    onSelect = { index ->
                        vm.saveThemeMode(if (index == 0) THEME_LIGHT else THEME_DARK)
                    }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "时薪设置",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "默认为本月设置；可切换到历史月份（如上月）补设该月时薪。统计时优先使用事件所在月份的时薪，该月未设置时沿用当前时薪，历史统计会自动重新计算。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showMonthPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(monthLabel(selectedYm, currentYm))
                }
                if (selectedYm != currentYm.toString() && monthlyWages.none { it.yearMonth == selectedYm }) {
                    Text(
                        "该月未单独设置时薪，当前显示并沿用本月的时薪；保存后即为该月单独设置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = normalWageText,
                    onValueChange = { normalWageText = it; wageError = null },
                    label = { Text("普通时薪（元/小时）") },
                    prefix = { Text("¥ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = overtimeWageText,
                    onValueChange = { overtimeWageText = it; wageError = null },
                    label = { Text("加班时薪（元/小时）") },
                    prefix = { Text("¥ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                wageError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val normal = normalWageText.toDoubleOrNull()
                        val overtime = overtimeWageText.toDoubleOrNull()
                        wageError = when {
                            normal == null -> "请输入有效的普通时薪"
                            normal < 0 -> "普通时薪不能为负数"
                            overtime == null -> "请输入有效的加班时薪"
                            overtime < 0 -> "加班时薪不能为负数"
                            else -> {
                                vm.saveWagesForMonth(selectedYm, normal, overtime)
                                null
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存时薪")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "背景设置",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "自定义背景图片将同步应用于今日、日历与更多三个页面。图片自适应屏幕（保持宽高比填充；横屏图片默认截取图片中心区域），透明度可调，修改后立即生效。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("选择背景图片")
                }
                if (settings.bgImagePath != null) {
                    Text(
                        "实时预览",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        AppBackground(bgPath = settings.bgImagePath, opacity = opacityLocal)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "背景透明度",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${(opacityLocal * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = opacityLocal,
                        onValueChange = {
                            opacityLocal = it
                            vm.previewBgOpacity(it)
                        },
                        onValueChangeFinished = { vm.commitBgOpacity(opacityLocal) },
                        valueRange = 0f..1f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = { vm.clearBackgroundImage() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("恢复默认背景", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "数据备份",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "导出为 JSON 文件，可在安卓版与 iOS 版之间迁移全部数据（事件、各月时薪、主题与透明度设置）。导入将替换当前全部数据，建议先导出备份。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("shacklendar-data.json") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("导出数据")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("导入数据")
                }
            }
        }
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("确认导入？") },
            text = { Text("导入将替换当前全部数据，建议先导出备份。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImportUri = null
                    vm.importDataFrom(uri)
                }) { Text("确认导入", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text("取消") }
            }
        )
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            initial = YearMonth.parse(selectedYm),
            current = currentYm,
            onConfirm = {
                selectedYm = it.toString()
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false }
        )
    }
}

private fun monthLabel(yearMonth: String, current: YearMonth): String {
    val ym = YearMonth.parse(yearMonth)
    val base = "${ym.year}年${ym.monthValue}月"
    return if (ym == current) "$base（本月）" else base
}

/** 月份选择器：年份左右切换 + 12 个月份格子 */
@Composable
private fun MonthPickerDialog(
    initial: YearMonth,
    current: YearMonth,
    onConfirm: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var year by remember { mutableIntStateOf(initial.year) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "选择月份",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { year -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一年")
                    }
                    Text(
                        "${year}年",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { year += 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一年")
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0..3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (col in 0..2) {
                                val month = YearMonth.of(year, row * 3 + col + 1)
                                val selected = month == initial
                                val isCurrent = month == current
                                Surface(
                                    onClick = { onConfirm(month) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected || isCurrent) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "${month.monthValue}月",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected || isCurrent) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
