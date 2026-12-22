package app.batteryinsight.export

import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SessionExporterTest {
    private val session = Session(
        id = 1,
        type = SessionType.CHARGING,
        startTimeMillis = 1_000,
        endTimeMillis = 2_000,
        startLevel = 50,
        endLevel = 80,
        chargeAddedMah = 1500.0,
        chargeRemovedMah = null,
        completionState = CompletionState.COMPLETED,
        estimatedCapacityMah = 5000.0,
    )

    @Test fun csvHasHeaderAndOneRowPerSession() {
        val csv = SessionExporter.toCsv(listOf(session))
        val lines = csv.lines()
        assertThat(lines).hasSize(2)
        assertThat(lines[0]).contains("id")
        assertThat(lines[1]).contains("1500.0")
    }

    @Test fun csvEmptyListIsHeaderOnly() {
        val csv = SessionExporter.toCsv(emptyList())
        assertThat(csv.lines()).hasSize(1)
    }

    @Test fun jsonIsAValidArrayWithOneObjectPerSession() {
        val json = SessionExporter.toJson(listOf(session))
        assertThat(json).startsWith("[")
        assertThat(json).endsWith("]")
        assertThat(json).contains("\"chargeAddedMah\":1500.0")
        assertThat(json).contains("\"chargeRemovedMah\":null")
    }
}
