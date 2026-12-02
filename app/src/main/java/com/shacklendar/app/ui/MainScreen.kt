package com.shacklendar.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shacklendar.app.data.THEME_DARK
import com.shacklendar.app.ui.calendar.CalendarPage
import com.shacklendar.app.ui.components.AppBackground
import com.shacklendar.app.ui.more.MorePage
import com.shacklendar.app.ui.search.SearchScreen
import com.shacklendar.app.ui.settings.SettingsScreen
import com.shacklendar.app.ui.stats.StatsScreen
import com.shacklendar.app.ui.theme.ShacklendarTheme
import com.shacklendar.app.ui.today.TodayPage
import java.time.YearMonth
import kotlinx.coroutines.launch

enum class SubScreen { SETTINGS, STATS, SEARCH }

/**
 * 应用主框架：
 * - 顶部：3个指示点（状态栏下方），高亮当前页
 * - 中部：三页 HorizontalPager（日历/今日/更多）
 *   今日页左右滑动切换页面（右滑→日历，左滑→更多）；
 *   日历页月/年视图的网格区域滑动切换月/年，下方区域左滑返回今日页；
 *   日视图取消滑动换日（用顶部箭头），整页左滑返回今日页
 * - 底部：固定在屏幕下方的三个滑块标签
 * - 主题：跟随设置（浅色默认/深色）
 */
@Composable
fun MainScreen() {
    val vm: MainViewModel = viewModel()
    val settings by vm.settings.collectAsState()
    val darkTheme = settings.themeMode == THEME_DARK
    val snackbarHostState = remember { SnackbarHostState() }
    var subScreen by rememberSaveable { mutableStateOf<SubScreen?>(null) }
    // 提升到 MainScreen：打开设置/统计子页面后返回时仍停留在更多页
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    BackHandler(enabled = subScreen != null) { subScreen = null }

    ShacklendarTheme(darkTheme = darkTheme) {
        Box(Modifier.fillMaxSize()) {
            if (subScreen != null) {
                when (subScreen) {
                    SubScreen.SETTINGS -> SettingsScreen(vm, onBack = { subScreen = null })
                    SubScreen.STATS -> StatsScreen(vm, onBack = { subScreen = null })
                    SubScreen.SEARCH -> SearchScreen(vm, onBack = { subScreen = null })
                    null -> Unit
                }
            } else {
                MainPager(vm, pagerState, onOpenSub = { subScreen = it })
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 72.dp)
            )
        }
    }
}

@Composable
private fun MainPager(
    vm: MainViewModel,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onOpenSub: (SubScreen) -> Unit
) {
    val settings by vm.settings.collectAsState()
    val liveOpacity by vm.liveBgOpacity.collectAsState()
    val monthlyWages by vm.monthlyWages.collectAsState()
    val bgOpacity = liveOpacity ?: settings.bgOpacity
    val scope = rememberCoroutineScope()
    val currentYm = remember { YearMonth.now().toString() }

    // 当前月份时薪未设置提醒（普通或加班任一项未设置即提醒；本会话可关闭）
    val currentMonthWage = remember(monthlyWages, settings, currentYm) {
        monthlyWages.firstOrNull { it.yearMonth == currentYm }
            ?.let { it.normalWage to it.overtimeWage }
            ?: (settings.normalWage to settings.overtimeWage)
    }
    val wageUnset = currentMonthWage.first <= 0.0 || currentMonthWage.second <= 0.0
    var wageBannerHidden by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopPageIndicator(currentPage = pagerState.currentPage)
        if (wageUnset && !wageBannerHidden) {
            WageReminderBanner(
                onGoSettings = { onOpenSub(SubScreen.SETTINGS) },
                onDismiss = { wageBannerHidden = true }
            )
        }
        // 背景图片固定于页面滑动层之下：切换页面时背景不随内容滑动
        Box(Modifier.weight(1f)) {
            AppBackground(bgPath = settings.bgImagePath, opacity = bgOpacity)
            HorizontalPager(
                state = pagerState,
                // 始终允许页面级滑动：
                // - 今日/更多页：左右滑动切换页面
                // - 日历页：网格区域滑动由内部月/年 pager 接管（切换月/年），
                //   下方事件面板等区域滑动则切回今日页
                userScrollEnabled = true,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> CalendarPage(vm)
                    1 -> TodayPage(vm, onOpenSearch = { onOpenSub(SubScreen.SEARCH) })
                    else -> MorePage(onOpenSub = onOpenSub)
                }
            }
        }
        BottomNavBar(
            selected = pagerState.currentPage,
            onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
        )
    }
}

/** 时薪未设置提醒横幅（点击进入设置页，右侧可关闭，本会话内隐藏） */
@Composable
private fun WageReminderBanner(onGoSettings: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        onClick = onGoSettings,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "请设置当前月份的时薪，以确保统计准确。",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "关闭提醒",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TopPageIndicator(currentPage: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { index ->
                val selected = index == currentPage
                val dotWidth by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (selected) 20.dp else 8.dp,
                    label = "dotWidth"
                )
                Box(
                    Modifier
                        .width(dotWidth)
                        .height(8.dp)
                        .background(
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
        }
    }
}

private data class NavItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
private fun BottomNavBar(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        NavItem("日历", Icons.Filled.CalendarMonth),
        NavItem("今日", Icons.Filled.Today),
        NavItem("更多", Icons.Filled.MoreHoriz)
    )
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 8.dp) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            val itemWidth = maxWidth / 3
            val indicatorOffset by androidx.compose.animation.core.animateDpAsState(
                targetValue = itemWidth * selected + 8.dp,
                label = "navIndicator"
            )
            Box(
                Modifier
                    .offset(x = indicatorOffset, y = 8.dp)
                    .width(itemWidth - 16.dp)
                    .height(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(22.dp))
            )
            Row(Modifier.fillMaxWidth().height(60.dp)) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selected
                    Column(
                        modifier = Modifier
                            .width(itemWidth)
                            .fillMaxHeight()
                            .clickable { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
