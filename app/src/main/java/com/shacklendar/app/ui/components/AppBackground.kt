package com.shacklendar.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shacklendar.app.util.BackgroundStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 三主页面（今日/日历/更多）共用的背景：
 * - 自定义图片裁剪填充（横屏图截取中心区域），透明度可调
 * - 未设置图片时显示柔和渐变
 */
@Composable
fun AppBackground(bgPath: String?, opacity: Float) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val maxEdgePx = with(density) {
        maxOf(configuration.screenWidthDp.dp, configuration.screenHeightDp.dp).roundToPx()
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
        )
        if (bgPath != null) {
            var image by remember(bgPath) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(bgPath) {
                image = withContext(Dispatchers.IO) {
                    BackgroundStore.load(context, bgPath, maxEdgePx)?.asImageBitmap()
                }
            }
            image?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = opacity.coerceIn(0f, 1f)
                )
            }
        }
    }
}
