# magicbind — design

**Status:** draft
**Date:** 2026-05-13
**Author:** Ben (with Claude)

## Problem

In a Hilt-using project, every interface-to-implementation binding requires a hand-written `@Module` with a `@Binds` method. Across a multi-module Android codebase this becomes tens to hundreds of near-identical files. The repetition has no informational value: the implementation already declares its supertype and its `@Inject` constructor; the binding module restates what the type system already knows.

`magicbind` is a KSP processor + thin Gradle plugin that generates these Hilt `@Binds` modules from two annotations:

- `@BindAs` — placed on the implementation, when the interface lives in a different module.
- `@BindWith` — placed on the interface, when the interface module owns the canonical implementation.

The library is opinionated and narrow: it only handles `@Binds`-style interface-to-impl bindings. It does not replace Hilt; it sits on top of Hilt and emits Hilt-compatible modules that Hilt's existing aggregator collects normally.

## Goals (v1)

- Generate one `@Module @InstallIn(component)` per annotation site, containing a single `@Binds` method.
- Carry through qualifier annotations (anything meta-annotated with `javax.inject.Qualifier`).
- Carry through Hilt's multibinding annotations (`@IntoSet`, `@IntoMap`, plus any annotation meta-annotated with `@MapKey`).
- Default `component` to `dagger.hilt.components.SingletonComponent`; accept any Hilt component via annotation parameter.
- Ship a Gradle plugin (id `io.magicbind`) that wires the KSP processor and annotations dependency into the consumer with one `plugins { }` line.
- Publish locally (`publishToMavenLocal`) for v1.

## Non-goals (v1)

- `@Provides` generation. Only `@Binds`.
- Anvil-style cross-module contribution merging. Hilt's own aggregator already covers this.
- Inference of `boundType` from supertypes. The user names the bound type explicitly.
- Inference of `component` from the impl's existing Hilt scope.
- Maven Central / JitPack distribution.
- Bind-to-multiple-supertypes (one annotation site = one binding).
- Custom Gradle plugin that applies Hilt or KSP for the user. We assume both are already applied.

## API

### `@BindAs`

```kotlin
package io.magicbind

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class BindAs(
    val boundType: KClass<*>,
    val component: KClass<*> = SingletonComponent::class,
)
```

Placed on a concrete class with an `@Inject` constructor. The class must be a subtype of `boundType`. Used when the interface lives in a different Gradle module from the implementation.

Example:

```kotlin
@BindAs(UserRepository::class)
class UserRepositoryImpl @Inject constructor(
    private val api: UserApi,
) : UserRepository { /* ... */ }
```

### `@BindWith`

```kotlin
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class BindWith(
    val implementation: KClass<*>,
    val component: KClass<*> = SingletonComponent::class,
)
```

Placed on an interface in the same module as (or upstream of) the implementation it points to. Used when the interface's module is the natural home for the binding — typical when a feature module exposes an interface and ships its canonical impl in the same artifact.

Example:

```kotlin
@BindWith(SessionManagerImpl::class)
interface SessionManager { /* ... */ }
```

### Component

`component` must be a Hilt component class (`SingletonComponent`, `ViewModelComponent`, etc.). The processor does not validate that the value is a Hilt component — it trusts the parameter and lets Hilt fail loudly if it isn't.

### Qualifiers

Any annotation on the **impl class** that is itself meta-annotated with `javax.inject.Qualifier` is forwarded onto the generated `@Binds` method. This rule is the same for `@BindAs` and `@BindWith` — qualifiers are scanned on the impl in both cases, since qualifiers semantically tag the binding output and belong with the implementation.

### Multibindings

`@dagger.multibindings.IntoSet`, `@dagger.multibindings.IntoMap`, and any annotation meta-annotated with `@dagger.MapKey` are forwarded onto the generated `@Binds` method. Users opt in by writing the standard Hilt/Dagger annotations alongside `@BindAs` / `@BindWith` — no new vocabulary.

## Architecture

### Modules

```
magicbind/
├── settings.gradle.kts
├── build.gradle.kts                  # root, plugin versions only
├── gradle.properties
├── gradle/libs.versions.toml
├── annotations/                      # Kotlin/JVM, pure annotations
├── compiler/                         # Kotlin/JVM, KSP SymbolProcessor
├── gradle-plugin/                    # Kotlin/JVM, thin Gradle plugin
└── sample/                           # Android library, end-to-end smoke
```

Group: `io.magicbind`. Initial version: `0.1.0-SNAPSHOT`. Primary branch: `main`.

### `annotations/`

Pure Kotlin/JVM. Depends on `dagger.hilt:hilt-core` only (for the `SingletonComponent` default). No Android dependencies — safe for JVM modules.

### `compiler/`

KSP `SymbolProcessor`. Depends on `com.google.devtools.ksp:symbol-processing-api` and `com.squareup:kotlinpoet-ksp`. Registers via `META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider`.

Processing flow per round:

1. Collect symbols annotated with `@BindAs` and `@BindWith`.
2. For each symbol, resolve `(impl, boundType, component)` triple. For `@BindAs` the host symbol is the impl; for `@BindWith` it is the bound type.
3. Validate (see Error handling).
4. Generate via KotlinPoet:

