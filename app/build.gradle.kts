import java.util.Properties

plugins {
    alias(libs.plugins.foldscape.android.application)
    alias(libs.plugins.foldscape.android.compose)
}

// Release signing is read from an untracked file, so a clone builds without any secrets.
val keystore =
    Properties().apply {
        val file = rootProject.file("keystore.properties")
        if (file.exists()) file.inputStream().use(::load)
    }

android {
    namespace = "app.foldscape"

    defaultConfig {
        applicationId = "app.foldscape"
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (!keystore.isEmpty) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        // Release code signed with the debug key, for measuring performance on a device.
        create("benchmark") {
            initWith(getByName("release"))
            applicationIdSuffix = ".benchmark"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    // The app speaks English. Without this, the libraries bring their own words in eighty languages.
    androidResources {
        localeFilters += "en"
    }

    packaging {
        // Read by build tools and debuggers only. One copy of the Apache licence of AndroidX stays in.
        resources.excludes +=
            setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/androidx/{annotation,collection,datastore}/**",
                "/META-INF/androidx/lifecycle/lifecycle-common-java8/**",
                "/META-INF/*.version",
                "/META-INF/*.kotlin_module",
                "/kotlin/**",
                "/kotlin-tooling-metadata.json",
                "/DebugProbesKt.bin",
            )
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.feature.studio)
    implementation(projects.wallpaper)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.profileinstaller)
}
