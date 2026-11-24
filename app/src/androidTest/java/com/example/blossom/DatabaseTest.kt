package com.example.blossom

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.LocalDate
import android.database.sqlite.SQLiteDatabase

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private val name="blossom-automated-tests.db"
    private lateinit var db:PeriodDatabase
    @Before fun setup() { context.deleteDatabase(name); db=PeriodDatabase(context,name) }
    @After fun teardown() { db.close(); context.deleteDatabase(name) }
    private fun expectFailure(action:()->Unit) { try { action(); fail("Expected validation failure") } catch(_:IllegalArgumentException) {} }
    @Test fun periodCreateReadUpdateDeleteAndReopen() {
        db.save(Period(start=LocalDate.of(2026,10,1),end=LocalDate.of(2026,10,5),notes="Before"))
        val id=db.all().single().id
        db.save(db.all().single().copy(notes="After"))
        db.close(); db=PeriodDatabase(context,name)
        assertEquals("After",db.all().single().notes)
        db.delete(id); assertTrue(db.all().isEmpty())
    }
    @Test fun dailyCreateReadUpdateDeleteAndCascade() {
        db.saveLog(DailyLog(date=LocalDate.of(2026,10,1),mood="Calm",symptoms=mapOf("Cramps" to 2)))
        val log=db.logs().single(); assertEquals(2,log.symptoms["Cramps"])
        db.saveLog(log.copy(notes="Updated",symptoms=mapOf("Headache" to 1)))
        db.close(); db=PeriodDatabase(context,name)
        assertEquals(mapOf("Headache" to 1),db.logs().single().symptoms)
        assertEquals("Updated",db.logs().single().notes)
        db.deleteLog(log.id); assertTrue(db.logs().isEmpty())
        db.readableDatabase.rawQuery("SELECT COUNT(*) FROM daily_log_symptoms",null).use { it.moveToFirst(); assertEquals(0,it.getInt(0)) }
    }
    @Test fun duplicateDailyDatesRejectedWithoutDataLoss() {
        val log=DailyLog(date=LocalDate.of(2026,10,1),mood="Calm")
        db.saveLog(log); expectFailure { db.saveLog(log.copy(notes="Duplicate")) }
        assertEquals(1,db.logs().size); assertEquals("",db.logs().single().notes)
    }
    @Test fun overlappingPeriodRejected() {
        db.save(Period(start=LocalDate.of(2026,10,1),end=null))
        expectFailure { db.save(Period(start=LocalDate.of(2026,10,9),end=null)) }; assertEquals(1,db.all().size)
    }
    @Test fun bookmarkCompletionAndReopen() {
        val lesson=db.lessons().first()
        db.bookmark(lesson.id,true); db.complete(lesson.id,lesson.correct)
        db.close(); db=PeriodDatabase(context,name)
        assertTrue(db.lessons().first().bookmarked); assertTrue(db.lessons().first().completed)
        db.bookmark(lesson.id,false); assertFalse(db.lessons().first().bookmarked); assertTrue(db.lessons().first().completed)
    }
    @Test fun wrongAnswerCannotCompleteLesson() {
        val lesson=db.lessons().first(); expectFailure { db.complete(lesson.id,(lesson.correct+1)%lesson.answers.size) }
        assertFalse(db.lessons().first().completed)
    }
    @Test fun completionIsIdempotent() {
        val lesson=db.lessons().first(); repeat(3) { db.complete(lesson.id,lesson.correct) }
        assertEquals(1,db.lessons().count { it.completed })
    }
    @Test fun seedsAllLessonsAndForeignKeys() {
        assertEquals(8,db.lessons().size)
        db.readableDatabase.rawQuery("PRAGMA foreign_key_check",null).use { assertEquals(0,it.count) }
        db.readableDatabase.rawQuery("SELECT COUNT(*) FROM article_sources WHERE article_id=6",null).use { it.moveToFirst(); assertEquals(2,it.getInt(0)) }
    }
    @Test fun migrationFromVersionOnePreservesRecords() {
        db.close(); context.deleteDatabase(name)
        context.getDatabasePath(name).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name),null).use { old ->
            old.execSQL("CREATE TABLE period_records(period_id INTEGER PRIMARY KEY AUTOINCREMENT,start_date TEXT NOT NULL UNIQUE,end_date TEXT,notes TEXT NOT NULL DEFAULT '')")
            old.execSQL("INSERT INTO period_records(start_date,end_date,notes) VALUES('2026-10-01','2026-10-05','Keep me')"); old.version=1
        }
        db=PeriodDatabase(context,name)
        assertEquals("Keep me",db.all().single().notes); assertEquals(8,db.lessons().size)
        db.saveLog(DailyLog(date=LocalDate.of(2026,10,1),mood="Calm")); assertEquals(1,db.logs().size)
    }
}
