plugins {
    alias(libs.plugins.foldscape.android.library)
}

android {
    namespace = "app.foldscape.themes"
    // Artwork is described with android.graphics.Path, which the tests only need to construct.
    testOptions.unitTests.isReturnDefaultValues = true
}

dependencies {
    api(projects.engine.paper)
    implementation(projects.core.model)
}
