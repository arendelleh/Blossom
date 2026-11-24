package com.example.blossom

import java.time.LocalDate

data class DailyLog(val id: Long = -1, val date: LocalDate, val mood: String = "Not set",
    val flow: String = "Not set", val symptoms: Map<String, Int> = emptyMap(), val notes: String = "")

object DailyRules {
    val moods = listOf("Not set", "Calm", "Happy", "Low", "Irritable", "Anxious", "Tired")
    val flows = listOf("Not set", "None", "Spotting", "Light", "Medium", "Heavy")
    val symptoms = listOf("Cramps", "Headache", "Bloating", "Breast tenderness", "Backache", "Fatigue")
    fun validate(log: DailyLog, today: LocalDate = LocalDate.now()): String? = when {
        log.date > today -> "Check-ins cannot be dated in the future."
        log.mood !in moods || log.flow !in flows -> "Choose a listed mood and flow level."
        log.symptoms.any { it.key !in symptoms || it.value !in 1..3 } -> "Choose a symptom severity from 1 to 3."
        log.mood == "Not set" && log.flow == "Not set" && log.symptoms.isEmpty() && log.notes.isBlank() -> "Add a mood, flow, symptom, or note before saving."
        log.notes.length > 2000 -> "Keep notes within 2,000 characters."
        else -> null
    }
}
