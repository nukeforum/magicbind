package wizardry.magicbind.compiler

import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.getClassDeclarationByName
import com.google.devtools.ksp.getConstructors
import com.google.devtools.ksp.isAbstract
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.ClassName

internal class BindingResolver(
    private val resolver: Resolver,
    private val logger: KSPLogger,
) {

    fun resolveBindAs(impl: KSClassDeclaration): BindingSpec? {
        val annotation = impl.annotations.firstOrNull {
            it.shortName.asString() == "BindAs" &&
                it.annotationType.resolve().declaration.qualifiedName?.asString() == "wizardry.magicbind.BindAs"
        } ?: return null

        if (impl.classKind != ClassKind.CLASS || impl.isAbstract()) {
            logger.error("magicbind: @BindAs target must be a concrete class", impl)
            return null
        }

        if (!impl.hasInjectConstructor()) {
            logger.error("magicbind: @BindAs target must have an @Inject constructor", impl)
            return null
        }

        val boundType = annotation.argumentValue("boundType") as? KSType
            ?: run {
                logger.error("magicbind: @BindAs.boundType could not be resolved", impl)
                return null
            }
        val component = (annotation.argumentValue("component") as? KSType)
            ?: resolver.singletonComponentType()

        if (boundType.isUnbindable()) {
            logger.error("magicbind: cannot bind to ${boundType.declaration.simpleName.asString()}", impl)
            return null
        }
        if (!impl.isSubtypeOfErased(boundType)) {
            logger.error(
                "magicbind: ${impl.qualifiedName?.asString()} does not implement " +
                    "${boundType.declaration.qualifiedName?.asString()}",
                impl,
            )
            return null
        }

        return BindingSpec(
            impl = impl,
            boundType = boundType,
            component = component,
            qualifiers = impl.findQualifiers(),
            multibindingAnnotations = impl.findMultibindingAnnotations(),
            syntheticMultibindingAnnotations = impl.findSyntheticMultibindingAnnotations(),
            originatingSymbol = impl,
        )
    }

    fun resolveBindWith(interfaceDecl: KSClassDeclaration): BindingSpec? {
        val annotation = interfaceDecl.annotations.firstOrNull {
            it.shortName.asString() == "BindWith" &&
                it.annotationType.resolve().declaration.qualifiedName?.asString() == "wizardry.magicbind.BindWith"
        } ?: return null

        if (interfaceDecl.classKind != ClassKind.INTERFACE && !interfaceDecl.isAbstract()) {
            logger.error("magicbind: @BindWith target must be an interface or abstract class", interfaceDecl)
            return null
        }

        val implType = annotation.argumentValue("implementation") as? KSType
            ?: run {
                logger.error("magicbind: @BindWith.implementation could not be resolved", interfaceDecl)
                return null
            }
        val implDecl = implType.declaration as? KSClassDeclaration
            ?: run {
                logger.error("magicbind: @BindWith implementation must be a concrete class", interfaceDecl)
                return null
            }
        if (implDecl.classKind != ClassKind.CLASS || implDecl.isAbstract()) {
            logger.error("magicbind: @BindWith implementation must be a concrete class", interfaceDecl)
            return null
        }

        if (!implDecl.hasInjectConstructor()) {
            logger.error("magicbind: @BindWith implementation must have an @Inject constructor", interfaceDecl)
            return null
        }

        val boundType = interfaceDecl.asStarProjectedType()
        if (!implDecl.isSubtypeOfErased(boundType)) {
            logger.error(
                "magicbind: ${implDecl.qualifiedName?.asString()} does not implement " +
                    "${interfaceDecl.qualifiedName?.asString()}",
                interfaceDecl,
            )
            return null
        }

        val component = (annotation.argumentValue("component") as? KSType)
            ?: resolver.singletonComponentType()

        return BindingSpec(
            impl = implDecl,
            boundType = boundType,
            component = component,
            qualifiers = implDecl.findQualifiers(),
            multibindingAnnotations = implDecl.findMultibindingAnnotations(),
            syntheticMultibindingAnnotations = implDecl.findSyntheticMultibindingAnnotations(),
            originatingSymbol = interfaceDecl,
        )
    }

    private fun KSAnnotation.argumentValue(name: String): Any? =
        arguments.firstOrNull { it.name?.asString() == name }?.value

    private fun Resolver.singletonComponentType(): KSType =
        getClassDeclarationByName("dagger.hilt.components.SingletonComponent")
            ?.asStarProjectedType()
            ?: error(
                "magicbind: dagger.hilt.components.SingletonComponent not found on classpath; " +
                    "ensure hilt-core is a dependency",
            )

    private fun KSClassDeclaration.findQualifiers(): List<KSAnnotation> =
        annotations.filter { ann ->
            ann.annotationType.resolve().declaration.annotations.any { meta ->
                meta.annotationType.resolve().declaration.qualifiedName?.asString() == "javax.inject.Qualifier"
            }
        }.toList()

    /** Translates [@BindIntoSet][wizardry.magicbind.BindIntoSet] / [@BindIntoMap][wizardry.magicbind.BindIntoMap]
     * (which are source-only and safe to place on classes) into the corresponding Dagger
     * [ClassName]s to be emitted on the generated `@Binds` method. */
    private fun KSClassDeclaration.findSyntheticMultibindingAnnotations(): List<ClassName> =
        buildList {
            if (hasAnnotation("wizardry.magicbind.BindIntoSet")) {
                add(ClassName("dagger.multibindings", "IntoSet"))
            }
            if (hasAnnotation("wizardry.magicbind.BindIntoMap")) {
                add(ClassName("dagger.multibindings", "IntoMap"))
            }
        }

    private fun KSClassDeclaration.hasAnnotation(fqName: String): Boolean =
        annotations.any {
            it.annotationType.resolve().declaration.qualifiedName?.asString() == fqName
        }

    private fun KSClassDeclaration.findMultibindingAnnotations(): List<KSAnnotation> =
        annotations.filter { ann ->
            val fqName = ann.annotationType.resolve().declaration.qualifiedName?.asString()
            when (fqName) {
                "dagger.multibindings.IntoSet", "dagger.multibindings.IntoMap" -> true
                else -> ann.annotationType.resolve().declaration.annotations.any { meta ->
                    meta.annotationType.resolve().declaration.qualifiedName?.asString() == "dagger.MapKey"
                }
            }
        }.toList()

    private fun KSClassDeclaration.hasInjectConstructor(): Boolean =
        getConstructors().any { ctor ->
            ctor.annotations.any { it.shortName.asString() == "Inject" }
        }

    private fun KSClassDeclaration.isSubtypeOfErased(other: KSType): Boolean {
        val otherFq = other.declaration.qualifiedName?.asString() ?: return false
        if (qualifiedName?.asString() == otherFq) return true
        return getAllSuperTypes().any { it.declaration.qualifiedName?.asString() == otherFq }
    }

    private fun KSType.isUnbindable(): Boolean {
        val decl = declaration as? KSClassDeclaration ?: return true
        if (decl.qualifiedName?.asString() == "kotlin.Any") return true
        if (decl.classKind == ClassKind.CLASS && !decl.isOpen() && !decl.isAbstract()) return true
        return false
    }

    private fun KSClassDeclaration.isOpen(): Boolean =
        Modifier.OPEN in modifiers ||
            Modifier.ABSTRACT in modifiers ||
            Modifier.SEALED in modifiers
}
