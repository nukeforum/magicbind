package wizardry.magicbind.sample

import wizardry.magicbind.BindAs
import javax.inject.Inject

interface Repository<T> {
    fun load(): T
}

class Account

@BindAs(Repository::class)
class AccountRepository @Inject constructor() : Repository<Account> {
    override fun load() = Account()
}
