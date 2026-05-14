plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.android.library) apply false
}

allprojects {
    group = "wizardry.magicbind"
    version = providers.gradleProperty("magicbind.version").get()
}
