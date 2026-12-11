package dev.jvqtil.neva.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query("""
        SELECT * FROM entries
        ORDER BY
            isCompleted ASC,
            CASE
                WHEN isCompleted = 1
                    THEN COALESCE(completedAt, createdAt)
                ELSE createdAt
            END DESC,
            id ASC
    """)
    fun observeAll(): Flow<List<EntryModel>>

    @Query("""
        SELECT * FROM entries
        WHERE isTask = 1
          AND isCompleted = 0
          AND notifyAt IS NOT NULL
          AND notifyAt > :now
    """)
    suspend fun getPendingReminders(now: Long): List<EntryModel>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: EntryModel)

    @Query("""
        UPDATE entries
        SET title = :title,
            isTask = :isTask,
            isCompleted = :isCompleted,
            notifyAt = :notifyAt,
            completedAt = :completedAt,
            updatedAt = :now
        WHERE id = :id
    """)
    suspend fun update(
        id: String,
        title: String,
        isTask: Boolean,
        isCompleted: Boolean,
        notifyAt: Long?,
        completedAt: Long?,
        now: Long,
    ): Int

    @Query("""
        UPDATE entries
        SET isCompleted = :isCompleted,
            updatedAt = :now,
            completedAt = :completedAt
        WHERE id = :id
    """)
    suspend fun setCompleted(
        id: String,
        isCompleted: Boolean,
        now: Long,
        completedAt: Long?,
    )

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: String)
}