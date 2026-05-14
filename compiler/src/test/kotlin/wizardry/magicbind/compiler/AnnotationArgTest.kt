package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class AnnotationArgTest {

    @Test
    fun `MapKey annotation with KClass value is forwarded with class literal syntax`() {
        val result = compile(
            """
            package com.example

            import dagger.MapKey
            import wizardry.magicbind.BindAs
            import wizardry.magicbind.BindIntoMap
            import javax.inject.Inject

            @MapKey
            annotation class ClassKey(val value: kotlin.reflect.KClass<*>)

            interface Plugin

            class TimerPlugin

            @BindAs(Plugin::class)
            @BindIntoMap
            @ClassKey(TimerPlugin::class)
            class TimerImpl @Inject constructor() : Plugin
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_TimerImpl_to_Plugin.kt")
        assertThat(generated).contains("@ClassKey(TimerPlugin::class)")
    }

    @Test
    fun `qualifier annotation with enum value is forwarded with qualified enum syntax`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            import javax.inject.Qualifier

            enum class Channel { INTERNAL, EXTERNAL }

            @Qualifier
            annotation class ForChannel(val value: Channel)

            interface ApiClient

            @BindAs(ApiClient::class)
            @ForChannel(Channel.INTERNAL)
            class InternalClient @Inject constructor() : ApiClient
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_InternalClient_to_ApiClient.kt")
        assertThat(generated).contains("@ForChannel(Channel.INTERNAL)")
    }

    @Test
    fun `qualifier annotation with int array value is forwarded as bracketed list`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            import javax.inject.Qualifier

            @Qualifier
            annotation class Tagged(val tags: IntArray)

            interface Job

            @BindAs(Job::class)
            @Tagged(tags = [1, 2, 3])
            class TaggedJob @Inject constructor() : Job
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_TaggedJob_to_Job.kt")
        assertThat(generated).contains("tags = [1, 2, 3]")
    }
}
