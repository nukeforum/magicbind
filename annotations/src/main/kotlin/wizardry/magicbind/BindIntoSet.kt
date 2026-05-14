package wizardry.magicbind

/**
 * Marks the annotated implementation for inclusion in a Dagger [dagger.multibindings.IntoSet]
 * multibinding.
 *
 * Apply alongside [@BindAs][BindAs] or [@BindWith][BindWith]. The generated [@Binds][dagger.Binds]
 * method will carry the [@IntoSet][dagger.multibindings.IntoSet] annotation.
 *
 * Use this instead of placing `@IntoSet` directly on the class; `@IntoSet` is declared
 * `@Target(METHOD)` and placing it on a class causes Hilt's aggregating processor to crash.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
public annotation class BindIntoSet
