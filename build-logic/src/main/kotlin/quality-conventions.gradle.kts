plugins {
    alias(libs.plugins.spotless)
}

spotless {
    java {
        googleJavaFormat(libs.versions.formatter.get()).aosp()
    }
}
