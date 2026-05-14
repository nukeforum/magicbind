package wizardry.magicbind.sample

import dagger.MapKey
import wizardry.magicbind.BindAs
import wizardry.magicbind.BindIntoMap
import wizardry.magicbind.BindIntoSet
import javax.inject.Inject

interface Plugin {
    fun name(): String
}

@BindAs(Plugin::class)
@BindIntoSet
class LoggingPlugin @Inject constructor() : Plugin {
    override fun name() = "logging"
}

@BindAs(Plugin::class)
@BindIntoSet
class MetricsPlugin @Inject constructor() : Plugin {
    override fun name() = "metrics"
}

@MapKey
annotation class PluginKey(val value: String)

@BindAs(Plugin::class)
@BindIntoMap
@PluginKey("auth")
class AuthPlugin @Inject constructor() : Plugin {
    override fun name() = "auth"
}
