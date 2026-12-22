package app.batteryinsight.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds an index on battery_sample.sessionId, which every per-session query filters by. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battery_sample_sessionId` ON `battery_sample` (`sessionId`)")
    }
}

@Database(entities = [BatterySample::class, Session::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class BatteryInsightDatabase : RoomDatabase() {
    abstract fun batteryDao(): BatteryDao
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile private var instance: BatteryInsightDatabase? = null

        fun get(context: Context): BatteryInsightDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                BatteryInsightDatabase::class.java,
                "battery-insight.db",
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
