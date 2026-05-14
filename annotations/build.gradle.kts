plugins {
    alias(libs.plugins.kotlin.jvm)
    `maven-publish`
}

kotlin {
    jvmToolchain(17)
    explicitApi()
}

java {
    withSourcesJar()
}

dependencies {
    api(libs.hilt.core)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "annotations"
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
