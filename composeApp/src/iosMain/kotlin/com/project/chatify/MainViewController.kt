package com.project.chatify

import androidx.compose.ui.window.ComposeUIViewController
import com.project.chatify.di.initKoin

fun MainViewController() =
    ComposeUIViewController {
        initKoin()
        App()
    }
