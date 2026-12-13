package io.github.search4asraful.urpwallet.logic

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatUtils {
    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val euFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val usFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
    private val time12hFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    fun formatTime12h(time24Str: String): String {
        val trimmed = time24Str.trim()
        if (trimmed.isEmpty()) return ""
        val parsed = runCatching { LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("H:mm")) }
            .recoverCatching { LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("H:mm:ss")) }
            .getOrNull() ?: return trimmed
        return parsed.format(time12hFormatter)
    }

    fun formatDate(isoDateStr: String, targetFormat: String): String {
        val trimmed = isoDateStr.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val date = LocalDate.parse(trimmed, isoFormatter)
            formatLocalDate(date, targetFormat)
        }.getOrDefault(trimmed)
    }

    fun formatLocalDate(date: LocalDate, targetFormat: String): String = when (targetFormat) {
        "DD/MM/YYYY" -> date.format(euFormatter)
        "MM/DD/YYYY" -> date.format(usFormatter)
        else -> date.format(isoFormatter)
    }

    fun parseDateInput(inputStr: String, activeFormat: String): Result<LocalDate> {
        val trimmed = inputStr.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Date cannot be empty"))
        }

        val formatsToTry = when (activeFormat) {
            "DD/MM/YYYY" -> listOf("dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "MM/dd/yyyy")
            "MM/DD/YYYY" -> listOf("MM/dd/yyyy", "MM-dd-yyyy", "yyyy-MM-dd", "dd/MM/yyyy")
            else -> listOf("yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy", "dd-MM-yyyy")
        }

        for (pattern in formatsToTry) {
            val parsed = runCatching { LocalDate.parse(trimmed, DateTimeFormatter.ofPattern(pattern)) }.getOrNull()
            if (parsed != null) return Result.success(parsed)
        }

        return Result.failure(IllegalArgumentException("Please enter a valid date in $activeFormat format"))
    }
}
