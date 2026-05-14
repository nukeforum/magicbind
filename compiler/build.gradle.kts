plugins {
    alias(libs.plugins.kotlin.jvm)
    `maven-publish`
}

kotlin {
    jvmToolchain(17)
}

java {
    withSourcesJar()
}

dependencies {
    implementation(project(":annotations"))
    implementation(libs.ksp.api)
    implementation(libs.kotlinpoet)
    implementation(libs.kotlinpoet.ksp)
    implementation(libs.dagger)
    implementation(libs.hilt.core)

    testImplementation(libs.kctfork.ksp)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.truth)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "compiler"
            pom {
                licenses {
                    license {
                        name.set("The Unlicense")
                        url.set("https://unlicense.org/")
                        distribution.set("repo")
                    }
                }
            }
        }
    }
}
