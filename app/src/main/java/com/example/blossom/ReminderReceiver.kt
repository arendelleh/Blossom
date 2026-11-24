package com.example.blossom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val allowed=setOf(ReminderScheduler.action,Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,Intent.ACTION_MY_PACKAGE_REPLACED)
        if(intent.action !in allowed) return
        val pending=goAsync()
        Thread {
            try {
                PeriodDatabase(context).use { database ->
                    val periods=database.all()
                    if(intent.action==ReminderScheduler.action) ReminderScheduler.deliver(context,periods,intent.getStringExtra("reminder_key") ?: "")
                    else ReminderScheduler.refresh(context,periods)
                }
            } catch(_:Exception) {
                // A failed reminder must never alter tracking records or crash a boot receiver.
            } finally { pending.finish() }
        }.start()
    }
}
