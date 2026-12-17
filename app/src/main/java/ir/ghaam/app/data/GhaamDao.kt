package ir.ghaam.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GhaamDao {
    @Query("SELECT * FROM study_entries WHERE dateEpochDay = :day ORDER BY CASE WHEN manualDurationMinutes IS NULL THEN startMinute ELSE 1440 END, id")
    fun observeStudies(day: Long): Flow<List<StudyEntry>>

    @Query("SELECT * FROM class_entries WHERE dateEpochDay = :day ORDER BY startMinute, id")
    fun observeClasses(day: Long): Flow<List<ClassEntry>>

    @Query("SELECT DISTINCT dateEpochDay FROM study_entries UNION SELECT DISTINCT dateEpochDay FROM class_entries")
    fun observeDaysWithReports(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudy(entry: StudyEntry): Long

    @Update
    suspend fun updateStudy(entry: StudyEntry)

    @Delete
    suspend fun deleteStudy(entry: StudyEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(entry: ClassEntry): Long

    @Update
    suspend fun updateClass(entry: ClassEntry)

    @Delete
    suspend fun deleteClass(entry: ClassEntry)

    @Query("DELETE FROM study_entries WHERE dateEpochDay < :cutoff")
    suspend fun deleteOldStudies(cutoff: Long)

    @Query("DELETE FROM class_entries WHERE dateEpochDay < :cutoff")
    suspend fun deleteOldClasses(cutoff: Long)
}
