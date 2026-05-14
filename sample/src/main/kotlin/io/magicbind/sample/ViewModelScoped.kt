package io.magicbind.sample

import dagger.hilt.android.components.ViewModelComponent
import io.magicbind.BindAs
import javax.inject.Inject

interface DraftStore {
    fun load(): String
}

@BindAs(DraftStore::class, component = ViewModelComponent::class)
class InMemoryDraftStore @Inject constructor() : DraftStore {
    override fun load() = "(no draft)"
}
