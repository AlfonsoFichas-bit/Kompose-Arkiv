package com.example.komposearkiv.api

/**
 * EA-compatible Collection wrapper (`docs/05-com-api.md`).
 * Supports `Count`, `GetAt(index)`, `AddNew(name, type)`, `Delete(index)`, and `Refresh()`.
 */
class EaCollection<T>(
    private val loader: () -> List<T>,
    private val creator: (name: String, type: String) -> T,
    private val deleter: (T) -> Boolean,
) : Iterable<T> {
    private var items: MutableList<T> = loader().toMutableList()

    val count: Int get() = items.size

    fun getAt(index: Int): T? = items.getOrNull(index)

    fun addNew(name: String, type: String): T {
        val created = creator(name, type)
        items.add(created)
        return created
    }

    fun delete(index: Int): Boolean {
        val target = items.getOrNull(index) ?: return false
        val ok = deleter(target)
        if (ok) {
            items.removeAt(index)
        }
        return ok
    }

    fun refresh() {
        items = loader().toMutableList()
    }

    override fun iterator(): Iterator<T> = items.toList().iterator()
}
