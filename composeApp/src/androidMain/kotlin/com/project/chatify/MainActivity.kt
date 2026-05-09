package com.project.chatify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.project.chatify.di.initKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Initialize Koin dependency injection
        if (org.koin.core.context.GlobalContext.getOrNull() == null) {
            initKoin(context = this)
        }

        // Start periodic WorkManager sync
        val syncService = com.project.chatify.sync.PendingSyncService()
        syncService.startPeriodicSync(this)

        setContent {
            App()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
