package com.example.blossom

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    private const val channelId="blossom_checkins"
    private const val alarmId=4001
    private const val notificationId=4002
    const val action="com.example.blossom.PERIOD_REMINDER"
    fun ensureChannel(context:Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channelId,context.getString(R.string.reminder_channel),NotificationManager.IMPORTANCE_DEFAULT).apply {
                description=context.getString(R.string.reminder_channel_description)
                lockscreenVisibility=Notification.VISIBILITY_PRIVATE
            })
    }
    fun canNotify(context:Context):Boolean {
        if(Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return false
        val manager=context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() && manager.getNotificationChannel(channelId)?.importance!=NotificationManager.IMPORTANCE_NONE
    }
    private fun pending(context:Context,key:String="")=PendingIntent.getBroadcast(context,alarmId,
        Intent(context,ReminderReceiver::class.java).setAction(action).putExtra("reminder_key",key),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Uses inexact alarms: no exact-alarm access is requested for a non-urgent check-in. */
    @Synchronized fun refresh(context:Context,periods:List<Period>):Boolean {
        val alarm=context.getSystemService(AlarmManager::class.java)
        alarm.cancel(pending(context))
        val store=ReminderStore(context)
        val next=ReminderPlanner.next(store.read(),periods,LocalDateTime.now(),store.deliveredKey()) ?: return false
        ensureChannel(context)
        if(!canNotify(context)) return false
        return try {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),pending(context,next.key))
            true
        } catch(_:SecurityException) { false }
    }
    fun clearNotification(context:Context) { context.getSystemService(NotificationManager::class.java).cancel(notificationId) }
    @Synchronized fun deliver(context:Context,periods:List<Period>,key:String):Boolean {
        val store=ReminderStore(context)
        if(!ReminderPlanner.mayDeliver(store.read(),periods,key,LocalDateTime.now(),store.deliveredKey())) return false
        ensureChannel(context)
        if(!canNotify(context)) return false
        val open=PendingIntent.getActivity(context,alarmId,Intent(context,ReminderActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification=Notification.Builder(context,channelId)
            .setSmallIcon(R.drawable.ic_notification_flower)
            .setContentTitle(context.getString(R.string.reminder_notification_title))
            .setContentText(context.getString(R.string.reminder_notification_body))
            .setContentIntent(open).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE)
            .setCategory(Notification.CATEGORY_REMINDER).build()
        return try {
            context.getSystemService(NotificationManager::class.java).notify(notificationId,notification)
            store.markDelivered(key); true
        } catch(_:SecurityException) { false }
    }
}
