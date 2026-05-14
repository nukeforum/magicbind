package wizardry.magicbind.compiler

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
        val specs = mutableListOf<BindingSpec>()

        resolver.getSymbolsWithAnnotation("wizardry.magicbind.BindAs")
            .filterIsInstance<KSClassDeclaration>()
            .forEach { impl -> bindingResolver.resolveBindAs(impl)?.let(specs::add) }

        resolver.getSymbolsWithAnnotation("wizardry.magicbind.BindWith")
            .filterIsInstance<KSClassDeclaration>()
            .forEach { iface -> bindingResolver.resolveBindWith(iface)?.let(specs::add) }

        val seen = mutableMapOf<Pair<String, String>, BindingSpec>()
        for (spec in specs) {
            val implFq = spec.impl.qualifiedName?.asString()
            val boundFq = spec.boundType.declaration.qualifiedName?.asString()
            if (implFq == null || boundFq == null) {
                logger.error(
                    "magicbind: cannot determine qualified name for binding; this is likely a local " +
                        "or anonymous class, which is not supported",
                    spec.originatingSymbol,
                )
                continue
            }
            val key = implFq to boundFq
            val existing = seen[key]
            if (existing != null) {
                logger.error(
                    "magicbind: duplicate binding declared by " +
                        "${existing.originatingSymbol.qualifiedName?.asString()} and " +
                        "${spec.originatingSymbol.qualifiedName?.asString()}",
                    spec.originatingSymbol,
                )
                continue
            }
            seen[key] = spec
            generator.generate(spec)
        }

        return emptyList()
    }
}
