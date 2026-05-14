package io.magicbind.compiler

import com.google.devtools.ksp.getClassDeclarationByName
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Modifier

internal class BindingResolver(
    private val resolver: Resolver,
    private val logger: KSPLogger,
) {

    fun resolveBindAs(impl: KSClassDeclaration): BindingSpec? {
        val annotation = impl.annotations.firstOrNull {
            it.shortName.asString() == "BindAs" &&
                it.annotationType.resolve().declaration.qualifiedName?.asString() == "io.magicbind.BindAs"
        } ?: return null

        if (impl.classKind != ClassKind.CLASS || Modifier.ABSTRACT in impl.modifiers) {
            logger.error("magicbind: @BindAs target must be a concrete class", impl)
            return null
        }

        val boundType = annotation.argumentValue("boundType") as? KSType
            ?: run {
                logger.error("magicbind: @BindAs.boundType could not be resolved", impl)
                return null
            }
        val component = (annotation.argumentValue("component") as? KSType)
            ?: resolver.singletonComponentType()

        return BindingSpec(
            impl = impl,
            boundType = boundType,
            component = component,
            qualifiers = emptyList(),
            multibindingAnnotations = emptyList(),
            originatingSymbol = impl,
        )
    }

    private fun KSAnnotation.argumentValue(name: String): Any? =
        arguments.firstOrNull { it.name?.asString() == name }?.value

    private fun Resolver.singletonComponentType(): KSType =
        getClassDeclarationByName("dagger.hilt.components.SingletonComponent")!!.asStarProjectedType()
}
