package com.project.chatify.di

import app.cash.sqldelight.db.SqlDriver
import com.project.chatify.data.local.DatabaseDriverFactory
import org.koin.core.context.startKoin
import org.koin.dsl.module

val iosPlatformModule =
    module {
        single<SqlDriver> {
            val factory = DatabaseDriverFactory()
            factory.createDriver()
        }
    }

actual fun initKoin(context: Any?) {
    startKoin {
        modules(iosPlatformModule, appModules)
    }
}
