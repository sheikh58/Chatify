package com.project.chatify.utils

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // iOS handles back navigation natively, no-op implementation
}
