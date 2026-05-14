package wizardry.magicbind

import dagger.hilt.components.SingletonComponent
import kotlin.reflect.KClass

/**
 * Generates a Hilt @Binds module on the annotated implementation.
 *
 * Use when the bound interface lives in a different Gradle module from the implementation.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
public annotation class BindAs(
    val boundType: KClass<*>,
    val component: KClass<*> = SingletonComponent::class,
)
