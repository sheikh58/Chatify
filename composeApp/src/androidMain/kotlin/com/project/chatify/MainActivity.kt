package com.project.chatify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.project.chatify.di.initKoin
import com.project.chatify.sync.PendingSyncService
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val syncService: PendingSyncService by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (org.koin.core.context.GlobalContext.getOrNull() == null) {
            initKoin(context = this)
        }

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
