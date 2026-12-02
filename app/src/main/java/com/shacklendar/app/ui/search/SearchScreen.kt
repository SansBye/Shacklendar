package com.shacklendar.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.TYPE_MONEY
import com.shacklendar.app.ui.MainViewModel
import com.shacklendar.app.ui.components.AppDatePickerDialog
import com.shacklendar.app.ui.components.EventDetailDialog
import com.shacklendar.app.ui.components.EventRow
import com.shacklendar.app.ui.components.SubPageTopBar
import com.shacklendar.app.util.fmtDateShort
import java.time.LocalDate

/**
 * 搜索页：按正文模糊 / 金额范围 / 日期范围组合查询已有事件，
 * 结果列表展示日期、类型、内容、金额/工时，点击查看详情。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(vm: MainViewModel, onBack: () -> Unit) {
    val events by vm.allEvents.collectAsState()
    var keyword by rememberSaveable { mutableStateOf("") }
    var minAmountText by rememberSaveable { mutableStateOf("") }
    var maxAmountText by rememberSaveable { mutableStateOf("") }
    var startEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    var endEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<EventEntity?>(null) }

    val results = remember(events, keyword, minAmountText, maxAmountText, startEpoch, endEpoch) {
        filterEvents(
            events = events,
            keyword = keyword,
            minAmount = minAmountText.toDoubleOrNull(),
            maxAmount = maxAmountText.toDoubleOrNull(),
            startEpoch = startEpoch,
            endEpoch = endEpoch
        )
    }
    val hasCondition = keyword.isNotBlank() || minAmountText.isNotBlank() ||
        maxAmountText.isNotBlank() || startEpoch != null || endEpoch != null

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar("搜索", onBack, Modifier.padding(horizontal = 16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = keyword,
                onValueChange = { keyword = it },
                label = { Text("关键字（按事件内容模糊搜索）") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minAmountText,
                    onValueChange = { minAmountText = it },
                    label = { Text("最低金额") },
                    prefix = { Text("¥ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxAmountText,
                    onValueChange = { maxAmountText = it },
                    label = { Text("最高金额") },
                    prefix = { Text("¥ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showStartPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(startEpoch?.let { fmtDateShort(LocalDate.ofEpochDay(it)) } ?: "起始日期")
                }
                OutlinedButton(
                    onClick = { showEndPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(endEpoch?.let { fmtDateShort(LocalDate.ofEpochDay(it)) } ?: "结束日期")
                }
            }
            if (hasCondition) {
                TextButton(onClick = {
                    keyword = ""
                    minAmountText = ""
                    maxAmountText = ""
                    startEpoch = null
                    endEpoch = null
                }) { Text("清空条件") }
            }
        }
        if (hasCondition) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "查询结果（${results.size}）",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (!hasCondition) {
            Text(
                "输入查询条件后自动显示结果",
                Modifier.fillMaxWidth().padding(vertical = 32.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        } else if (results.isEmpty()) {
            Text(
                "未找到符合条件的事件",
                Modifier.fillMaxWidth().padding(vertical = 32.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.id }) { event ->
                    EventRow(event = event, onClick = { detail = event }, showDate = true)
                }
            }
        }
    }

    if (showStartPicker) {
        AppDatePickerDialog(
            initial = startEpoch?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now(),
            onConfirm = { startEpoch = it.toEpochDay(); showStartPicker = false },
            onDismiss = { showStartPicker = false }
        )
    }
    if (showEndPicker) {
        AppDatePickerDialog(
            initial = endEpoch?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now(),
            onConfirm = { endEpoch = it.toEpochDay(); showEndPicker = false },
            onDismiss = { showEndPicker = false }
        )
    }
    detail?.let { event ->
        EventDetailDialog(vm, event, onDismiss = { detail = null })
    }
}

/** 组合过滤：关键字（收支正文模糊）、金额范围（仅收支）、日期范围（全部类型），按日期新→旧排序 */
private fun filterEvents(
    events: List<EventEntity>,
    keyword: String,
    minAmount: Double?,
    maxAmount: Double?,
    startEpoch: Long?,
    endEpoch: Long?
): List<EventEntity> {
    val trimmed = keyword.trim()
    return events.filter { event ->
        val day = event.epochDay
        val dateOk = (startEpoch == null || day >= startEpoch) && (endEpoch == null || day <= endEpoch)
        val keywordOk = if (trimmed.isEmpty()) {
            true
        } else {
            event.type == TYPE_MONEY && event.content.contains(trimmed, ignoreCase = true)
        }
        val amountOk = if (minAmount == null && maxAmount == null) {
            true
        } else {
            event.type == TYPE_MONEY &&
                (minAmount == null || event.amount >= minAmount) &&
                (maxAmount == null || event.amount <= maxAmount)
        }
        dateOk && keywordOk && amountOk
    }.sortedByDescending { it.epochDay }
}
