package com.project.chatify.di

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import com.project.chatify.data.local.DatabaseDriverFactory
import com.project.chatify.database.ChatifyDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin
import org.koin.dsl.module

val androidPlatformModule = module {
    single<SqlDriver> {
        val factory = DatabaseDriverFactory(context = get())
        factory.createDriver()
    }
}

actual fun initKoin(context: Any?) {
    startKoin {
        androidContext(context as Context)
        modules(androidPlatformModule, appModules)
    }
}