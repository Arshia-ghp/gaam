package ir.ghaam.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StudyEntry::class, ClassEntry::class],
    version = 2,
    exportSchema = true
)
abstract class GhaamDatabase : RoomDatabase() {
    abstract fun ghaamDao(): GhaamDao

    companion object {
        /** Keeps all previously saved study rows; old rows continue to use their clock range. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_entries ADD COLUMN manualDurationMinutes INTEGER")
            }
        }
    }
}
