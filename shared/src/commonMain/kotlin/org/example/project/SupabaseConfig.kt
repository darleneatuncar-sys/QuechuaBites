package org.example.project

import androidx.compose.runtime.Composable

data class SupabaseCredentials(
    val url: String,
    val publishableKey: String,
) {
    val isConfigured: Boolean get() = url.startsWith("https://") && publishableKey.startsWith("sb_publishable_")
}

@Composable
expect fun rememberSupabaseCredentials(): SupabaseCredentials
