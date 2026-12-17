package ir.ghaam.app

import android.app.Application
import androidx.room.Room
import ir.ghaam.app.data.GhaamDatabase

class GhaamApplication : Application() {
    val database: GhaamDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            GhaamDatabase::class.java,
            "ghaam-local.db"
        )
            .addMigrations(GhaamDatabase.MIGRATION_1_2)
            .build()
    }
}
