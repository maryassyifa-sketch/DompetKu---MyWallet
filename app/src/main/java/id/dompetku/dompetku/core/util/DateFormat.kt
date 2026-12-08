package id.dompetku.dompetku.core.util

import com.google.firebase.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pemformatan tanggal & waktu berbahasa Indonesia ("Hari ini, 10:34", "Kemarin", rentang bulan).
 */
object DateFormat {
    private val localeId: Locale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", localeId)
    private val shortDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", localeId)
    private val fullDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy", localeId)
    private val monthYearFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", localeId)

    fun formatRelativeDateTime(
        timestamp: Timestamp,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val target = ZonedDateTime.ofInstant(
            Instant.ofEpochMilli(timestamp.toDate().time),
            zoneId,
        )
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val targetDate = target.toLocalDate()
        val timeText = target.format(timeFormatter)

        return when (targetDate) {
            today -> "Hari ini, $timeText"
            today.minusDays(1) -> "Kemarin, $timeText"
            else -> target.format(shortDateTimeFormatter)
        }
    }

    fun formatDateGroupHeader(
        timestamp: Timestamp,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val targetDate = Instant.ofEpochMilli(timestamp.toDate().time).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return when (targetDate) {
            today -> "Hari ini"
            today.minusDays(1) -> "Kemarin"
            else -> targetDate.format(fullDateFormatter)
        }
    }

    fun formatDateGroupKey(
        timestamp: Timestamp,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate = Instant.ofEpochMilli(timestamp.toDate().time).atZone(zoneId).toLocalDate()

    fun formatFullDate(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return date.format(fullDateFormatter)
    }

    fun formatFullDateTime(
        timestamp: Timestamp,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val target = ZonedDateTime.ofInstant(
            Instant.ofEpochMilli(timestamp.toDate().time),
            zoneId,
        )
        return "${target.toLocalDate().format(fullDateFormatter)}, ${target.format(timeFormatter)}"
    }

    fun formatMonthYear(
        epochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return date.format(monthYearFormatter)
    }
}
