package wizardry.magicbind.sample

import wizardry.magicbind.BindAs
import javax.inject.Inject

interface UserRepository {
    fun findUser(id: String): String
}

@BindAs(UserRepository::class)
class UserRepositoryImpl @Inject constructor() : UserRepository {
    override fun findUser(id: String): String = "user-$id"
}
