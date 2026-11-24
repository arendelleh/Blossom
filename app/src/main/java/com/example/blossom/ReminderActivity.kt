package com.example.blossom

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class ReminderActivity : BlossomActivity() {
    private var records=emptyList<Period>()
    private var date=LocalDate.now().plusDays(1)
    private var time=LocalTime.of(9,0)
    private var ready=false
    private var busy=false
    private var firstLoad=true
    private var waitingPermission=false
    private var pendingPermissionDecision:Int?=null
    private var restored:Bundle?=null
    private lateinit var enable:CheckBox
    private lateinit var modes:RadioGroup
    private lateinit var manual:RadioButton
    private lateinit var estimated:RadioButton
    private lateinit var lead:Spinner
    private lateinit var dateButton:Button
    private lateinit var timeButton:Button
    private lateinit var save:Button
    private lateinit var actual:Button
    private lateinit var status:TextView
    private lateinit var estimate:TextView
    private lateinit var error:TextView
    private val dateFormat=DateTimeFormatter.ofPattern("MMM d, yyyy")
    private val timeFormat=DateTimeFormatter.ofPattern("h:mm a")

    override fun onCreate(state:Bundle?) {
        super.onCreate(state); restored=state; waitingPermission=state?.getBoolean("waiting") ?: false
        screen(getString(R.string.reminders))
        text(getString(R.string.reminder_description),18,true)
        estimate=text(getString(R.string.loading))
        status=text(""); status.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
        card {
            text(getString(R.string.reminder_confirmation),21,true)
            text(getString(R.string.reminder_confirm_help),14)
            actual=button(getString(R.string.reminder_actual_start)) {
                if(!ready || busy) return@button
                val ongoing=records.firstOrNull { it.end==null }
                val intent=Intent(this,PeriodEditorActivity::class.java)
                if(ongoing!=null) intent.putExtra("period_id",ongoing.id)
                else intent.putExtra("selected_date",LocalDate.now().toString())
                startActivity(intent)
            }
            text(getString(R.string.reminder_not_yet),14)
        }
        card {
            enable=CheckBox(this).apply { id=R.id.reminder_enabled; setText(R.string.reminder_enable); minHeight=dp(48) }; body.addView(enable)
            text(getString(R.string.reminder_mode),18,true)
            modes=RadioGroup(this)
            estimated=RadioButton(this).apply { id=R.id.reminder_estimate; setText(R.string.reminder_mode_estimate); minHeight=dp(52) }
            manual=RadioButton(this).apply { id=R.id.reminder_manual; setText(R.string.reminder_mode_manual); minHeight=dp(52) }
            modes.addView(estimated); modes.addView(manual); body.addView(modes)
            dateButton=button("") {
                if(ready && !busy) DatePickerDialog(this,{ _,y,m,d -> date=LocalDate.of(y,m+1,d); refreshLabels() },date.year,date.monthValue-1,date.dayOfMonth).apply {
                    datePicker.minDate=LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(); show()
                }
            }
            timeButton=button("") {
                if(ready && !busy) TimePickerDialog(this,{ _,h,m -> time=LocalTime.of(h,m); refreshLabels() },time.hour,time.minute,false).show()
            }
            val leadLabel=text(getString(R.string.reminder_lead),16,true)
            lead=Spinner(this).apply {
                id=R.id.reminder_lead; minimumHeight=dp(48); contentDescription=getString(R.string.reminder_lead)
                adapter=ArrayAdapter(this@ReminderActivity,android.R.layout.simple_spinner_dropdown_item,listOf(getString(R.string.reminder_same_day),getString(R.string.reminder_before)))
            }; body.addView(lead); leadLabel.labelFor=lead.id
            modes.setOnCheckedChangeListener { _,id -> dateButton.isEnabled=ready && !busy && id==manual.id; lead.isEnabled=ready && !busy && id==estimated.id }
            error=text(""); error.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
            save=button(getString(R.string.reminder_save)) { saveDraft() }
        }
        text(getString(R.string.reminder_basics),14)
        text(getString(R.string.reminder_estimate_rules),14)
        text(getString(R.string.reminder_variation),14)
        button(getString(R.string.reminder_open_settings)) {
            try { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName)) }
            catch(_:ActivityNotFoundException) { message(getString(R.string.source_unavailable)) }
        }
        button(getString(R.string.reminder_sources)) {
            try { startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.nhs.uk/symptoms/irregular-periods/"))) }
            catch(_:ActivityNotFoundException) { toast(R.string.source_unavailable) }
        }
        navigation()
        setBusy(true)
    }
    override fun onResume() {
        super.onResume()
        io({
            val periods=database.all()
            ReminderScheduler.refresh(this,periods)
            Triple(periods,ReminderStore(this).read(),ReminderStore(this).deliveredKey())
        }) { result -> result.onSuccess { (periods,config,delivered) ->
            records=periods
            if(firstLoad) {
                val state=restored
                val draft=if(state?.getBoolean("ready")==true) ReminderConfig(state.getBoolean("enabled"),ReminderMode.valueOf(state.getString("mode","MANUAL")),
                    state.getString("date")?.let(LocalDate::parse),state.getInt("hour",9),state.getInt("minute",0),state.getInt("lead",0)) else config
                date=draft.manualDate ?: LocalDate.now().plusDays(1); time=LocalTime.of(draft.hour,draft.minute)
                enable.isChecked=draft.enabled; modes.check(if(draft.mode==ReminderMode.ESTIMATE) estimated.id else manual.id); lead.setSelection(draft.leadDays)
                firstLoad=false; ready=true; setBusy(false)
            }
            showStatus(config,delivered); refreshLabels()
            pendingPermissionDecision?.let { decision -> pendingPermissionDecision=null; applyPermissionDecision(decision) }
        }.onFailure { error.setText(R.string.load_error); setBusy(false) } }
    }
    private fun refreshLabels() {
        dateButton.text=getString(R.string.reminder_manual_date,date.format(dateFormat))
        timeButton.text=getString(R.string.reminder_time,time.format(timeFormat))
        actual.setText(if(records.any { it.end==null }) R.string.reminder_actual_edit else R.string.reminder_actual_start)
        val forecast=PeriodEstimator.estimate(records)
        estimate.text=if(forecast==null) getString(R.string.estimate_unavailable) else getString(R.string.estimate_summary,
            forecast.nextStart.format(dateFormat),forecast.earliest.format(dateFormat),forecast.latest.format(dateFormat),forecast.intervals)
        if(forecast!=null && forecast.nextStart<LocalDate.now()) estimate.append("\n\n"+getString(R.string.estimate_passed))
    }
    private fun draft()=ReminderConfig(enable.isChecked,if(modes.checkedRadioButtonId==estimated.id) ReminderMode.ESTIMATE else ReminderMode.MANUAL,date,time.hour,time.minute,lead.selectedItemPosition.coerceAtLeast(0))
    private fun setBusy(value:Boolean) {
        busy=value
        enable.isEnabled=ready && !value; estimated.isEnabled=ready && !value; manual.isEnabled=ready && !value
        dateButton.isEnabled=ready && !value && modes.checkedRadioButtonId==manual.id
        lead.isEnabled=ready && !value && modes.checkedRadioButtonId==estimated.id
        timeButton.isEnabled=ready && !value; save.isEnabled=ready && !value; actual.isEnabled=ready && !value
    }
    private fun showStatus(config:ReminderConfig,delivered:String) {
        val plan=ReminderPlanner.candidate(config,records)
        status.text=when {
            !config.enabled -> getString(R.string.reminder_off)
            !ReminderScheduler.canNotify(this) -> getString(R.string.reminder_status_blocked)
            plan?.key==delivered -> getString(R.string.reminder_delivered)
            plan==null || plan.dateTime<=LocalDateTime.now() -> getString(R.string.reminder_not_scheduled)
            else -> getString(R.string.reminder_scheduled,plan.dateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a")))
        }
    }
    private fun saveDraft() {
        if(!ready || busy) return
        val config=draft()
        if(config.enabled) {
            val candidate=ReminderPlanner.candidate(config,records)
            if(candidate==null) { error.setText(R.string.reminder_need_candidate); return }
            if(candidate.dateTime<=LocalDateTime.now()) { error.setText(R.string.reminder_need_future); return }
            ReminderScheduler.ensureChannel(this)
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
                waitingPermission=true; requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),501); return
            }
            if(!ReminderScheduler.canNotify(this)) { error.setText(R.string.reminder_os_blocked); return }
        }
        commit(config)
    }
    private fun commit(config:ReminderConfig) {
        setBusy(true); error.text=""
        io({
            val periods=database.all()
            if(config.enabled) require(ReminderPlanner.next(config,periods,LocalDateTime.now())!=null) { getString(R.string.reminder_need_future) }
            ReminderStore(this).write(config)
            ReminderScheduler.refresh(this,periods)
            if(!config.enabled) ReminderScheduler.clearNotification(this)
            periods to ReminderStore(this).deliveredKey()
        }) { result ->
            setBusy(false)
            result.onSuccess { (periods,delivered) -> records=periods; enable.isChecked=config.enabled; showStatus(config,delivered); refreshLabels(); message(getString(if(config.enabled) R.string.reminder_saved else R.string.reminder_disabled)) }
                .onFailure { error.text=if(it is IllegalArgumentException) it.message else getString(R.string.reminder_save_failed) }
        }
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode!=501 || !waitingPermission) return
        waitingPermission=false
        val decision=grantResults.firstOrNull() ?: PackageManager.PERMISSION_DENIED
        if(!ready) { pendingPermissionDecision=decision; return }
        applyPermissionDecision(decision)
    }
    private fun applyPermissionDecision(decision:Int) {
        if(decision==PackageManager.PERMISSION_GRANTED) saveDraft()
        else { enable.isChecked=false; commit(draft().copy(enabled=false)); message(getString(R.string.reminder_permission)) }
    }
    override fun onSaveInstanceState(out:Bundle) {
        out.putBoolean("ready",ready); out.putBoolean("waiting",waitingPermission)
        if(ready) { val value=draft(); out.putBoolean("enabled",value.enabled); out.putString("mode",value.mode.name); out.putString("date",date.toString()); out.putInt("hour",time.hour); out.putInt("minute",time.minute); out.putInt("lead",value.leadDays) }
        super.onSaveInstanceState(out)
    }
}
