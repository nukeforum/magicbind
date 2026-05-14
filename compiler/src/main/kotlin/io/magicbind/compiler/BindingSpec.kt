package io.magicbind.compiler

import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType

internal data class BindingSpec(
    val impl: KSClassDeclaration,
    val boundType: KSType,
    val component: KSType,
    val qualifiers: List<KSAnnotation>,
    val multibindingAnnotations: List<KSAnnotation>,
    val originatingSymbol: KSClassDeclaration,
)
