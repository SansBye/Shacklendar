package com.shacklendar.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 应用是否处于深色主题（由设置页切换，默认浅色）。
 * 通过 CompositionLocal 传递，供 incomeColor/expenseColor 等使用。
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

// ---- 柔和粉+蓝配色（浅色） ----
val SoftBlueLight = Color(0xFF5B7FB4)
val SoftBlueLightDark = Color(0xFFA9C3EC)
val IncomeGreen = Color(0xFF2E7D32)
val IncomeGreenDark = Color(0xFF9CCFA0)
val ExpenseRed = Color(0xFFC04851)
val ExpenseRedDark = Color(0xFFEFA7AE)

private val LightColors = lightColorScheme(
    primary = SoftBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6F8),
    onPrimaryContainer = Color(0xFF16263F),
    secondary = Color(0xFFB97A93),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6DCE6),
    onSecondaryContainer = Color(0xFF3E1828),
    tertiary = Color(0xFF9C5C79),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF2DCE6),
    onTertiaryContainer = Color(0xFF341523),
    // 柔和暖白背景（护眼），文字保持高对比深色
    background = Color(0xFFFAF4EA),
    onBackground = Color(0xFF211C18),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF211C18),
    surfaceVariant = Color(0xFFF2E9DE),
    onSurfaceVariant = Color(0xFF4A423B),
    outline = Color(0xFF7A7067),
    outlineVariant = Color(0xFFCCC0B3),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = SoftBlueLightDark,
    onPrimary = Color(0xFF243B63),
    primaryContainer = Color(0xFF3D5E94),
    onPrimaryContainer = Color(0xFFDCE6F8),
    secondary = Color(0xFFE8B7CC),
    onSecondary = Color(0xFF47283A),
    secondaryContainer = Color(0xFF62414F),
    onSecondaryContainer = Color(0xFFF6DCE6),
    tertiary = Color(0xFFE2AFC9),
    onTertiary = Color(0xFF4B2A3D),
    tertiaryContainer = Color(0xFF634154),
    onTertiaryContainer = Color(0xFFF2DCE6),
    background = Color(0xFF161216),
    onBackground = Color(0xFFEFE6EC),
    surface = Color(0xFF1E181D),
    onSurface = Color(0xFFEFE6EC),
    surfaceVariant = Color(0xFF44363E),
    onSurfaceVariant = Color(0xFFD3C4CD),
    outline = Color(0xFF9C8D96),
    outlineVariant = Color(0xFF4A3C44),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun incomeColor(): Color = if (LocalDarkTheme.current) IncomeGreenDark else IncomeGreen

@Composable
fun expenseColor(): Color = if (LocalDarkTheme.current) ExpenseRedDark else ExpenseRed

@Suppress("DEPRECATION")
@Composable
fun ShacklendarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    // 保持系统状态栏/导航栏可见，并让其配色跟随应用主题
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
