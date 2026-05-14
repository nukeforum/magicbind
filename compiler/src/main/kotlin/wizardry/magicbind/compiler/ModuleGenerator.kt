package wizardry.magicbind.compiler

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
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
            val (fmt, args) = annotationMemberFormatAndArgs(arg.value)
            builder.addMember(fmt, *args)
        }
    } else {
        arguments.forEach { arg ->
            val name = arg.name?.asString() ?: return@forEach
            val (fmt, args) = annotationMemberFormatAndArgs(arg.value)
            builder.addMember("%N = $fmt", name, *args)
        }
    }
    return builder.build()
}

private fun annotationMemberFormatAndArgs(value: Any?): Pair<String, Array<Any>> {
    return when (value) {
        is String -> "%S" to arrayOf(value)
        is KSType -> "%T::class" to arrayOf(value.toTypeName())
        is KSClassDeclaration -> {
            // Enum entry: its parentDeclaration is the enum class.
            val parent = value.parentDeclaration as? KSClassDeclaration
            if (parent != null && parent.classKind == ClassKind.ENUM_CLASS) {
                "%T.%N" to arrayOf(parent.toClassName(), value.simpleName.asString())
            } else {
                "%L" to arrayOf(value.toString())
            }
        }
        is List<*> -> {
            val parts = value.map { annotationMemberFormatAndArgs(it) }
            val joinedFormat = parts.joinToString(prefix = "[", separator = ", ", postfix = "]") { it.first }
            val joinedArgs = parts.flatMap { it.second.toList() }.toTypedArray()
            joinedFormat to joinedArgs
        }
        is KSAnnotation -> "%L" to arrayOf(value.toString())
        is Boolean, is Int, is Long, is Short, is Byte, is Char, is Double, is Float ->
            "%L" to arrayOf(value as Any)
        null -> "null" to arrayOf()
        else -> "%L" to arrayOf(value.toString())
    }
}
