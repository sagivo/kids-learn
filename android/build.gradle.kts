import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The same two assignments are the iOS target's base configuration.
val appVersion = Properties().apply {
    rootProject.file("ios/Version.xcconfig").inputStream().use { load(it) }
}

android {
    namespace = "dev.littlegrove"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.littlegrove"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersion.getProperty("CURRENT_PROJECT_VERSION").toInt()
        versionName = appVersion.getProperty("MARKETING_VERSION")
    }

    buildFeatures { compose = true }
    buildTypes {
        create("preview") {
            // Local sideloading only. Release artifacts require a publisher's signing key.
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].assets.srcDir("../shared/src/commonMain/assets")
    androidResources { noCompress += listOf("wav", "ogg", "mp4") }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.10.1")
}

// Adaptive icons need an Android drawable, even though the artwork is shared.
val launcherArt by tasks.registering(Copy::class) {
    from("../shared/src/commonMain/composeResources/drawable/buddies_logo.webp")
    into(layout.buildDirectory.dir("generated/launcher/drawable-nodpi"))
}
android.sourceSets["main"].res.srcDir(layout.buildDirectory.dir("generated/launcher"))
tasks.named("preBuild") { dependsOn(launcherArt) }
