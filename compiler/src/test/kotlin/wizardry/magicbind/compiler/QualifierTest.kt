package wizardry.magicbind.compiler

import com.google.common.truth.Truth.assertThat
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class)
class QualifierTest {

    @Test
    fun `Named qualifier on impl is forwarded to Binds method`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            import javax.inject.Named

            interface ApiClient

            @BindAs(ApiClient::class)
            @Named("internal")
            class InternalApiClient @Inject constructor() : ApiClient
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_InternalApiClient_to_ApiClient.kt")
        assertThat(generated).contains("@Named(\"internal\")")
    }

    @Test
    fun `Custom Qualifier annotation on impl is forwarded to Binds method`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindAs
            import javax.inject.Inject
            import javax.inject.Qualifier

            @Qualifier
            annotation class Internal

            interface ApiClient

            @BindAs(ApiClient::class)
            @Internal
            class InternalApiClient @Inject constructor() : ApiClient
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_InternalApiClient_to_ApiClient.kt")
        assertThat(generated).contains("@Internal")
    }

    @Test
    fun `BindWith with Named qualifier on impl is forwarded to Binds method`() {
        val result = compile(
            """
            package com.example

            import wizardry.magicbind.BindWith
            import javax.inject.Inject
            import javax.inject.Named

            @BindWith(StorageImpl::class)
            interface Storage

            @Named("local")
            class StorageImpl @Inject constructor() : Storage
            """.trimIndent()
        )

        assertThat(result.exitCode).isEqualTo(KotlinCompilation.ExitCode.OK)
        val generated = result.generatedText("Magicbind_com_example_StorageImpl_to_Storage.kt")
        assertThat(generated).contains("@Named(\"local\")")
    }
}
