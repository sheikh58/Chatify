package com.project.chatify.di

import org.koin.core.context.startKoin

expect fun initKoin(context: Any? = null)

fun commonInitKoin() {
    startKoin {
        modules(appModules)
    }
}
