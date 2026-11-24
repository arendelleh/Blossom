package com.example.blossom

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DailyRulesTest {
    private val today=LocalDate.of(2026,11,21)
    @Test fun rejectsEmptyCheckIn() { assertNotNull(DailyRules.validate(DailyLog(date=today),today)) }
    @Test fun acceptsMoodOnly() { assertNull(DailyRules.validate(DailyLog(date=today,mood="Calm"),today)) }
    @Test fun acceptsExplicitNoFlow() { assertNull(DailyRules.validate(DailyLog(date=today,flow="None"),today)) }
    @Test fun acceptsNotesOnly() { assertNull(DailyRules.validate(DailyLog(date=today,notes="A restful day"),today)) }
    @Test fun acceptsSymptomOnly() { assertNull(DailyRules.validate(DailyLog(date=today,symptoms=mapOf("Cramps" to 2)),today)) }
    @Test fun rejectsFuture() { assertNotNull(DailyRules.validate(DailyLog(date=today.plusDays(1),mood="Calm"),today)) }
    @Test fun rejectsUnknownMood() { assertNotNull(DailyRules.validate(DailyLog(date=today,mood="Invalid"),today)) }
    @Test fun rejectsUnknownFlow() { assertNotNull(DailyRules.validate(DailyLog(date=today,flow="Invalid"),today)) }
    @Test fun rejectsUnknownSymptom() { assertNotNull(DailyRules.validate(DailyLog(date=today,symptoms=mapOf("Invalid" to 1)),today)) }
    @Test fun rejectsZeroSeverity() { assertNotNull(DailyRules.validate(DailyLog(date=today,symptoms=mapOf("Cramps" to 0)),today)) }
    @Test fun rejectsExcessiveSeverity() { assertNotNull(DailyRules.validate(DailyLog(date=today,symptoms=mapOf("Cramps" to 4)),today)) }
    @Test fun rejectsOverlongNotes() { assertNotNull(DailyRules.validate(DailyLog(date=today,notes="x".repeat(2001)),today)) }
    @Test fun whitespaceDoesNotCount() { assertNotNull(DailyRules.validate(DailyLog(date=today,notes="   "),today)) }
    @Test fun lessonsHaveOneCorrectOptionAndHttpsSources() {
        assertEquals(8,LessonLibrary.lessons.size)
        LessonLibrary.lessons.forEach { assertTrue(it.correct in it.answers.indices); assertTrue(it.url.startsWith("https://")); assertEquals(it.answers.size,it.answers.distinct().size) }
    }
}
