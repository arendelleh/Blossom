package com.example.blossom

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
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
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class ReminderFeatureTest {
    private val instrument=InstrumentationRegistry.getInstrumentation()
    private val context=instrument.targetContext
    private val opened=mutableListOf<Activity>()
    private val testPreferences="qa_reminder_settings"
    private fun views(view:View):List<View> = listOf(view)+if(view is ViewGroup) (0 until view.childCount).flatMap { views(view.getChildAt(it)) } else emptyList()
    private fun waitUntil(check:()->Boolean) {
        val deadline=System.currentTimeMillis()+15000
        while(System.currentTimeMillis()<deadline) { var ok=false; instrument.runOnMainSync { ok=check() }; if(ok) return; Thread.sleep(100) }
        fail("Reminder screen condition not reached")
    }
    private fun start():ReminderActivity = (instrument.startActivitySync(Intent(context,ReminderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as ReminderActivity).also {
        opened.add(it); waitUntil { views(it.window.decorView).filterIsInstance<Button>().any { button -> button.text.toString()==context.getString(R.string.reminder_save) && button.isEnabled } }
        instrument.waitForIdleSync()
        instrument.uiAutomation.takeScreenshot()?.let { bitmap ->
            val directory=java.io.File(context.filesDir,"qa").apply { mkdirs() }
            java.io.File(directory,"reminder.png").outputStream().use { output -> bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output) }; bitmap.recycle()
        }
    }
    @After fun cleanup() { instrument.runOnMainSync { opened.forEach { if(!it.isDestroyed) it.finish() } }; context.getSharedPreferences(testPreferences,Context.MODE_PRIVATE).edit().clear().commit() }
    @Test fun defaultIsOffWithManualModeAndNineAm() {
        val config=ReminderStore(context,testPreferences).read()
        assertFalse(config.enabled); assertEquals(ReminderMode.MANUAL,config.mode); assertEquals(9,config.hour)
    }
    @Test fun settingsAndDeliveredKeyPersistIndependently() {
        val config=ReminderConfig(true,ReminderMode.MANUAL,LocalDate.of(2027,1,1),14,30)
        val store=ReminderStore(context,testPreferences); store.write(config); store.markDelivered("one-shot")
        val reopened=ReminderStore(context,testPreferences); assertEquals(config,reopened.read()); assertEquals("one-shot",reopened.deliveredKey())
        reopened.write(config.copy(enabled=false)); assertEquals("one-shot",reopened.deliveredKey())
    }
    @Test fun openingReminderScreenCreatesNoPeriodRecord() {
        val before=PeriodDatabase(context).use { it.all().size }
        start()
        assertEquals(before,PeriodDatabase(context).use { it.all().size })
    }
    @Test fun recordingActualStartOpensFormWithoutSavingIt() {
        val before=PeriodDatabase(context).use { it.all().size }
        val screen=start()
        instrument.runOnMainSync {
            views(screen.window.decorView).filterIsInstance<Button>().first { it.text.toString() in listOf(context.getString(R.string.reminder_actual_start),context.getString(R.string.reminder_actual_edit)) }.performClick()
        }
        var editor:Activity?=null
        waitUntil { editor=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull { it is PeriodEditorActivity }; editor!=null }
        opened.add(editor!!)
        assertEquals(before,PeriodDatabase(context).use { it.all().size })
    }
    @Test fun reminderDraftSurvivesRecreationWithoutEnablingAnything() {
        var screen:Activity=start()
        val saved=ReminderStore(context).read()
        instrument.runOnMainSync { screen.findViewById<RadioButton>(R.id.reminder_estimate).isChecked=true; screen.findViewById<CheckBox>(R.id.reminder_enabled).isChecked=true; screen.recreate() }
        waitUntil {
            val current=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull { it is ReminderActivity }
            if(current!=null && current!==screen && current.findViewById<CheckBox>(R.id.reminder_enabled).isEnabled) { screen=current; opened.add(current); true } else false
        }
        instrument.runOnMainSync { assertTrue(screen.findViewById<RadioButton>(R.id.reminder_estimate).isChecked); assertTrue(screen.findViewById<CheckBox>(R.id.reminder_enabled).isChecked) }
        assertEquals(saved,ReminderStore(context).read())
    }
    @Test fun notificationDeliveryHonorsPermissionAndDoesNotRepeat() {
        val isolated=object:ContextWrapper(context) {
            override fun getApplicationContext():Context=this
            override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("qa_delivery_$name",mode)
        }
        val store=ReminderStore(isolated)
        val due=LocalDateTime.now().minusMinutes(1)
        val config=ReminderConfig(true,ReminderMode.MANUAL,due.toLocalDate(),due.hour,due.minute)
        store.write(config)
        val plan=ReminderPlanner.candidate(config,emptyList())!!
        try {
            val allowed=ReminderScheduler.canNotify(isolated)
            assertEquals(allowed,ReminderScheduler.deliver(isolated,emptyList(),plan.key))
            if(allowed) { assertEquals(plan.key,store.deliveredKey()); assertFalse(ReminderScheduler.deliver(isolated,emptyList(),plan.key)) }
            else assertEquals("",store.deliveredKey())
        } finally {
            isolated.getSharedPreferences("period_reminders",Context.MODE_PRIVATE).edit().clear().commit()
            ReminderScheduler.clearNotification(isolated)
        }
    }
}
