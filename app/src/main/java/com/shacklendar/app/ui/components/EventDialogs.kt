package com.shacklendar.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.TYPE_TIMER
import com.shacklendar.app.ui.MainViewModel
import com.shacklendar.app.util.MSG_DAY_LOCKED
import com.shacklendar.app.util.fmtDateFull
import com.shacklendar.app.util.fmtDateTime
import com.shacklendar.app.util.fmtHours
import com.shacklendar.app.util.fmtMoney
import com.shacklendar.app.util.fmtPlain
import com.shacklendar.app.util.fmtTime
import com.shacklendar.app.util.isLockedDay
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.launch

fun nowMinutes(): Int {
    val now = LocalTime.now()
    return now.hour * 60 + now.minute
}

/** 表单状态（新增/编辑共用） */
class EventFormState(
    initialDate: LocalDate,
    isTimerInitial: Boolean,
    normalText: String = "",
    overtimeText: String = "0",
    content: String = "",
    isIncomeInitial: Boolean = true,
    amountText: String = "",
    timeMinutesInitial: Int = nowMinutes()
) {
    var isTimer by mutableStateOf(isTimerInitial)
    var dateEpoch by mutableLongStateOf(initialDate.toEpochDay())
    var normalText by mutableStateOf(normalText)
    var overtimeText by mutableStateOf(overtimeText)
    var content by mutableStateOf(content)
    var isIncome by mutableStateOf(isIncomeInitial)
    var amountText by mutableStateOf(amountText)
    var timeMinutes by mutableIntStateOf(timeMinutesInitial)
    var error by mutableStateOf<String?>(null)
    var showDatePicker by mutableStateOf(false)
    var showTimePicker by mutableStateOf(false)
}

/** 表单校验（返回错误信息，null 表示通过） */
private fun validateForm(state: EventFormState): String? {
    val date = LocalDate.ofEpochDay(state.dateEpoch)
    // 计时事件不允许选择未来日期
    if (state.isTimer && date.isAfter(LocalDate.now())) {
        return "不能为未来日期添加计时事件，请选择今天或之前日期"
    }
    if (isLockedDay(date.toEpochDay())) return MSG_DAY_LOCKED
    return if (state.isTimer) {
        val normal = state.normalText.toDoubleOrNull()
        val overtime = state.overtimeText.toDoubleOrNull()
        when {
            normal == null -> "请输入有效的普通工时"
            normal < 0 || normal > 24 -> "普通工时需在0~24之间"
            overtime == null -> "请输入有效的加班工时"
            overtime < 0 || overtime > 24 -> "加班工时需在0~24之间"
            normal + overtime > 24 -> "普通工时与加班工时合计不能超过24小时"
            else -> null
        }
    } else {
        val amount = state.amountText.toDoubleOrNull()
        when {
            state.content.isBlank() -> "请输入事件内容"
            amount == null -> "请输入有效的金额"
            amount < 0 -> "金额不能为负数"
            else -> null
        }
    }
}

