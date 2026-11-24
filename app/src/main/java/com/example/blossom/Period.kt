package com.example.blossom

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Period(val id: Long = -1, val start: LocalDate, val end: LocalDate?, val notes: String = "")

object PeriodRules {
    fun duration(period:Period):Long? = period.end?.let { ChronoUnit.DAYS.between(period.start,it)+1 }
    fun validate(candidate: Period, existing: List<Period>, today: LocalDate = LocalDate.now()): String? {
        if (candidate.start > today || (candidate.end != null && candidate.end > today))
            return "Recorded dates cannot be in the future."
        if (candidate.end != null && candidate.end < candidate.start)
            return "End date cannot be before start date."
        val last = candidate.end ?: LocalDate.MAX
        if (existing.any { it.id != candidate.id && candidate.start <= (it.end ?: LocalDate.MAX) && it.start <= last })
            return "These dates overlap an existing period. Review your history first."
        return null
    }

    fun averageCycle(periods: List<Period>): Long? {
        val dates = periods.map { it.start }.sorted()
        if (dates.size < 2) return null
        return dates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }.average().toLong()
    }
}
