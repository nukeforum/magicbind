package io.magicbind.compiler

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import com.squareup.kotlinpoet.ksp.writeTo

internal class ModuleGenerator(private val codeGenerator: CodeGenerator) {

    fun generate(spec: BindingSpec) {
        val implName = spec.impl.toClassName()
        val boundTypeName = run {
            val boundDecl = spec.boundType.declaration as? KSClassDeclaration
            if (boundDecl != null && boundDecl.typeParameters.isNotEmpty()) {
                val match = spec.impl.superTypes
                    .map { it.resolve() }
                    .firstOrNull { it.declaration.qualifiedName == boundDecl.qualifiedName }
                match?.toTypeName() ?: spec.boundType.toTypeName()
            } else {
                spec.boundType.toTypeName()
            }
        }
        val boundSimpleName = (boundTypeName as? ClassName)?.simpleName
            ?: spec.boundType.declaration.simpleName.asString()

        val generatedName = "Magicbind_" +
            implName.canonicalName.replace('.', '_') +
            "_to_" + boundSimpleName

        val moduleAnnotation = ClassName("dagger", "Module")
        val installInAnnotation = ClassName("dagger.hilt", "InstallIn")
        val bindsAnnotation = ClassName("dagger", "Binds")
        val componentClass = spec.component.toTypeName()

        val bindFunction = FunSpec.builder("bind")
            .addModifiers(KModifier.INTERNAL, KModifier.ABSTRACT)
            .addAnnotation(bindsAnnotation)
            .also { builder ->
                spec.qualifiers.forEach { builder.addAnnotation(it.toAnnotationSpec()) }
                spec.multibindingAnnotations.forEach { builder.addAnnotation(it.toAnnotationSpec()) }
                spec.syntheticMultibindingAnnotations.forEach {
                    builder.addAnnotation(AnnotationSpec.builder(it).build())
                }
            }
            .addParameter(ParameterSpec.builder("instance", implName).build())
            .returns(boundTypeName)
            .build()

        val moduleType = TypeSpec.classBuilder(generatedName)
            .addModifiers(KModifier.INTERNAL, KModifier.ABSTRACT)
            .addAnnotation(moduleAnnotation)
            .addAnnotation(
                AnnotationSpec.builder(installInAnnotation)
                    .addMember("%T::class", componentClass)
                    .build()
            )
            .addFunction(bindFunction)
            .build()

        val packageName = implName.packageName
        FileSpec.builder(packageName, generatedName)
            .addType(moduleType)
            .build()
            .writeTo(
                codeGenerator,
                Dependencies(
                    aggregating = false,
                    requireNotNull(spec.originatingSymbol.containingFile) {
                        "magicbind: ${spec.originatingSymbol.qualifiedName?.asString()} has no containing source file; " +
                            "magicbind cannot generate for symbols from precompiled dependencies"
                    },
                ),
            )
    }
}

private fun KSAnnotation.toAnnotationSpec(): AnnotationSpec {
    val annotationClass = (annotationType.resolve().declaration as KSClassDeclaration).toClassName()
    val builder = AnnotationSpec.builder(annotationClass)
    val nonDefaultArgs = arguments.filter { arg ->
        val name = arg.name?.asString() ?: return@filter false
        name != "value" || arguments.size > 1
    }
    if (nonDefaultArgs.isEmpty()) {
        // Single positional value argument — emit without name
        arguments.firstOrNull()?.let { arg ->
            val value = arg.value
            when (value) {
                is String -> builder.addMember("%S", value)
                else -> builder.addMember("%L", value.toString())
            }
        }
    } else {
        arguments.forEach { arg ->
            val name = arg.name?.asString() ?: return@forEach
            val value = arg.value
            when (value) {
                is String -> builder.addMember("%N = %S", name, value)
                else -> builder.addMember("%N = %L", name, value.toString())
            }
        }
    }
    return builder.build()
}
