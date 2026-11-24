package com.example.blossom

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ScreenTest {
    private val instrument=InstrumentationRegistry.getInstrumentation()
    private val opened=mutableListOf<Activity>()
    private fun all(view:View):List<View> = listOf(view) + if(view is ViewGroup) (0 until view.childCount).flatMap { all(view.getChildAt(it)) } else emptyList()
    private fun views(activity:Activity)=all(activity.window.decorView)
    private fun waitUntil(check:()->Boolean) {
        val deadline=System.currentTimeMillis()+15000
        while(System.currentTimeMillis()<deadline) {
            var ok=false; instrument.runOnMainSync { ok=check() }; if(ok) return
            Thread.sleep(100)
        }
        fail("Screen condition did not become true within 15 seconds")
    }
    private fun start(type:Class<out Activity>, extras:Intent.()->Unit = {}):Activity {
        val intent=Intent(instrument.targetContext,type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply(extras)
        return instrument.startActivitySync(intent).also { opened.add(it); instrument.waitForIdleSync() }
    }
    private fun has(activity:Activity,value:String)=views(activity).filterIsInstance<TextView>().any { it.text.toString().contains(value) }
    private fun click(activity:Activity,value:String) {
        instrument.runOnMainSync { views(activity).filterIsInstance<Button>().first { it.text.toString()==value }.performClick() }
        instrument.waitForIdleSync()
    }
    private fun screenshot(name:String) {
        instrument.waitForIdleSync()
        val bitmap=instrument.uiAutomation.takeScreenshot() ?: return
        val directory=File(instrument.targetContext.filesDir,"qa").apply { mkdirs() }
        File(directory,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }; bitmap.recycle()
        instrument.runOnMainSync {
            val current=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull()
            val root=current?.window?.decorView
            if(root!=null && root.width>0 && root.height>0) {
                val rendered=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
                root.draw(android.graphics.Canvas(rendered))
                File(directory,"$name-view.png").outputStream().use { rendered.compress(Bitmap.CompressFormat.PNG,100,it) }; rendered.recycle()
            }
        }
    }
    @After fun cleanup() { instrument.runOnMainSync { opened.forEach { if(!it.isDestroyed) it.finish() } } }
    @Test fun homeAndExplicitCalendarNavigation() {
        val home=start(MainActivity::class.java)
        waitUntil { has(home,"Your journal") }; screenshot("home")
        click(home,"Calendar & history")
        var calendar:Activity?=null
        waitUntil { calendar=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull { it is CalendarActivity }; calendar!=null && has(calendar!!,"View all period records") }
        opened.add(calendar!!); screenshot("calendar")
    }
    @Test fun periodRequiredInputAndDraftSurvivesRecreation() {
        var editor=start(PeriodEditorActivity::class.java)
        click(editor,"Save period"); waitUntil { has(editor,"Choose the period start date.") }
        instrument.runOnMainSync { editor.findViewById<EditText>(R.id.period_notes).setText("Unsaved rotation test"); editor.recreate() }
        waitUntil {
            val current=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull { it is PeriodEditorActivity }
            if(current!=null && current!==editor) { editor=current; opened.add(current); true } else false
        }
        waitUntil { editor.findViewById<EditText>(R.id.period_notes).text.toString()=="Unsaved rotation test" }
        screenshot("period-editor")
    }
    @Test fun searchHasUsefulEmptyState() {
        val learn=start(LearnActivity::class.java)
        waitUntil { has(learn,"Open lesson") }; screenshot("learn")
        instrument.runOnMainSync { learn.findViewById<EditText>(R.id.lesson_search).setText("zzzz-no-matching-lesson") }
        waitUntil { has(learn,"No matching lessons") }
    }
    @Test fun articleIntentAndKnowledgeCheckValidation() {
        val article=start(ArticleActivity::class.java) { putExtra("article_id",2L) }
        waitUntil { has(article,"Counting a cycle") }
        click(article,"Check answer"); waitUntil { has(article,"Choose an answer first.") }
        instrument.runOnMainSync { views(article).filterIsInstance<RadioButton>().first().performClick() }
        click(article,"Check answer"); waitUntil { has(article,"Try again.") }; screenshot("lesson")
    }
    @Test fun dailyEditorLoadsWithoutWritingRecords() {
        val daily=start(DailyLogActivity::class.java) { putExtra("selected_date","2000-01-01") }
        waitUntil { views(daily).filterIsInstance<Button>().any { it.text.toString()=="Save check-in" && it.isEnabled } }
        assertTrue(daily is DailyLogActivity); screenshot("daily-check-in")
    }
}
