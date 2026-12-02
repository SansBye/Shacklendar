package com.shacklendar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shacklendar.app.data.EventEntity
import com.shacklendar.app.data.TYPE_TIMER
import com.shacklendar.app.ui.theme.expenseColor
import com.shacklendar.app.ui.theme.incomeColor
import com.shacklendar.app.util.fmtDateShort
import com.shacklendar.app.util.fmtHours
import com.shacklendar.app.util.fmtMoney
import com.shacklendar.app.util.fmtTime
import com.shacklendar.app.util.isLockedDay
import com.shacklendar.app.util.sortEvents
import com.shacklendar.app.util.weekdayName
import java.time.LocalDate

/** 子页面顶栏（返回 + 标题） */
@Composable
fun SubPageTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 事件列表：先收支后计时，同类型内按发生/创建时间新→旧 */
@Composable
fun EventList(
    events: List<EventEntity>,
    onEventClick: (EventEntity) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) {
    val sorted = remember(events) { sortEvents(events) }
    if (sorted.isEmpty()) {
        Box(
            Modifier.fillMaxWidth().padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "当天没有事件",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sorted, key = { it.id }) { event ->
                EventRow(event = event, onClick = { onEventClick(event) })
            }
        }
    }
}

@Composable
fun EventRow(event: EventEntity, onClick: () -> Unit, showDate: Boolean = false) {
    val isTimer = event.type == TYPE_TIMER
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            if (showDate) {
                Text(
                    "${fmtDateShort(LocalDate.ofEpochDay(event.epochDay))} ${weekdayName(LocalDate.ofEpochDay(event.epochDay))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .background(
                        color = if (isTimer) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isTimer) Icons.Filled.Schedule else Icons.Filled.Payments,
                    contentDescription = null,
                    tint = if (isTimer) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (isTimer) {
                    Text(
                        "计时事件 · 合计 ${fmtHours(event.normalHours + event.overtimeHours)} 小时",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "普通 ${fmtHours(event.normalHours)} 小时 + 加班 ${fmtHours(event.overtimeHours)} 小时",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        event.content.ifBlank { "（无内容）" },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${if (event.isIncome) "收入" else "支出"} · ${fmtMoney(event.amount)} · " +
                            (event.timeMinutes?.let { fmtTime(it) } ?: "--:--"),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (event.isIncome) incomeColor() else expenseColor()
                    )
                }
            }
            if (isLockedDay(event.epochDay)) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = "已锁定",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(15.dp)
                )
            }
            }
        }
    }
}

/** 无事件提示 */
@Composable
fun EmptyHint(text: String) {
    Box(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 圆形小加号按钮文字 */
@Composable
fun AddButtonText() {
    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(4.dp))
    Text("添加")
}
