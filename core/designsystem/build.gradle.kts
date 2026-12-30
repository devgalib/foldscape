plugins {
    alias(libs.plugins.foldscape.android.library)
    alias(libs.plugins.foldscape.android.compose)
}

android {
    namespace = "app.foldscape.core.designsystem"
}

dependencies {
    implementation(libs.androidx.core.ktx)
}
