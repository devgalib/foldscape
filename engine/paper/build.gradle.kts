plugins {
    alias(libs.plugins.foldscape.android.library)
}

android {
    namespace = "app.foldscape.engine.paper"
}

dependencies {
    api(projects.engine.core)
    api(projects.engine.gl)
    api(projects.engine.theme)
}
