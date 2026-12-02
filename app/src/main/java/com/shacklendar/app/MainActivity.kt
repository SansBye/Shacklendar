package com.shacklendar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.shacklendar.app.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 不启用全屏沉浸，保留系统状态栏/导航栏
        setContent {
            MainScreen()
        }
    }
}
