import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.gradle.api.tasks.WriteProperties
import java.util.Properties

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) propertiesFile.inputStream().use(::load)
}
val supabaseUrl = localProperties.getProperty("SUPABASE_URL", "")
val supabasePublishableKey = localProperties.getProperty("SUPABASE_PUBLISHABLE_KEY", "")
val generatedSupabaseResources = layout.buildDirectory.dir("generated/supabase-resources")
val generateSupabaseConfig by tasks.registering(WriteProperties::class) {
    destinationFile = generatedSupabaseResources.get().file("quechuabites.properties").asFile
    property("url", supabaseUrl)
    property("publishableKey", supabasePublishableKey)
}

sourceSets.named("main") {
    resources.srcDir(generatedSupabaseResources)
}

tasks.named("processResources") {
    dependsOn(generateSupabaseConfig)
}

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "org.example.project.MainKt"
        jvmArgs += listOf(
            "-Dquechuabites.supabase.url=$supabaseUrl",
            "-Dquechuabites.supabase.publishableKey=$supabasePublishableKey",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "quechuabites"
            packageVersion = "1.0.4"
            jvmArgs += listOf(
                "-Dquechuabites.supabase.url=$supabaseUrl",
                "-Dquechuabites.supabase.publishableKey=$supabasePublishableKey",
            )
            windows {
                menu = true
                menuGroup = "QuechuaBites"
                shortcut = true
            }
        }
    }
}
