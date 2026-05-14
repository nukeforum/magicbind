package wizardry.magicbind

/**
 * Marks the annotated implementation for inclusion in a Dagger [dagger.multibindings.IntoMap]
 * multibinding.
 *
 * Apply alongside [@BindAs][BindAs] or [@BindWith][BindWith]. The generated [@Binds][dagger.Binds]
 * method will carry the [@IntoMap][dagger.multibindings.IntoMap] annotation.
 *
 * Use this instead of placing `@IntoMap` directly on the class; `@IntoMap` is declared
 * `@Target(METHOD)` and placing it on a class causes Hilt's aggregating processor to crash.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
public annotation class BindIntoMap