```kotlin
@dagger.Module
@dagger.hilt.InstallIn(<component>::class)
internal abstract class Magicbind_<FQN_with_underscores> {
    @dagger.Binds
    <forwarded qualifier + multibinding annotations>
    internal abstract fun bind(impl: <Impl>): <BoundType>
}
```

Generated class name: `Magicbind_` prefix followed by the impl's fully-qualified name with `.` replaced by `_`, then `_to_` and the bound type's simple name. Example: `Magicbind_com_example_UserRepoImpl_to_UserRepository`. This keeps names unique even when two annotation sites bind the same impl to different bound types.

Generated file location: same package as the impl. Both `@BindAs` (host=impl) and `@BindWith` (host=interface) generate into the impl's package. This is consistent across the two annotations and ensures the generated module sits next to the impl regardless of which annotation triggered it. Kotlin `internal` visibility is module-scoped, so any package within the consumer's Gradle module works; the impl's package is chosen for locality.

Generic supertypes are reconstructed from the impl's declared supertype list. If `boundType` has type parameters, the processor finds the matching parameterization the impl declares (e.g. `Repository<User>`) and emits that as the return type. If no matching parameterization exists, the processor errors.

All annotated symbols are fully processable in a single round; the processor does not defer.

### `gradle-plugin/`

Plugin id: `io.magicbind`. Apply behavior:

```kotlin
class MagicbindGradlePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.dependencies.add("implementation", "io.magicbind:annotations:$VERSION")
        target.dependencies.add("ksp", "io.magicbind:compiler:$VERSION")
        target.afterEvaluate {
            check(target.plugins.hasPlugin("com.google.devtools.ksp")) {
                "magicbind requires the KSP plugin to be applied"
            }
            check(
                target.plugins.hasPlugin("dagger.hilt.android.plugin") ||
                target.plugins.hasPlugin("com.google.dagger.hilt.android")
            ) { "magicbind requires the Hilt Android plugin to be applied" }
        }
    }
}
```

Consumer usage:

```kotlin
plugins {
    id("com.google.devtools.ksp")
    id("dagger.hilt.android.plugin")
    id("io.magicbind") version "0.1.0-SNAPSHOT"
}
```

The plugin does not apply KSP or Hilt itself, to avoid fighting users on plugin order and versions.

### `sample/`

Android library module. Exercises:

- `@BindAs` with `SingletonComponent`
- `@BindWith` with `SingletonComponent`
- `@BindAs` with `ViewModelComponent`
- Qualifier carry-through (`@Named` and a custom qualifier)
- `@IntoSet`
- `@IntoMap` + a custom `@MapKey`
- Generic supertype

The sample is built by `./gradlew build`, so end-to-end Hilt aggregation actually runs against real Hilt.

## Error handling

Every validation failure is reported via `KSPLogger.error(message, symbol)` so IDEs surface the error at the annotation site. The processor still runs to completion across the rest of the symbols.

| Condition | Message |
|---|---|
| `@BindAs` host is abstract / interface / object | `magicbind: @BindAs target must be a concrete class` |
| `@BindAs` host lacks an `@Inject` constructor | `magicbind: @BindAs target must have an @Inject constructor` |
| Impl is not a subtype of `boundType` | `magicbind: <Impl> does not implement <BoundType>` |
| Generic `boundType` with no matching parameterization on impl | `magicbind: <Impl> does not implement a parameterization of <BoundType>` |
| `boundType` is `Any` or a final class | `magicbind: cannot bind to <BoundType>` |
| Both `@BindAs` on X and `@BindWith` on Y declare the same `(impl, boundType)` pair in the same compilation | `magicbind: duplicate binding declared by @BindAs on X and @BindWith on Y` |
| `@BindWith.implementation` does not exist or is not a class | `magicbind: @BindWith implementation must be a concrete class` |

Cross-module duplicate detection is delegated to Hilt's own aggregator at the app level.

## Testing

### `compiler/src/test/`

`kotlin-compile-testing` (KSP variant). One test per behavior and one per error condition. Each test:

1. Feeds a Kotlin source snippet through the processor.
2. Asserts compile success or expected error.
3. On success, inspects the generated file contents (string match on the relevant lines, not the full file — keeps tests robust to harmless formatting changes).

### `sample/`

Built as part of the default `build` task. Acts as the integration test against real Hilt. If Hilt's aggregator complains about anything the processor generated, the sample build fails.

## Dev workflow

- `./gradlew :compiler:test` — fast inner loop.
- `./gradlew publishToMavenLocal` — push `annotations`, `compiler`, `gradle-plugin` to `~/.m2/repository`.
- `./gradlew :sample:assembleDebug` — end-to-end check.
- Consumers add `mavenLocal()` to `pluginManagement.repositories` and `dependencyResolutionManagement.repositories` to resolve the local snapshot.

## Open questions

None for v1. Future versions may consider: inference of `boundType` from a single supertype, bind-to-multiple-supertypes, Maven Central publication, and an Anvil-style `@ContributesBinding` alias.
