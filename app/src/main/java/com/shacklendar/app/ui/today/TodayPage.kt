package com.shacklendar.app.ui.today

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.TYPE_MONEY
import com.shacklendar.app.ui.MainViewModel
import com.shacklendar.app.ui.components.AddEventSheet
import com.shacklendar.app.ui.components.EventDetailDialog
import com.shacklendar.app.ui.components.EventList
import com.shacklendar.app.ui.theme.expenseColor
import com.shacklendar.app.ui.theme.incomeColor
import com.shacklendar.app.util.fmtDateFull
import com.shacklendar.app.util.fmtMoney
import com.shacklendar.app.util.weekdayName
import java.time.LocalDate

/**
 * 今日页（首页）：
 * - 顶部横幅显示当日日期（日历样式）
 * - 横幅下方列出当日事件（先收支后计时）
 * - 右下角固定“+”悬浮按钮新增事件，左下角放大镜按钮搜索事件
 * - 自定义背景图片（设置页配置，透明度可调，立即生效）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayPage(vm: MainViewModel, onOpenSearch: () -> Unit) {
    val events by vm.allEvents.collectAsState()
    val today = remember { LocalDate.now() }
    val todayEvents = remember(events, today) { events.filter { it.epochDay == today.toEpochDay() } }
    val todayIncome = remember(todayEvents) {
        todayEvents.filter { it.type == TYPE_MONEY && it.isIncome }.sumOf { it.amount }
    }
    val todayExpense = remember(todayEvents) {
        todayEvents.filter { it.type == TYPE_MONEY && !it.isIncome }.sumOf { it.amount }
    }
    var showAdd by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<EventEntity?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            DateBanner(date = today, income = todayIncome, expense = todayExpense)
            Spacer(Modifier.height(16.dp))
            Text("今日事件", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f)) {
                EventList(
                    events = todayEvents,
                    onEventClick = { detail = it },
                    bottomPadding = 88.dp
                )
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape
        ) {
            Icon(Icons.Filled.Add, contentDescription = "新增事件", modifier = Modifier.size(26.dp))
        }
        FloatingActionButton(
            onClick = onOpenSearch,
            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = CircleShape
        ) {
            Icon(Icons.Filled.Search, contentDescription = "搜索事件", modifier = Modifier.size(24.dp))
        }
    }

    if (showAdd) {
        AddEventSheet(vm, initialDate = today, onDismiss = { showAdd = false })
    }
    detail?.let { event ->
        EventDetailDialog(vm, event, onDismiss = { detail = null })
    }
}

/** 日历样式的日期横幅（右侧展示今日支出/今日收入统计） */
@Composable
private fun DateBanner(date: LocalDate, income: Double, expense: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${date.monthValue}月",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    "${date.year}年",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${date.dayOfMonth}",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        weekdayName(date),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        if (date == LocalDate.now()) "今天" else fmtDateFull(date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "今日支出",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            fmtMoney(expense),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = expenseColor()
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "今日收入",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            fmtMoney(income),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = incomeColor()
                        )
                    }
                }
            }
        }
    }
}
