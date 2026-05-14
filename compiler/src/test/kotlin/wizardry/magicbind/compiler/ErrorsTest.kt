package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class ErrorsTest {

    @Test
    fun `BindAs on interface is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindAs
            interface Repo
            @BindAs(Repo::class)
            interface RepoImpl : Repo
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("magicbind: @BindAs target must be a concrete class")
    }

    @Test
    fun `BindAs on class without Inject constructor is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindAs
            interface Repo
            @BindAs(Repo::class)
            class RepoImpl : Repo
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("magicbind: @BindAs target must have an @Inject constructor")
    }

    @Test
    fun `BindAs impl that does not implement boundType is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            interface Repo
            @BindAs(Repo::class)
            class RepoImpl @Inject constructor()
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("does not implement")
    }

    @Test
    fun `BindAs targeting a final class is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            class ConcreteTarget
            @BindAs(ConcreteTarget::class)
            class TargetImpl @Inject constructor() : ConcreteTarget()
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("cannot bind to")
    }

    @Test
    fun `BindAs targeting Any is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            @BindAs(Any::class)
            class WeirdImpl @Inject constructor()
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("cannot bind to")
    }

    @Test
    fun `BindWith pointing at a non-class is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindWith
            interface NotImpl
            @BindWith(NotImpl::class)
            interface Iface
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("magicbind: @BindWith implementation must be a concrete class")
    }

    @Test
    fun `duplicate BindAs and BindWith for same impl-and-boundType pair is an error`() {
        val result = compile(
            """
            package com.example
            import wizardry.magicbind.BindAs
            import wizardry.magicbind.BindWith
            import javax.inject.Inject
            @BindWith(RepoImpl::class)
            interface Repo
            @BindAs(Repo::class)
            class RepoImpl @Inject constructor() : Repo
            """.trimIndent()
        )
        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.COMPILATION_ERROR)
        assertThat(result.messages).contains("duplicate binding declared by")
    }
}
