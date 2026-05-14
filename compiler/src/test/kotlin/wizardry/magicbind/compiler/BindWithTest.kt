package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class BindWithTest {

    @Test
    fun `BindWith on interface generates module in impl package`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindWith
            import javax.inject.Inject

            @BindWith(SessionImpl::class)
            interface Session

            class SessionImpl @Inject constructor() : Session
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_SessionImpl_to_Session.kt")
        assertThat(generated).contains("package com.example")
        assertThat(generated).contains("internal abstract class Magicbind_com_example_SessionImpl_to_Session")
        assertThat(generated).contains("internal abstract fun bind(instance: SessionImpl): Session")
    }
}
