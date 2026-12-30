plugins {
    alias(libs.plugins.foldscape.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.foldscape.data.settings"
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
}
