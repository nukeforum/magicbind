package wizardry.magicbind.sample

import wizardry.magicbind.BindAs
import javax.inject.Inject
import javax.inject.Qualifier

@Qualifier
annotation class Internal

@Qualifier
annotation class External

interface ApiClient

@BindAs(ApiClient::class)
@Internal
class InternalApiClient @Inject constructor() : ApiClient

@BindAs(ApiClient::class)
@External
class ExternalApiClient @Inject constructor() : ApiClient
