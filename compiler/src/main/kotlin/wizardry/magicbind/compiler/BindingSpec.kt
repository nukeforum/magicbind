package wizardry.magicbind.compiler

import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.squareup.kotlinpoet.ClassName

internal data class BindingSpec(
    val impl: KSClassDeclaration,
    val boundType: KSType,
    val component: KSType,
    val qualifiers: List<KSAnnotation>,
    val multibindingAnnotations: List<KSAnnotation>,
    /** Dagger multibinding annotations synthesized from magicbind-specific source-only
     * annotations (e.g. [@BindIntoSet][wizardry.magicbind.BindIntoSet]) that are safe to place on
     * class declarations without triggering Hilt's aggregating processor. */
    val syntheticMultibindingAnnotations: List<ClassName> = emptyList(),
    val originatingSymbol: KSClassDeclaration,
)
