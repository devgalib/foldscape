plugins {
    alias(libs.plugins.foldscape.android.library)
}

android {
    namespace = "app.foldscape.wallpaper"
}

dependencies {
    api(projects.core.model)
    api(projects.themes)
    api(projects.data.settings)
    api(projects.data.weather)
    implementation(projects.core.astro)
    implementation(libs.kotlinx.coroutines.android)
}
