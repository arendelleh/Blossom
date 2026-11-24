package com.example.blossom

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class CalendarActivity : BlossomActivity() {
    private var selected=LocalDate.now()
    private var month=YearMonth.now()
    private var periods=emptyList<Period>()
    private var logs=emptyList<DailyLog>()
    private var ready=false
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        selected=state?.getString("selected")?.let(LocalDate::parse) ?: LocalDate.now()
        month=state?.getString("month")?.let(YearMonth::parse) ?: YearMonth.from(selected)
    }
    override fun onResume() {
        super.onResume(); ready=false; draw()
        io({ database.all() to database.logs() }) { result -> result.onSuccess {
            periods=it.first; logs=it.second; ready=true; draw()
        }.onFailure { message(getString(R.string.load_error)) } }
    }
    private fun draw() {
        screen("Calendar")
        text("P = recorded period · • = daily check-in",13)
        if(!ready) { text(getString(R.string.loading)); return }
        val controls=LinearLayout(this)
        fun move(label:String, action:()->Unit) { controls.addView(Button(this).apply { text=label; isAllCaps=false; minHeight=dp(48); setOnClickListener { action() } },LinearLayout.LayoutParams(0,-2,1f)) }
        move("‹ Month") { month=month.minusMonths(1); draw() }
        controls.addView(TextView(this).apply { text=month.format(DateTimeFormatter.ofPattern("MMM yyyy")); gravity=Gravity.CENTER; textSize=17f; setTextColor(Color.rgb(66,39,53)) },LinearLayout.LayoutParams(0,dp(52),1.3f))
        move("Month ›") { month=month.plusMonths(1); draw() }
        body.addView(controls)
        val weekdays=LinearLayout(this)
        listOf("M","T","W","T","F","S","S").forEach { day -> weekdays.addView(TextView(this).apply { text=day; gravity=Gravity.CENTER; setTextColor(Color.DKGRAY) },LinearLayout.LayoutParams(0,dp(32),1f)) }
        body.addView(weekdays)
        val offset=month.atDay(1).dayOfWeek.value-1
        repeat((offset+month.lengthOfMonth()+6)/7) { week ->
            val row=LinearLayout(this)
            repeat(7) { column ->
                val day=week*7+column-offset+1
                val cell=Button(this).apply { minWidth=0; minimumWidth=0; minHeight=dp(50); minimumHeight=dp(50); setPadding(0,0,0,0); textSize=12f; isAllCaps=false }
                if(day !in 1..month.lengthOfMonth()) cell.visibility=android.view.View.INVISIBLE
                else {
                    val date=month.atDay(day)
                    val period=periods.any { date>=it.start && date<=(it.end ?: LocalDate.now()) }
                    val log=logs.any { it.date==date }
                    cell.text=getString(R.string.calendar_cell,day,if(period) "P" else "",if(log) "•" else "")
                    cell.contentDescription="$date${if(period) ", recorded period" else ""}${if(log) ", daily check-in" else ""}"
                    cell.setTextColor(if(date==selected) Color.WHITE else Color.rgb(66,39,53))
                    cell.background=android.graphics.drawable.GradientDrawable().apply {
                        setColor(when { date==selected -> Color.rgb(128,55,88); period -> Color.rgb(247,220,230); log -> Color.rgb(222,235,219); else -> Color.WHITE }); cornerRadius=dp(10).toFloat()
                    }
                    cell.setOnClickListener { selected=date; draw() }
                }
                row.addView(cell,LinearLayout.LayoutParams(0,dp(54),1f).apply { setMargins(dp(1),dp(2),dp(1),dp(2)) })
            }
            body.addView(row)
        }
        card {
            text(selected.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")),19,true)
            val period=periods.find { selected>=it.start && selected<=(it.end ?: LocalDate.now()) }
            val log=logs.find { it.date==selected }
            if(period==null && log==null) text("No records for this date.")
            if(period!=null) {
                text(getString(R.string.record_dates,period.start.toString(),period.end?.toString() ?: getString(R.string.ongoing_short)))
                button("Edit period") { startActivity(Intent(this,PeriodEditorActivity::class.java).putExtra("period_id",period.id)) }
            }
            if(log!=null) { text("Mood: ${log.mood} · Flow: ${log.flow}"); if(log.symptoms.isNotEmpty()) text(log.symptoms.entries.joinToString { "${it.key} (${it.value}/3)" },14); if(log.notes.isNotBlank()) text(log.notes,14) }
            if(selected<=LocalDate.now()) {
                button(if(log==null) "Add check-in" else "Edit check-in") { openEditor(selected,log?.id ?: -1) }
                if(period==null) button("Add period on this date") { startActivity(Intent(this,PeriodEditorActivity::class.java).putExtra("selected_date",selected.toString())) }
            } else text("Future dates are available for browsing. Record experiences on or before today.",14)
        }
        button("View all period records") { startActivity(Intent(this,HistoryActivity::class.java)) }
        navigation()
    }
    override fun onSaveInstanceState(out:Bundle) { out.putString("selected",selected.toString()); out.putString("month",month.toString()); super.onSaveInstanceState(out) }
}
