package com.example.blossom

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import java.time.LocalDate

class DailyLogActivity : BlossomActivity() {
    private var recordId=-1L
    private var date=LocalDate.now()
    private var initial:DailyLog?=null
    private var ready=false
    private var busy=false
    private lateinit var mood:Spinner
    private lateinit var flow:Spinner
    private lateinit var notes:EditText
    private val symptoms=linkedMapOf<String,Spinner>()
    private val inputs=mutableListOf<android.view.View>()
    private fun snapshot()=DailyLog(recordId,date,mood.selectedItem.toString(),flow.selectedItem.toString(),symptoms.mapValues { it.value.selectedItemPosition }.filterValues { it>0 },notes.text.toString().trim())
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        recordId=state?.getLong("record_id") ?: intent.getLongExtra("log_id",-1)
        date=state?.getString("date")?.let(LocalDate::parse) ?: intent.getStringExtra("selected_date")?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        screen("Daily check-in")
        text("Log what feels useful. Every field is optional, but add at least one experience before saving.",14)
        val dateButton=button(date.toString()) { }
        dateButton.setOnClickListener {
            if(ready && !busy) DatePickerDialog(this,{ _,y,m,d -> date=LocalDate.of(y,m+1,d); dateButton.text=date.toString() },date.year,date.monthValue-1,date.dayOfMonth).apply { datePicker.maxDate=System.currentTimeMillis(); show() }
        }
        inputs.add(dateButton)
        fun select(label:String, options:List<String>):Spinner {
            val labelView=text(label,16,true)
            return Spinner(this).apply {
                adapter=ArrayAdapter(this@DailyLogActivity,android.R.layout.simple_spinner_dropdown_item,options)
                contentDescription=label; minimumHeight=dp(52)
                body.addView(this); inputs.add(this)
                labelView.labelFor=android.view.View.generateViewId().also { id=it }
            }
        }
        mood=select("Mood",DailyRules.moods)
        flow=select("Flow",DailyRules.flows)
        text("Symptoms",21,true)
        text("Choose only what you experienced. Severity: 1 mild, 2 moderate, 3 severe.",14)
        DailyRules.symptoms.forEach { symptoms[it]=select(it,listOf("Not logged","1 · Mild","2 · Moderate","3 · Severe")) }
        val notesLabel=text(getString(R.string.notes),16,true)
        notes=EditText(this).apply {
            id=R.id.daily_notes; minLines=3; gravity=android.view.Gravity.TOP
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            filters=arrayOf(android.text.InputFilter.LengthFilter(2000))
            setTextColor(android.graphics.Color.rgb(66,39,53))
        }
        notesLabel.labelFor=notes.id; body.addView(notes); inputs.add(notes)
        val status=text(getString(R.string.loading)); status.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
        val save=button("Save check-in") { }; inputs.add(save)
        val delete=button("Delete check-in") { }; inputs.add(delete)
        fun enabled(value:Boolean) { inputs.forEach { it.isEnabled=value } }
        enabled(false)
        save.setOnClickListener {
            if(!ready || busy) return@setOnClickListener
            val log=snapshot()
            DailyRules.validate(log)?.let { status.text=it; return@setOnClickListener }
            busy=true; enabled(false); status.setText(R.string.saving)
            io({ database.saveLog(log) }) { result ->
                busy=false; enabled(true)
                result.onSuccess { message("Check-in saved"); finish() }.onFailure { status.text=if(it is IllegalArgumentException) it.message else getString(R.string.storage_error) }
            }
        }
        delete.setOnClickListener {
            if(!ready || busy || recordId==-1L) return@setOnClickListener
            AlertDialog.Builder(this).setTitle("Delete check-in?").setMessage("This removes the check-in and its symptom entries. This cannot be undone.")
                .setNegativeButton(R.string.cancel,null).setPositiveButton("Delete") { _,_ ->
                    busy=true; enabled(false)
                    io({ database.deleteLog(recordId) }) { result ->
                        busy=false; enabled(true)
                        result.onSuccess { message("Check-in deleted"); finish() }.onFailure { status.setText(R.string.storage_error) }
                    }
                }.show()
        }
        io({ database.logs() }) { result -> result.onSuccess { records ->
            val existing=if(recordId!=-1L) records.find { it.id==recordId } else records.find { it.date==date }
            if(recordId!=-1L && existing==null) { toast(R.string.missing_record); finish(); return@onSuccess }
            initial=existing
            if(existing!=null) { recordId=existing.id; date=existing.date }
            mood.setSelection(DailyRules.moods.indexOf(existing?.mood ?: "Not set").coerceAtLeast(0))
            flow.setSelection(DailyRules.flows.indexOf(existing?.flow ?: "Not set").coerceAtLeast(0))
            notes.setText(existing?.notes ?: "")
            symptoms.forEach { (name,spinner) -> spinner.setSelection(existing?.symptoms?.get(name) ?: 0) }
            if(state!=null && state.getBoolean("ready")) {
                date=LocalDate.parse(state.getString("date",date.toString()))
                mood.setSelection(state.getInt("mood")); flow.setSelection(state.getInt("flow")); notes.setText(state.getString("notes",""))
                symptoms.forEach { (name,spinner) -> spinner.setSelection(state.getInt("symptom_$name")) }
            }
            dateButton.text=date.toString(); delete.visibility=if(recordId==-1L) android.view.View.GONE else android.view.View.VISIBLE
            ready=true; status.text=""; enabled(true)
        }.onFailure { status.setText(R.string.load_error) } }
    }
    override fun onSaveInstanceState(out:Bundle) {
        out.putLong("record_id",recordId); out.putBoolean("ready",ready)
        out.putString("date",date.toString()); out.putInt("mood",mood.selectedItemPosition); out.putInt("flow",flow.selectedItemPosition); out.putString("notes",notes.text.toString())
        symptoms.forEach { (name,spinner) -> out.putInt("symptom_$name",spinner.selectedItemPosition) }
        super.onSaveInstanceState(out)
    }
    @Deprecated("Legacy Activity callback")
    override fun onBackPressed() {
        if(busy) return
        val baseline=initial ?: DailyLog(date=date)
        if(ready && snapshot()!=baseline) AlertDialog.Builder(this).setTitle(R.string.discard_title).setMessage(R.string.discard_body)
            .setNegativeButton(R.string.stay,null).setPositiveButton(R.string.discard) { _,_ -> finish() }.show()
        else finish()
    }
}
