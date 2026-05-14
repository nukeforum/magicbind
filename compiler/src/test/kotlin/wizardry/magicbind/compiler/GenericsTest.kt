package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class GenericsTest {

    @Test
    fun `parameterized supertype is preserved in generated Binds return type`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindAs
            import javax.inject.Inject

            interface Repository<T>

            class User

            @BindAs(Repository::class)
            class UserRepo @Inject constructor() : Repository<User>
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_UserRepo_to_Repository.kt")
        assertThat(generated).contains("fun bind(instance: UserRepo): Repository<User>")
    }
}
