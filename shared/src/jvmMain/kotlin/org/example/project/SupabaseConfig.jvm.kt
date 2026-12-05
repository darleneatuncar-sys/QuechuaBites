package org.example.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberSupabaseCredentials(): SupabaseCredentials = remember {
    SupabaseCredentials(
        url = System.getProperty("quechuabites.supabase.url").orEmpty(),
        publishableKey = System.getProperty("quechuabites.supabase.publishableKey").orEmpty(),
    )
}
