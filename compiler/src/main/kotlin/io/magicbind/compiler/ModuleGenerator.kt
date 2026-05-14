package io.magicbind.compiler

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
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
        val boundTypeName = spec.boundType.toTypeName()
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
                Dependencies(aggregating = false, spec.originatingSymbol.containingFile!!),
            )
    }
}
