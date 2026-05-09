package com.project.chatify

import com.project.chatify.di.initKoin
import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController {
    initKoin()
    App()
}