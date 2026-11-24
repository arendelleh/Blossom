package com.example.blossom

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

data class PeriodEstimate(val nextStart:LocalDate,val earliest:LocalDate,val latest:LocalDate,
    val lastStart:LocalDate,val intervals:Int)

/** Descriptive extrapolation only. This never classifies cycles as regular or irregular. */
object PeriodEstimator {
    fun estimate(periods:List<Period>):PeriodEstimate? {
        val ordered=periods.sortedBy { it.start }.distinctBy { it.start }.takeLast(7)
        if(ordered.size<4 || ordered.last().end==null) return null
        val lengths=ordered.zipWithNext { a,b -> ChronoUnit.DAYS.between(a.start,b.start) }
        val last=ordered.last().start
        return PeriodEstimate(last.plusDays(lengths.average().roundToLong()),last.plusDays(lengths.min()),
            last.plusDays(lengths.max()),last,lengths.size)
    }
}

enum class ReminderMode { ESTIMATE, MANUAL }
data class ReminderConfig(val enabled:Boolean=false,val mode:ReminderMode=ReminderMode.MANUAL,
    val manualDate:LocalDate?=null,val hour:Int=9,val minute:Int=0,val leadDays:Int=0)
data class ReminderCandidate(val dateTime:LocalDateTime,val targetDate:LocalDate,val key:String)

object ReminderPlanner {
    fun candidate(config:ReminderConfig,periods:List<Period>):ReminderCandidate? {
        if(config.hour !in 0..23 || config.minute !in 0..59 || config.leadDays !in 0..1) return null
        val estimate=if(config.mode==ReminderMode.ESTIMATE) PeriodEstimator.estimate(periods) ?: return null else null
        val date=estimate?.nextStart ?: config.manualDate ?: return null
        val reminderDate=if(config.mode==ReminderMode.ESTIMATE) date.minusDays(config.leadDays.toLong()) else date
        val time=LocalDateTime.of(reminderDate,LocalTime.of(config.hour,config.minute))
        return ReminderCandidate(time,date,"${config.mode}|${estimate?.lastStart ?: "manual"}|$time|$date")
    }
    fun next(config:ReminderConfig,periods:List<Period>,now:LocalDateTime,deliveredKey:String=""):ReminderCandidate? {
        if(!config.enabled) return null
        val plan=candidate(config,periods) ?: return null
        return plan.takeIf { it.dateTime>now && it.key!=deliveredKey }
    }
    fun mayDeliver(config:ReminderConfig,periods:List<Period>,key:String,now:LocalDateTime,deliveredKey:String):Boolean {
        if(!config.enabled || key==deliveredKey) return false
        val current=candidate(config,periods) ?: return false
        return current.key==key && now>=current.dateTime && now.toLocalDate()==current.dateTime.toLocalDate()
    }
}
