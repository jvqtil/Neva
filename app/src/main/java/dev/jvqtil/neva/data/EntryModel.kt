package dev.jvqtil.neva.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "entries",
    indices = [
        Index(value = ["isCompleted", "sortOrder"]),
    ],
)
data class EntryModel(
    @PrimaryKey
    val id: String,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val notifyAt: Long? = null,
    @ColumnInfo(defaultValue = "1")
    val isTask: Boolean = true,
)