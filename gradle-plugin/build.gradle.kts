plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-gradle-plugin`
    `maven-publish`
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    compileOnly(gradleApi())
}

gradlePlugin {
    plugins {
        create("magicbind") {
            id = "io.magicbind"
            displayName = "magicbind"
            description = "Wires the magicbind KSP processor and annotations into a Hilt-using project."
            implementationClass = "io.magicbind.gradle.MagicbindGradlePlugin"
        }
    }
}
