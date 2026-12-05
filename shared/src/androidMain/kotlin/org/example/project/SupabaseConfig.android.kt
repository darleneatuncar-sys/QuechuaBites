package org.example.project

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberSupabaseCredentials(): SupabaseCredentials {
    val context = LocalContext.current
    return remember(context) {
        val metadata = context.applicationContext.packageManager
            .getApplicationInfo(context.packageName, android.content.pm.PackageManager.GET_META_DATA)
            .metaData
        SupabaseCredentials(
            url = metadata?.getString("org.example.project.SUPABASE_URL").orEmpty(),
            publishableKey = metadata?.getString("org.example.project.SUPABASE_PUBLISHABLE_KEY").orEmpty(),
        )
    }
}
