package wizardry.magicbind.sample

import wizardry.magicbind.BindWith
import javax.inject.Inject

@BindWith(SessionManagerImpl::class)
interface SessionManager {
    fun currentSession(): String
}

class SessionManagerImpl @Inject constructor() : SessionManager {
    override fun currentSession(): String = "anonymous"
}
