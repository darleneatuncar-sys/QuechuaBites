import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) propertiesFile.inputStream().use(::load)
}
val supabaseUrl = localProperties.getProperty("SUPABASE_URL", "")
val supabasePublishableKey = localProperties.getProperty("SUPABASE_PUBLISHABLE_KEY", "")
val generatedSupabaseResources = layout.buildDirectory.dir("generated/supabase-resources")
val generateSupabaseConfig by tasks.registering {
    val outputFile = generatedSupabaseResources.map { it.file("quechuabites.properties") }
    inputs.property("supabaseUrl", supabaseUrl)
    inputs.property("supabasePublishableKey", supabasePublishableKey)
    outputs.file(outputFile)
    doLast {
        require(supabaseUrl.isNotBlank() && supabasePublishableKey.isNotBlank()) {
            "SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY must be configured before packaging Desktop."
        }
        val configFile = outputFile.get().asFile
        configFile.parentFile.mkdirs()
        Properties().apply {
            setProperty("url", supabaseUrl)
            setProperty("publishableKey", supabasePublishableKey)
        }.store(configFile.outputStream(), "Generated during build")
    }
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
            packageVersion = "1.0.3"
            windows {
                menu = true
                menuGroup = "QuechuaBites"
                shortcut = true
            }
        }
    }
}
