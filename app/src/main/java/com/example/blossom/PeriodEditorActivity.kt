package com.example.blossom

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.CheckBox
import android.widget.EditText
import java.time.LocalDate

class PeriodEditorActivity : BlossomActivity() {
    private var start: LocalDate? = null
    private var end: LocalDate? = null
    private var id = -1L
    private var initial: Period? = null
    private var busy=false
    private var ready=false
    private lateinit var notes: EditText
    private lateinit var ongoing: CheckBox
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        id=intent.getLongExtra("period_id",-1)
        screen(getString(if(id==-1L) R.string.add_period else R.string.edit_title))
        val startButton=button(getString(R.string.start_date,getString(R.string.pick_date))) { }
        val endButton=button(getString(R.string.end_date,getString(R.string.pick_date))) { }
        ongoing=CheckBox(this).apply { setText(R.string.ongoing); minHeight=dp(48) }; body.addView(ongoing)
        text(getString(R.string.notes))
        notes=EditText(this).apply {
            id=R.id.period_notes; minLines=3; maxLines=8; inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            filters=arrayOf(android.text.InputFilter.LengthFilter(2000)); contentDescription=getString(R.string.notes)
            setTextColor(android.graphics.Color.rgb(66,39,53))
        }; body.addView(notes)
        val error=text(""); error.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
        fun refresh() {
            startButton.text=getString(R.string.start_date,start?.toString() ?: getString(R.string.pick_date))
            endButton.text=getString(R.string.end_date,end?.toString() ?: getString(R.string.pick_date))
            endButton.isEnabled=!ongoing.isChecked
        }
        fun pick(current: LocalDate?, selected: (LocalDate)->Unit) {
            if(!ready || busy) return
            val date=current ?: LocalDate.now()
            DatePickerDialog(this,{ _,y,m,d -> selected(LocalDate.of(y,m+1,d)); refresh() },date.year,date.monthValue-1,date.dayOfMonth).apply {
                datePicker.maxDate=System.currentTimeMillis(); show()
            }
        }
        startButton.setOnClickListener { pick(start) { start=it } }
        endButton.setOnClickListener { pick(end) { end=it } }
        ongoing.setOnCheckedChangeListener { _,_ -> refresh() }
        val save=button(getString(R.string.save)) { }
        save.setOnClickListener {
            if(!ready || busy) return@setOnClickListener
            val first=start
            if(first==null) { error.setText(R.string.start_required); return@setOnClickListener }
            if(!ongoing.isChecked && end==null) { error.setText(R.string.end_required); return@setOnClickListener }
            val record=Period(id,first,if(ongoing.isChecked) null else end,notes.text.toString().trim())
            busy=true; save.isEnabled=false; error.text=""
            io({ database.save(record) }) { result ->
                busy=false; save.isEnabled=true
                result.onSuccess { toast(R.string.saved); finish() }.onFailure {
                    error.text=if(it is IllegalArgumentException) it.message else getString(R.string.storage_error)
                }
            }
        }
        if(id!=-1L) button(getString(R.string.delete)) {
            if(ready && !busy) AlertDialog.Builder(this).setMessage(R.string.delete_confirm)
                .setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.delete) { _,_ ->
                    busy=true; save.isEnabled=false
                    io({ database.delete(id) }) { result ->
                        busy=false; save.isEnabled=true
                        result.onSuccess { toast(R.string.deleted); finish() }.onFailure { error.setText(R.string.storage_error) }
                    }
                }.show()
        }
        fun restore() {
            if(state!=null) {
                start=state.getString("start")?.let(LocalDate::parse)
                end=state.getString("end")?.let(LocalDate::parse)
                notes.setText(state.getString("notes","")); ongoing.isChecked=state.getBoolean("ongoing",true)
            }
            refresh(); ready=true
        }
        if(id==-1L) {
            start=intent.getStringExtra("selected_date")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ongoing.isChecked=true; restore()
        }
        else io({ database.all().find { it.id==id } }) { result ->
            result.onSuccess { record ->
                if(record==null) { toast(R.string.missing_record); finish() }
                else { initial=record; start=record.start; end=record.end; notes.setText(record.notes); ongoing.isChecked=record.end==null; restore() }
            }.onFailure { error.setText(R.string.load_error) }
        }
    }
    override fun onSaveInstanceState(out: Bundle) {
        out.putString("start",start?.toString()); out.putString("end",end?.toString())
        out.putString("notes",notes.text.toString()); out.putBoolean("ongoing",ongoing.isChecked)
        super.onSaveInstanceState(out)
    }
    @Deprecated("Legacy Activity back callback")
    override fun onBackPressed() {
        if(busy) return
        val changed = start!=initial?.start || (if(ongoing.isChecked) null else end)!=initial?.end || notes.text.toString().trim()!=(initial?.notes ?: "")
        if(changed) AlertDialog.Builder(this).setTitle(R.string.discard_title).setMessage(R.string.discard_body)
            .setNegativeButton(R.string.stay,null).setPositiveButton(R.string.discard) { _,_ -> finish() }.show()
        else finish()
    }
}
