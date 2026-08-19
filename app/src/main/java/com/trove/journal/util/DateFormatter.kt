package com.trove.journal.util

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {

    private val entryDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    fun formatEntryDate(isoString: String): String {
        return try {
            val zdt = ZonedDateTime.parse(isoString)
            zdt.format(entryDateFormatter)
        } catch (e: Exception) {
            try {
                val ld = LocalDate.parse(isoString.take(10))
                ld.format(entryDateFormatter)
            } catch (e2: Exception) {
                isoString.take(10)
            }
        }
    }

    fun formatDateTime(isoString: String): String {
        return try {
            val zdt = ZonedDateTime.parse(isoString)
            zdt.format(dateTimeFormatter)
        } catch (e: Exception) {
            try {
                val ld = LocalDate.parse(isoString.take(10))
                ld.format(entryDateFormatter)
            } catch (e2: Exception) {
                isoString
            }
        }
    }

    fun formatMonthYear(date: LocalDate): String {
        return date.format(monthYearFormatter)
    }

    fun formatLongDate(date: LocalDate): String {
        return date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
    }

    fun nowIsoString(): String {
        return ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }
}
