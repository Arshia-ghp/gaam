package ir.ghaam.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "class_entries",
    indices = [Index(value = ["dateEpochDay"])]
)
data class ClassEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val name: String,
    val startMinute: Int,
    val endMinute: Int,
    val createdAt: Long = System.currentTimeMillis()
) {
    val durationMinutes: Int
        get() = ((endMinute - startMinute + 1440) % 1440)
}
