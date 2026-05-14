package wizardry.magicbind

import dagger.hilt.components.SingletonComponent
import kotlin.reflect.KClass

/**
 * Generates a Hilt @Binds module on the annotated interface, binding it to [implementation].
 *
 * Use when the interface module owns the canonical implementation.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
public annotation class BindWith(
    val implementation: KClass<*>,
    val component: KClass<*> = SingletonComponent::class,
)
