package dev.jvqtil.neva.data

import java.util.UUID
import kotlinx.coroutines.flow.Flow

class NevaRepository(
    private val dao: EntryDao,
) {

    fun observeEntries(): Flow<List<EntryModel>> =
        dao.observeAll()

    suspend fun addEntry(
        title: String,
        isTask: Boolean,
        notifyAt: Long?,
    ): EntryModel? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return null

        val now = System.currentTimeMillis()

        val entry = EntryModel(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            isTask = isTask,
            isCompleted = false,
            sortOrder = now,
            createdAt = now,
            updatedAt = now,
            notifyAt = notifyAt.takeIf { isTask },
        )

        dao.insert(entry)
        return entry
    }

    suspend fun updateEntry(
        entry: EntryModel,
        title: String,
        isTask: Boolean,
        isCompleted: Boolean,
        notifyAt: Long?,
    ): EntryModel? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return null

        val now = System.currentTimeMillis()
        val completed = isTask && entry.isTask && isCompleted

        val completedAt = when {
            !completed -> null
            entry.isCompleted -> entry.completedAt ?: now
            else -> now
        }

        val updatedEntry = entry.copy(
            title = cleanTitle,
            isTask = isTask,
            isCompleted = completed,
            completedAt = completedAt,
            notifyAt = notifyAt.takeIf { isTask },
            updatedAt = now,
        )

        val updated = dao.update(
            id = entry.id,
            title = cleanTitle,
            isTask = isTask,
            isCompleted = completed,
            notifyAt = updatedEntry.notifyAt,
            completedAt = completedAt,
            now = now,
        )

        return updatedEntry.takeIf { updated > 0 }
    }

    suspend fun completeEntry(entry: EntryModel) {
        if (!entry.isTask) return

        val now = System.currentTimeMillis()
        val completed = !entry.isCompleted

        dao.setCompleted(
            id = entry.id,
            isCompleted = completed,
            now = now,
            completedAt = if (completed) now else null,
        )
    }

    suspend fun deleteEntry(id: String) {
        dao.delete(id)
    }
}