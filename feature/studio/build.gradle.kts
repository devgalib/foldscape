plugins {
    alias(libs.plugins.foldscape.android.library)
    alias(libs.plugins.foldscape.android.compose)
}

android {
    namespace = "app.foldscape.feature.studio"
}

dependencies {
    implementation(projects.core.astro)
    implementation(projects.core.designsystem)
    implementation(projects.wallpaper)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
}
