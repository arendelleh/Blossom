package com.example.blossom

import android.content.Intent

class HistoryActivity : BlossomActivity() {
    override fun onResume() {
        super.onResume()
        screen(getString(R.string.history))
        button(getString(R.string.add_period)) { startActivity(Intent(this,PeriodEditorActivity::class.java)) }
        val status=text(getString(R.string.loading))
        io({ database.all() }) { result ->
            result.onSuccess { records ->
                status.text=if(records.isEmpty()) getString(R.string.empty) else getString(R.string.records_summary,records.size)
                records.forEach { period ->
                    text(getString(R.string.record_dates,period.start.toString(),period.end?.toString() ?: getString(R.string.ongoing_short)),20,true)
                    PeriodRules.duration(period)?.let { text(getString(R.string.period_duration,it),14) }
                    if(period.notes.isNotBlank()) text(period.notes)
                    button(getString(R.string.edit_record)) {
                        startActivity(Intent(this,PeriodEditorActivity::class.java).putExtra("period_id",period.id))
                    }
                }
            }.onFailure { status.setText(R.string.load_error) }
        }
    }
}
