package org.example.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.Properties

@Composable
actual fun rememberSupabaseCredentials(): SupabaseCredentials = remember {
    val bundled = Properties().also { properties ->
        SupabaseCredentials::class.java.classLoader
            ?.getResourceAsStream("quechuabites.properties")
            ?.use(properties::load)
    }
    SupabaseCredentials(
        url = System.getProperty("quechuabites.supabase.url").orEmpty()
            .ifBlank { bundled.getProperty("url").orEmpty() },
        publishableKey = System.getProperty("quechuabites.supabase.publishableKey").orEmpty()
            .ifBlank { bundled.getProperty("publishableKey").orEmpty() },
    )
}
