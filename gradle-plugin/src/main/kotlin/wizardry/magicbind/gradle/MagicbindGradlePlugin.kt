package wizardry.magicbind.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project

public class MagicbindGradlePlugin : Plugin<Project> {

    override fun apply(target: Project) {
        val version = MAGICBIND_VERSION
        target.dependencies.add("compileOnly", "wizardry.magicbind:annotations:$version")
        target.dependencies.add("ksp", "wizardry.magicbind:compiler:$version")

        target.afterEvaluate {
            check(target.plugins.hasPlugin("com.google.devtools.ksp")) {
                "magicbind requires the KSP plugin to be applied (com.google.devtools.ksp)"
            }
            check(
                target.plugins.hasPlugin("dagger.hilt.android.plugin") ||
                    target.plugins.hasPlugin("com.google.dagger.hilt.android")
            ) {
                "magicbind requires the Hilt Android plugin to be applied"
            }
        }
    }
}