/** 表单内容（计时/收支字段 + 日期/时间选择） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventFormContent(state: EventFormState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = { state.showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(fmtDateFull(LocalDate.ofEpochDay(state.dateEpoch)))
        }
        if (state.isTimer) {
            OutlinedTextField(
                value = state.normalText,
                onValueChange = { state.normalText = it; state.error = null },
                label = { Text("普通工时（小时）") },
                supportingText = { Text("范围 0~24，可填写小数") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.overtimeText,
                onValueChange = { state.overtimeText = it; state.error = null },
                label = { Text("加班工时（小时）") },
                supportingText = { Text("范围 0~24，可填写小数") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = state.content,
                onValueChange = { state.content = it; state.error = null },
                label = { Text("事件内容") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SegmentedRow(
                options = listOf("收入", "支出"),
                selectedIndex = if (state.isIncome) 0 else 1,
                onSelect = { state.isIncome = it == 0; state.error = null }
            )
            OutlinedTextField(
                value = state.amountText,
                onValueChange = { state.amountText = it; state.error = null },
                label = { Text("金额") },
                prefix = { Text("¥ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { state.showTimePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("时间：${fmtTime(state.timeMinutes)}")
            }
        }
    }

    if (state.showDatePicker) {
        AppDatePickerDialog(
            initial = LocalDate.ofEpochDay(state.dateEpoch),
            // 最早今天-89天（90天前不可补录）；计时事件不允许未来日期，收支事件允许未来（10年内）
            minDay = LocalDate.now().minusDays(89),
            maxDay = if (state.isTimer) LocalDate.now() else LocalDate.now().plusYears(10),
            onConfirm = {
                state.dateEpoch = it.toEpochDay()
                state.showDatePicker = false
                state.error = null
            },
            onDismiss = { state.showDatePicker = false }
        )
    }
    if (state.showTimePicker) {
        AppTimePickerDialog(
            initialMinutes = state.timeMinutes,
            onConfirm = {
                state.timeMinutes = it
                state.showTimePicker = false
            },
            onDismiss = { state.showTimePicker = false }
        )
    }
}

/** 新增事件底部表单（打开即完整展开：标题/按钮/错误提示固定可见，表单区域可滚动） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEventSheet(vm: MainViewModel, initialDate: LocalDate, onDismiss: () -> Unit) {
    val state = remember {
        // 默认选中"收支"类型、"支出"方向（高频场景）
        EventFormState(initialDate = initialDate, isTimerInitial = false, isIncomeInitial = false)
    }
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
            Text(
                "新增事件",
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                SegmentedRow(
                    options = listOf("计时", "收支"),
                    selectedIndex = if (state.isTimer) 0 else 1,
                    onSelect = { state.isTimer = it == 0; state.error = null }
                )
                Spacer(Modifier.height(12.dp))
                EventFormContent(state)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                state.error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(onClick = onDismiss) { Text("取消") }
                    Button(onClick = {
                        val validationError = validateForm(state)
                        if (validationError != null) {
                            state.error = validationError
                        } else {
                            scope.launch {
                                val date = LocalDate.ofEpochDay(state.dateEpoch)
                                val result = if (state.isTimer) {
                                    vm.addTimer(date, state.normalText.toDouble(), state.overtimeText.toDouble())
                                } else {
                                    vm.addMoney(date, state.content.trim(), state.isIncome, state.amountText.toDouble(), state.timeMinutes)
                                }
                                if (result == null) {
                                    vm.showMessage("已添加")
                                    onDismiss()
                                } else {
                                    state.error = result
                                }
                            }
                        }
                    }) { Text("保存") }
                }
            }
        }
    }
}

/** 编辑事件底部表单（保存前二次确认；打开即完整展开） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEventSheet(vm: MainViewModel, original: EventEntity, onDismiss: () -> Unit) {
    val isTimer = original.type == TYPE_TIMER
    val state = remember {
        EventFormState(
            initialDate = LocalDate.ofEpochDay(original.epochDay),
            isTimerInitial = isTimer,
            normalText = if (isTimer) fmtHours(original.normalHours) else "",
            overtimeText = if (isTimer) fmtHours(original.overtimeHours) else "0",
            content = if (isTimer) "" else original.content,
            isIncomeInitial = original.isIncome,
            amountText = if (isTimer) "" else fmtPlain(original.amount),
            timeMinutesInitial = original.timeMinutes ?: nowMinutes()
        )
    }
    var showConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
            Text(
                if (isTimer) "修改计时事件" else "修改收支事件",
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                EventFormContent(state)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                state.error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(onClick = onDismiss) { Text("取消") }
                    Button(onClick = {
                        val validationError = validateForm(state)
                        if (validationError != null) state.error = validationError else showConfirm = true
                    }) { Text("保存") }
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("确认修改？") },
            text = { Text("确认保存对该事件的修改吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    scope.launch {
                        val date = LocalDate.ofEpochDay(state.dateEpoch)
                        val result = if (isTimer) {
                            vm.updateTimer(original.id, date, state.normalText.toDouble(), state.overtimeText.toDouble())
                        } else {
                            vm.updateMoney(original.id, date, state.content.trim(), state.isIncome, state.amountText.toDouble(), state.timeMinutes)
                        }
                        if (result == null) {
                            vm.showMessage("已修改")
                            onDismiss()
                        } else {
                            state.error = result
                        }
                    }
                }) { Text("确认修改") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("取消") }
            }
        )
    }
}

/** 事件详情弹窗（修改/删除需二次确认；超过90天锁定） */
@Composable
fun EventDetailDialog(vm: MainViewModel, event: EventEntity, onDismiss: () -> Unit) {
    val locked = isLockedDay(event.epochDay)
    val isTimer = event.type == TYPE_TIMER
    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // 实时读取事件所在月份的时薪（该月未设置时沿用当前时薪）；未加载完成前用快照兜底
    var monthWage by remember(event) { mutableStateOf<Pair<Double, Double>?>(null) }
    LaunchedEffect(event) {
        monthWage = vm.wageForMonth(YearMonth.from(LocalDate.ofEpochDay(event.epochDay)).toString())
    }
    val wages = monthWage ?: (event.normalWage to event.overtimeWage)

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isTimer) Icons.Filled.Schedule else Icons.Filled.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (isTimer) "计时事件" else "收支事件",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            fmtDateFull(LocalDate.ofEpochDay(event.epochDay)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "关闭")
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                if (isTimer) {
                    DetailLine("普通工时", "${fmtHours(event.normalHours)} 小时")
                    DetailLine("加班工时", "${fmtHours(event.overtimeHours)} 小时")
                    DetailLine("合计工时", "${fmtHours(event.normalHours + event.overtimeHours)} 小时")
                    DetailLine("该月时薪", "普通 ${fmtMoney(wages.first)}/时 · 加班 ${fmtMoney(wages.second)}/时")
                    DetailLine("对应薪资", fmtMoney(event.normalHours * wages.first + event.overtimeHours * wages.second))
                } else {
                    DetailLine("正文", event.content.ifBlank { "（无内容）" })
                    DetailLine("收支类型", if (event.isIncome) "收入" else "支出")
                    DetailLine("金额", fmtMoney(event.amount))
                    DetailLine("时间", event.timeMinutes?.let { fmtTime(it) } ?: "--:--")
                }
                DetailLine("添加时间", fmtDateTime(event.createdAt))
                if (locked) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "该事件超过90天，无法修改或删除",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !locked
                    ) {
                        Text("删除", color = if (locked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { showEdit = true }, enabled = !locked) { Text("修改") }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除？") },
            text = { Text("删除后无法恢复，确定要删除该事件吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        val result = vm.deleteEvent(event.id)
                        if (result == null) {
                            vm.showMessage("已删除")
                            onDismiss()
                        } else {
                            vm.showMessage(result)
                        }
                    }
                }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    if (showEdit) {
        EditEventSheet(vm, event, onDismiss = { showEdit = false; onDismiss() })
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label,
            Modifier.width(72.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

/** 三选一/二选一分段控件 */
@Composable
fun SegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Surface(
                onClick = { onSelect(index) },
                shape = RoundedCornerShape(22.dp),
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    label,
                    Modifier.padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/** 日期选择（可传入可选范围；默认不限：用于搜索等场景） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initial: LocalDate,
    minDay: LocalDate = LocalDate.of(1900, 1, 1),
    maxDay: LocalDate = LocalDate.now().plusYears(50),
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val selectable = remember(minDay, maxDay) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val day = utcTimeMillis / 86_400_000L
                return day in minDay.toEpochDay()..maxDay.toEpochDay()
            }

            override fun isSelectableYear(year: Int): Boolean = true
        }
    }
    val state: DatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = selectable
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择日期") },
        text = { DatePicker(state = state, showModeToggle = false) },
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onConfirm(LocalDate.ofEpochDay(it / 86_400_000L))
                }
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/** 时间选择（24小时制） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTimePickerDialog(
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择时间") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
