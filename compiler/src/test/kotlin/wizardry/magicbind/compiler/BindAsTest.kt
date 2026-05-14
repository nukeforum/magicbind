package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class BindAsTest {

    @Test
    fun `BindAs on concrete impl generates Hilt module with default SingletonComponent`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindAs
            import javax.inject.Inject

            interface Repo

            @BindAs(Repo::class)
            class RepoImpl @Inject constructor() : Repo
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)

        val generated = result.generatedText("Magicbind_com_example_RepoImpl_to_Repo.kt")
        assertThat(generated).contains("package com.example")
        assertThat(generated).contains("@Module")
        assertThat(generated).contains("@InstallIn(SingletonComponent::class)")
        assertThat(generated).contains("internal abstract class Magicbind_com_example_RepoImpl_to_Repo")
        assertThat(generated).contains("@Binds")
        assertThat(generated).contains("internal abstract fun bind(instance: RepoImpl): Repo")
    }

    @Test
    fun `BindAs honors explicit component parameter`() {
        val result = compile(
            """
            package com.example

            import dagger.Subcomponent
            import wizardry.magicbind.BindAs
            import javax.inject.Inject

            interface VmRepo

            @BindAs(VmRepo::class, component = Subcomponent::class)
            class VmRepoImpl @Inject constructor() : VmRepo
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_VmRepoImpl_to_VmRepo.kt")
        assertThat(generated).contains("@InstallIn(Subcomponent::class)")
    }
}
