package wizardry.magicbind.compiler

import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.SourceFile
import com.tschuchort.compiletesting.configureKsp
import com.tschuchort.compiletesting.sourcesGeneratedBySymbolProcessor
import org.intellij.lang.annotations.Language
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import java.io.File

@OptIn(ExperimentalCompilerApi::class)
internal data class CompileResult(
    val exitCode: KotlinCompilation.ExitCode,
    val messages: String,
    val generatedFiles: List<File>,
) {
    fun generatedFile(simpleName: String): File =
        generatedFiles.firstOrNull { it.name == simpleName }
            ?: error("No generated file named $simpleName. Found: ${generatedFiles.map { it.name }}")

    fun generatedText(simpleName: String): String = generatedFile(simpleName).readText()
}

@OptIn(ExperimentalCompilerApi::class)
internal fun compile(@Language("kotlin") source: String, fileName: String = "Source.kt"): CompileResult {
    val compilation = KotlinCompilation().apply {
        sources = listOf(SourceFile.kotlin(fileName, source))
        inheritClassPath = true
        messageOutputStream = System.out
        verbose = false
    }
    compilation.configureKsp(useKsp2 = true) {
        symbolProcessorProviders.add(MagicbindProcessorProvider())
    }
    val result = compilation.compile()
    val generated = result.sourcesGeneratedBySymbolProcessor
        .filter { it.extension == "kt" }
        .toList()
    return CompileResult(result.exitCode, result.messages, generated)
}
