# magicbind

Generate Hilt `@Binds` modules from annotations. No boilerplate, no Anvil-style aggregation gymnastics — just KSP and Hilt's existing aggregator.

## Status

`0.1.0-SNAPSHOT` — local Maven only.

## Setup

Add `mavenLocal()` to `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }
}
```

In your Android module:

```kotlin
plugins {
    id("com.google.devtools.ksp")
    id("dagger.hilt.android.plugin")
    id("io.magicbind") version "0.1.0-SNAPSHOT"
}
```

## Usage

### Bind an implementation to an interface in another module

```kotlin
@BindAs(UserRepository::class)
class UserRepositoryImpl @Inject constructor(...) : UserRepository
```

magicbind generates a `@Module @InstallIn(SingletonComponent::class)` with a `@Binds` method.

### Bind an interface to its canonical implementation

```kotlin
@BindWith(SessionManagerImpl::class)
interface SessionManager

class SessionManagerImpl @Inject constructor(...) : SessionManager
```

Use this when the interface and its implementation live in the same Gradle module.

### Pick a component

```kotlin
@BindAs(VmRepo::class, component = ViewModelComponent::class)
class VmRepoImpl @Inject constructor(...) : VmRepo
```

Default is `SingletonComponent`.

### Qualifiers

```kotlin
@BindAs(ApiClient::class)
@Named("internal")
class InternalApiClient @Inject constructor(...) : ApiClient
```

Any annotation meta-annotated with `@javax.inject.Qualifier` is forwarded onto the generated `@Binds` method.

### Multibindings

Use `@BindIntoSet` and `@BindIntoMap` (provided by magicbind) instead of Dagger's `@IntoSet`/`@IntoMap`. Dagger's annotations are `@Target(METHOD)`-only and crash Hilt's aggregating processor when placed on a class. magicbind's `@BindIntoSet`/`@BindIntoMap` are class-targeted and get translated into the proper Dagger annotations on the generated method.

```kotlin
@BindAs(Plugin::class)
@BindIntoSet
class LoggingPlugin @Inject constructor() : Plugin

@MapKey
annotation class PluginKey(val value: String)

@BindAs(Plugin::class)
@BindIntoMap
@PluginKey("auth")
class AuthPlugin @Inject constructor() : Plugin
```

### Generic supertypes

```kotlin
interface Repository<T> { fun load(): T }

@BindAs(Repository::class)
class AccountRepository @Inject constructor() : Repository<Account>
```

The generated `@Binds` return type preserves the parameterization: `fun bind(instance: AccountRepository): Repository<Account>`.

## What it generates

For each `@BindAs` or `@BindWith` site, one file is generated in the implementation's package, shaped like:

```kotlin
@Module
@InstallIn(SingletonComponent::class)
internal abstract class Magicbind_com_example_UserRepositoryImpl_to_UserRepository {
    @Binds
    internal abstract fun bind(instance: UserRepositoryImpl): UserRepository
}
```

Hilt's aggregator picks these up automatically. No app-level wiring required.

## Errors

magicbind reports validation errors via KSP at the annotation site:

- `@BindAs target must be a concrete class` — applied to an interface, abstract class, or object.
- `@BindAs target must have an @Inject constructor` — missing `@Inject` on the primary constructor.
- `<Impl> does not implement <BoundType>` — impl doesn't extend the bound type.
- `cannot bind to <Type>` — bound type is `Any` or a final concrete class.
- `@BindWith implementation must be a concrete class` — bound to an interface or abstract class.
- `@BindWith implementation must have an @Inject constructor` — the named implementation is missing `@Inject`.
- `duplicate binding declared by <X> and <Y>` — same (impl, boundType) pair from both `@BindAs` and `@BindWith`.

## Not in v1

- `@Provides` generation. magicbind only does `@Binds`.
- Inference of `boundType` from supertypes. Name it explicitly.
- Inference of `component` from existing Hilt scopes on the impl. Default is `SingletonComponent`; override via `component =`.
- Maven Central publication.
- Bind-to-multiple-supertypes (one annotation = one binding).
- Anvil-style cross-module merging. Hilt aggregates per-module modules itself.

## Building

```sh
./gradlew :compiler:test                    # processor unit tests
./gradlew publishToMavenLocal               # publish to ~/.m2
./gradlew :sample:assembleDebug             # end-to-end smoke test
./gradlew :sample:lintDebug                 # Android lint on the sample
```

## Modules

- `annotations/` — public annotations (`@BindAs`, `@BindWith`, `@BindIntoSet`, `@BindIntoMap`).
- `compiler/` — KSP `SymbolProcessor`.
- `gradle-plugin/` — thin Gradle plugin (`id("io.magicbind")`) that wires the above into a consumer.
- `sample/` — Android library that exercises every feature.

## License

TBD.
