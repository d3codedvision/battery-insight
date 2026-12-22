package app.batteryinsight.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Verifies MIGRATION_1_2 (adds an index on battery_sample.sessionId) runs cleanly and keeps existing rows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BatteryInsightDatabaseMigrationTest {
    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BatteryInsightDatabase::class.java,
    )

    @Test
    fun migrate1To2_keepsExistingSamplesAndAddsIndex() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                "INSERT INTO battery_sample (id, sessionId, timestampMillis, elapsedRealtimeMillis, levelPercent, " +
                    "status, pluggedType, currentMilliAmps, voltageMilliVolts, temperatureCelsius, screenState, qualityFlags) " +
                    "VALUES (1, 42, 1000, 1000, 80, 'CHARGING', 'AC', 500.0, 4000, 25.0, 'ON', '')",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)

        migrated.query("SELECT sessionId FROM battery_sample WHERE id = 1").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getLong(0)).isEqualTo(42L)
        }
        migrated.query("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_battery_sample_sessionId'").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
        }
        migrated.close()
    }

    companion object {
        private const val TEST_DB = "migration-test"
    }
}
