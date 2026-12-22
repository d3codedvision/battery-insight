package app.batteryinsight.export

import app.batteryinsight.data.Session

/** Pure CSV/JSON formatting for session history, no Android imports so it is unit-testable. */
object SessionExporter {
    private val header = listOf(
        "id", "type", "startTimeMillis", "endTimeMillis", "startLevel", "endLevel",
        "chargeAddedMah", "chargeRemovedMah", "screenOnDurationMillis", "screenOffDurationMillis",
        "completionState", "estimatedCapacityMah",
    )

    fun toCsv(sessions: List<Session>): String {
        val rows = sessions.map { s ->
            listOf(
                s.id, s.type, s.startTimeMillis, s.endTimeMillis ?: "", s.startLevel, s.endLevel ?: "",
                s.chargeAddedMah ?: "", s.chargeRemovedMah ?: "", s.screenOnDurationMillis, s.screenOffDurationMillis,
                s.completionState, s.estimatedCapacityMah ?: "",
            ).joinToString(",") { escapeCsv(it.toString()) }
        }
        return (listOf(header.joinToString(",")) + rows).joinToString("\n")
    }

    fun toJson(sessions: List<Session>): String {
        val items = sessions.joinToString(",") { s ->
            """{"id":${s.id},"type":"${s.type}","startTimeMillis":${s.startTimeMillis},""" +
                """"endTimeMillis":${s.endTimeMillis ?: "null"},"startLevel":${s.startLevel},""" +
                """"endLevel":${s.endLevel ?: "null"},"chargeAddedMah":${s.chargeAddedMah ?: "null"},""" +
                """"chargeRemovedMah":${s.chargeRemovedMah ?: "null"},""" +
                """"screenOnDurationMillis":${s.screenOnDurationMillis},""" +
                """"screenOffDurationMillis":${s.screenOffDurationMillis},""" +
                """"completionState":"${s.completionState}",""" +
                """"estimatedCapacityMah":${s.estimatedCapacityMah ?: "null"}}"""
        }
        return "[$items]"
    }

    private fun escapeCsv(value: String): String =
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
