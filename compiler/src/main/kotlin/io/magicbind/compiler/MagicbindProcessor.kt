package io.magicbind.compiler

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration

internal class MagicbindProcessor(
    codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    private val generator = ModuleGenerator(codeGenerator)

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val bindingResolver = BindingResolver(resolver, logger)

        val bindAsSymbols = resolver.getSymbolsWithAnnotation("io.magicbind.BindAs")
            .filterIsInstance<KSClassDeclaration>()
            .toList()

        for (impl in bindAsSymbols) {
            val spec = bindingResolver.resolveBindAs(impl) ?: continue
            generator.generate(spec)
        }

        val bindWithSymbols = resolver.getSymbolsWithAnnotation("io.magicbind.BindWith")
            .filterIsInstance<KSClassDeclaration>()
            .toList()

        for (iface in bindWithSymbols) {
            val spec = bindingResolver.resolveBindWith(iface) ?: continue
            generator.generate(spec)
        }

        return emptyList()
    }
}
