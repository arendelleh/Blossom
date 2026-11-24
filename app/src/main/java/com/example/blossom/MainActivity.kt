package com.example.blossom

import android.content.Intent
import java.time.LocalDate

class MainActivity : BlossomActivity() {
    override fun onResume() {
        super.onResume()
        screen(getString(R.string.app_name),false)
        text("TRACK • UNDERSTAND • GROW",12,true)
        text(getString(R.string.tagline),22,true)
        val status=text(getString(R.string.loading))
        io({ Triple(database.all().also { ReminderScheduler.refresh(this,it) },database.logs(),database.lessons()) }) { result ->
            result.onSuccess { (periods,logs,lessons) ->
                status.visibility=android.view.View.GONE
                val done=lessons.count { it.completed }
                card {
                    text("Your learning garden",21,true)
                    body.addView(FlowerView(this,done),android.widget.LinearLayout.LayoutParams(-1,dp(145)))
                    text("$done of ${lessons.size} lessons completed",17,true)
                    text("Each completed knowledge check grows a petal. Take it at your own pace.",14)
                }
                card {
                    text("Your journal",21,true)
                    text(if(periods.isEmpty()) getString(R.string.empty) else getString(R.string.records_summary,periods.size))
                    text(PeriodRules.averageCycle(periods)?.let { getString(R.string.cycle_summary,it.toInt()) } ?: getString(R.string.need_records),14)
                    val durations=periods.mapNotNull(PeriodRules::duration)
                    if(durations.isNotEmpty()) text(getString(R.string.average_duration,durations.average()),14)
                    val today=logs.find { it.date==LocalDate.now() }
                    button(if(today==null) "Daily check-in" else "Edit today’s check-in") { openEditor(LocalDate.now(),today?.id ?: -1) }
                    button(getString(R.string.add_period)) { startActivity(Intent(this,PeriodEditorActivity::class.java)) }
                    button("Calendar & history") { startActivity(Intent(this,CalendarActivity::class.java)) }
                }
                card {
                    text(getString(R.string.reminders),21,true)
                    val estimate=PeriodEstimator.estimate(periods)
                    text(when {
                        estimate==null -> getString(R.string.estimate_unavailable)
                        estimate.nextStart<LocalDate.now() -> getString(R.string.estimate_passed)
                        else -> getString(R.string.estimate_short,estimate.nextStart.toString())
                    },14)
                    button(getString(R.string.reminders)) { startActivity(Intent(this,ReminderActivity::class.java)) }
                }
                card {
                    text("A little body literacy",21,true)
                    val next=lessons.firstOrNull { !it.completed } ?: lessons.first()
                    text(next.title,18,true)
                    text(next.category+" · A short lesson and one question",14)
                    button("Read lesson") { startActivity(Intent(this,ArticleActivity::class.java).putExtra("article_id",next.id)) }
                }
                text(getString(R.string.summary_note),13)
                navigation()
            }.onFailure { status.setText(R.string.load_error) }
        }
    }
}
