plugins {
    alias(libs.plugins.foldscape.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.model)
    api(projects.engine.core)
    implementation(libs.kotlinx.serialization.json)
}
