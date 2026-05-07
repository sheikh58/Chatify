package com.project.chatify.di

import android.content.Context
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin


actual fun initKoin(context: Any?) {
    startKoin {
        androidContext(context as Context)
        modules(appModules)
    }
}
