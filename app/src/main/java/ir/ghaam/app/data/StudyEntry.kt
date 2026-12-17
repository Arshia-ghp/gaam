package ir.ghaam.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_entries",
    indices = [Index(value = ["dateEpochDay"])]
)
data class StudyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val subject: String,
    val description: String,
    /** TEST or WRITTEN */
    val mode: String,
    val testCount: Int?,
    /** Minutes since 00:00, in local time. Used when manualDurationMinutes is null. */
    val startMinute: Int,
    val endMinute: Int,
    /** When provided, the student entered only a duration instead of a clock range. */
    val manualDurationMinutes: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val durationMinutes: Int
        get() = manualDurationMinutes ?: ((endMinute - startMinute + 1440) % 1440)
}
