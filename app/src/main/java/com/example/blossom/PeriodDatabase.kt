package com.example.blossom

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

class PeriodDatabase(context: Context, private val name: String = "blossom.db") : SQLiteOpenHelper(context.applicationContext, name, null, 2) {
    private val appContext=context.applicationContext
    private fun updateReminders() {
        if(name=="blossom.db") runCatching { ReminderScheduler.clearNotification(appContext); ReminderScheduler.refresh(appContext,all()) }
    }
    override fun onConfigure(db: SQLiteDatabase) { db.setForeignKeyConstraintsEnabled(true) }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE period_records (
            period_id INTEGER PRIMARY KEY AUTOINCREMENT,
            start_date TEXT NOT NULL UNIQUE,
            end_date TEXT,
            notes TEXT NOT NULL DEFAULT '',
            CHECK(end_date IS NULL OR end_date >= start_date))""")
        createVersionTwo(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createVersionTwo(db)
    }
    private fun createVersionTwo(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE daily_logs(log_id INTEGER PRIMARY KEY AUTOINCREMENT, log_date TEXT NOT NULL UNIQUE, mood TEXT NOT NULL, flow_level TEXT NOT NULL, notes TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE symptoms(symptom_id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE)")
        db.execSQL("CREATE TABLE daily_log_symptoms(log_id INTEGER REFERENCES daily_logs(log_id) ON DELETE CASCADE, symptom_id INTEGER REFERENCES symptoms(symptom_id), severity INTEGER NOT NULL CHECK(severity BETWEEN 1 AND 3), PRIMARY KEY(log_id,symptom_id))")
        db.execSQL("CREATE TABLE articles(article_id INTEGER PRIMARY KEY, title TEXT NOT NULL, category TEXT NOT NULL, body TEXT NOT NULL, reviewed_on TEXT NOT NULL)")
        db.execSQL("CREATE TABLE article_sources(source_id INTEGER PRIMARY KEY, article_id INTEGER NOT NULL REFERENCES articles(article_id) ON DELETE CASCADE, organization TEXT NOT NULL, source_title TEXT NOT NULL, url TEXT NOT NULL)")
        db.execSQL("CREATE TABLE learning_progress(article_id INTEGER PRIMARY KEY REFERENCES articles(article_id) ON DELETE CASCADE, is_bookmarked INTEGER NOT NULL DEFAULT 0 CHECK(is_bookmarked IN (0,1)), completed_at TEXT)")
        db.execSQL("CREATE TABLE knowledge_questions(question_id INTEGER PRIMARY KEY, article_id INTEGER NOT NULL REFERENCES articles(article_id) ON DELETE CASCADE, question_text TEXT NOT NULL, explanation TEXT NOT NULL)")
        db.execSQL("CREATE TABLE question_options(option_id INTEGER PRIMARY KEY, question_id INTEGER NOT NULL REFERENCES knowledge_questions(question_id) ON DELETE CASCADE, option_text TEXT NOT NULL, is_correct INTEGER NOT NULL CHECK(is_correct IN (0,1)))")
        DailyRules.symptoms.forEachIndexed { index, symptom ->
            db.execSQL("INSERT INTO symptoms VALUES(?,?)", arrayOf<Any>(index+1,symptom))
        }
        LessonLibrary.lessons.forEach { lesson ->
            db.execSQL("INSERT INTO articles VALUES(?,?,?,?,?)", arrayOf<Any>(lesson.id,lesson.title,lesson.category,lesson.body,LessonLibrary.reviewed))
            db.execSQL("INSERT INTO article_sources(article_id,organization,source_title,url) VALUES(?,?,?,?)", arrayOf<Any>(lesson.id,lesson.source,lesson.title,lesson.url))
            if (lesson.id == 6L) db.execSQL("INSERT INTO article_sources(article_id,organization,source_title,url) VALUES(?,?,?,?)", arrayOf<Any>(6,"UNICEF","Guidance on Menstrual Health and Hygiene","https://www.unicef.org/documents/guidance-menstrual-health-and-hygiene"))
            db.execSQL("INSERT INTO knowledge_questions VALUES(?,?,?,?)", arrayOf<Any>(lesson.id,lesson.id,lesson.question,lesson.explanation))
            lesson.answers.forEachIndexed { index, answer ->
                db.execSQL("INSERT INTO question_options(question_id,option_text,is_correct) VALUES(?,?,?)", arrayOf<Any>(lesson.id,answer,if(index==lesson.correct) 1 else 0))
            }
        }
    }
    fun all(): List<Period> = readableDatabase.rawQuery(
        "SELECT period_id,start_date,end_date,notes FROM period_records ORDER BY start_date DESC", null
    ).use { cursor -> buildList {
        while (cursor.moveToNext()) add(Period(cursor.getLong(0), LocalDate.parse(cursor.getString(1)),
            if (cursor.isNull(2)) null else LocalDate.parse(cursor.getString(2)), cursor.getString(3)))
    } }
    fun save(period: Period) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            require(period.id == -1L || all().any { it.id == period.id }) { "This record is no longer available." }
            PeriodRules.validate(period, all())?.let { throw IllegalArgumentException(it) }
            val values = ContentValues().apply {
                put("start_date", period.start.toString())
                if (period.end == null) putNull("end_date") else put("end_date", period.end.toString())
                put("notes", period.notes)
            }
            if (period.id == -1L) db.insertOrThrow("period_records", null, values)
            else check(db.update("period_records", values, "period_id=?", arrayOf(period.id.toString())) == 1)
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        updateReminders()
    }
    fun delete(id: Long) { check(writableDatabase.delete("period_records", "period_id=?", arrayOf(id.toString())) == 1); updateReminders() }

    fun logs(): List<DailyLog> {
        val symptomMap = mutableMapOf<Long,MutableMap<String,Int>>()
        readableDatabase.rawQuery("SELECT d.log_id,s.name,d.severity FROM daily_log_symptoms d JOIN symptoms s ON d.symptom_id=s.symptom_id",null).use { c ->
            while(c.moveToNext()) symptomMap.getOrPut(c.getLong(0)) { linkedMapOf() }[c.getString(1)]=c.getInt(2)
        }
        return readableDatabase.rawQuery("SELECT log_id,log_date,mood,flow_level,notes FROM daily_logs ORDER BY log_date DESC",null).use { c -> buildList {
            while(c.moveToNext()) add(DailyLog(c.getLong(0),LocalDate.parse(c.getString(1)),c.getString(2),c.getString(3),symptomMap[c.getLong(0)] ?: emptyMap(),c.getString(4)))
        } }
    }
    fun saveLog(log: DailyLog) {
        DailyRules.validate(log)?.let { throw IllegalArgumentException(it) }
        val db=writableDatabase
        db.beginTransaction()
        try {
            require(log.id == -1L || logs().any { it.id == log.id }) { "This check-in is no longer available." }
            require(logs().none { it.date==log.date && it.id!=log.id }) { "A check-in already exists on this date. Open it from the calendar to edit." }
            val values=ContentValues().apply {
                put("log_date",log.date.toString()); put("mood",log.mood); put("flow_level",log.flow); put("notes",log.notes)
            }
            val savedId=if(log.id==-1L) db.insertOrThrow("daily_logs",null,values) else {
                check(db.update("daily_logs",values,"log_id=?",arrayOf(log.id.toString()))==1); log.id
            }
            db.delete("daily_log_symptoms","log_id=?",arrayOf(savedId.toString()))
            log.symptoms.forEach { (name,severity) ->
                db.execSQL("INSERT INTO daily_log_symptoms VALUES(?,?,?)",arrayOf<Any>(savedId,DailyRules.symptoms.indexOf(name)+1,severity))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun deleteLog(id: Long) { check(writableDatabase.delete("daily_logs","log_id=?",arrayOf(id.toString()))==1) }

    fun lessons(): List<Lesson> = readableDatabase.rawQuery("""SELECT a.article_id,a.title,a.category,a.body,s.organization,s.url,q.question_text,q.explanation,
        COALESCE(p.is_bookmarked,0),p.completed_at FROM articles a
        JOIN article_sources s ON s.source_id=(SELECT MIN(source_id) FROM article_sources WHERE article_id=a.article_id)
        JOIN knowledge_questions q ON q.article_id=a.article_id
        LEFT JOIN learning_progress p ON p.article_id=a.article_id ORDER BY a.article_id""",null).use { c -> buildList {
        while(c.moveToNext()) {
            val id=c.getLong(0); val answers=mutableListOf<String>(); var correct=0
            readableDatabase.rawQuery("SELECT option_text,is_correct FROM question_options WHERE question_id=? ORDER BY option_id",arrayOf(id.toString())).use { options ->
                while(options.moveToNext()) { if(options.getInt(1)==1) correct=answers.size; answers.add(options.getString(0)) }
            }
            add(Lesson(id,c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getString(6),answers,correct,c.getString(7),c.getInt(8)==1,!c.isNull(9)))
        }
    } }
    fun bookmark(id:Long, saved:Boolean) {
        writableDatabase.execSQL("INSERT OR IGNORE INTO learning_progress(article_id) VALUES(?)",arrayOf<Any>(id))
        writableDatabase.execSQL("UPDATE learning_progress SET is_bookmarked=? WHERE article_id=?",arrayOf<Any>(if(saved) 1 else 0,id))
    }
    fun complete(id:Long, answer:Int) {
        val lesson=lessons().firstOrNull { it.id==id } ?: error("Lesson not found")
        require(answer==lesson.correct) { "Review the explanation and try the question again." }
        writableDatabase.execSQL("INSERT OR IGNORE INTO learning_progress(article_id) VALUES(?)",arrayOf<Any>(id))
        writableDatabase.execSQL("UPDATE learning_progress SET completed_at=? WHERE article_id=?",arrayOf<Any>(LocalDate.now().toString(),id))
    }
}
