package com.example.blossom

import android.content.Context
import java.time.LocalDate

class ReminderStore(context:Context,name:String="period_reminders") {
    private val preferences=context.applicationContext.getSharedPreferences(name,Context.MODE_PRIVATE)
    fun read()=ReminderConfig(preferences.getBoolean("enabled",false),
        runCatching { ReminderMode.valueOf(preferences.getString("mode","MANUAL")!!) }.getOrDefault(ReminderMode.MANUAL),
        preferences.getString("date",null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        preferences.getInt("hour",9),preferences.getInt("minute",0),preferences.getInt("lead",0))
    fun write(config:ReminderConfig) {
        check(preferences.edit().putBoolean("enabled",config.enabled).putString("mode",config.mode.name)
            .putString("date",config.manualDate?.toString()).putInt("hour",config.hour)
            .putInt("minute",config.minute).putInt("lead",config.leadDays).commit())
    }
    fun deliveredKey()=preferences.getString("delivered","") ?: ""
    fun markDelivered(key:String) { check(preferences.edit().putString("delivered",key).commit()) }
}
