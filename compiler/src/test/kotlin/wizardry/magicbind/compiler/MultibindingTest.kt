package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class MultibindingTest {

    @Test
    fun `IntoSet on impl is forwarded to Binds method`() {
        val result = compile(
            """
            @file:Suppress("WRONG_ANNOTATION_TARGET")
            package com.example

            import dagger.multibindings.IntoSet
            import wizardry.magicbind.BindAs
            import javax.inject.Inject

            interface Plugin

            @BindAs(Plugin::class)
            @IntoSet
            class LoggingPlugin @Inject constructor() : Plugin
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_LoggingPlugin_to_Plugin.kt")
        assertThat(generated).contains("@IntoSet")
    }

    @Test
    fun `IntoMap plus custom MapKey is forwarded to Binds method`() {
        val result = compile(
            """
            @file:Suppress("WRONG_ANNOTATION_TARGET")
            package com.example

            import dagger.MapKey
            import dagger.multibindings.IntoMap
            import wizardry.magicbind.BindAs
            import javax.inject.Inject

            @MapKey
            annotation class PluginKey(val value: String)

            interface Plugin

            @BindAs(Plugin::class)
            @IntoMap
            @PluginKey("logging")
            class LoggingPlugin @Inject constructor() : Plugin
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_LoggingPlugin_to_Plugin.kt")
        assertThat(generated).contains("@IntoMap")
        assertThat(generated).contains("@PluginKey(\"logging\")")
    }

    @Test
    fun `BindWith with BindIntoSet is forwarded to Binds method`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindIntoSet
            import wizardry.magicbind.BindWith
            import javax.inject.Inject

            @BindWith(EmailNotifierImpl::class)
            interface Notifier

            @BindIntoSet
            class EmailNotifierImpl @Inject constructor() : Notifier
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_EmailNotifierImpl_to_Notifier.kt")
        assertThat(generated).contains("@IntoSet")
    }
}
