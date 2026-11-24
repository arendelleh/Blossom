package com.example.blossom

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderPlannerTest {
    private val starts=listOf("2026-07-01","2026-07-29","2026-08-26","2026-09-23")
    private fun periods(dates:List<String> = starts,duration:Long=3)=dates.mapIndexed { index,value -> val start=LocalDate.parse(value); Period(index.toLong(),start,start.plusDays(duration)) }
    private val now=LocalDateTime.of(2026,10,1,12,0)
    private val automatic=ReminderConfig(enabled=true,mode=ReminderMode.ESTIMATE)
    @Test fun onePeriodDoesNotPredictNextMonth() { assertNull(PeriodEstimator.estimate(periods(starts.take(1)))) }
    @Test fun threeStartsAreInsufficient() { assertNull(PeriodEstimator.estimate(periods(starts.take(3)))) }
    @Test fun fourStartsGiveThreeIntervals() { assertEquals(3,PeriodEstimator.estimate(periods())!!.intervals) }
    @Test fun usesStartIntervalsNotBleedingDuration() {
        val expected=LocalDate.of(2026,10,21)
        assertEquals(expected,PeriodEstimator.estimate(periods(duration=3))!!.nextStart)
        assertEquals(expected,PeriodEstimator.estimate(periods(duration=6))!!.nextStart)
    }
    @Test fun recordsCanBeUnsorted() { assertEquals(PeriodEstimator.estimate(periods()),PeriodEstimator.estimate(periods().reversed())) }
    @Test fun ongoingLatestPeriodHasNoEstimate() { val records=periods().toMutableList(); records[3]=records[3].copy(end=null); assertNull(PeriodEstimator.estimate(records)) }
    @Test fun duplicateStartDoesNotCountAsAnotherCycle() { assertNull(PeriodEstimator.estimate(periods(starts.take(3))+periods(starts.take(1)))) }
    @Test fun variableLengthsProduceObservedRange() {
        val estimate=PeriodEstimator.estimate(periods(listOf("2026-07-01","2026-07-26","2026-08-25","2026-09-29")))!!
        assertEquals(LocalDate.of(2026,10,24),estimate.earliest)
        assertEquals(LocalDate.of(2026,11,3),estimate.latest)
        assertEquals(LocalDate.of(2026,10,29),estimate.nextStart)
    }
    @Test fun onlySixRecentIntervalsAreUsed() {
        val first=LocalDate.of(2025,1,1)
        val dates=listOf(first.toString())+(0..6).map { LocalDate.of(2026,1,1).plusDays(it*28L).toString() }
        val estimate=PeriodEstimator.estimate(periods(dates))!!
        assertEquals(6,estimate.intervals); assertEquals(estimate.earliest,estimate.latest)
    }
    @Test fun disabledConfigHasNoAlarm() { assertNull(ReminderPlanner.next(automatic.copy(enabled=false),periods(),now)) }
    @Test fun defaultTimeIsNineAm() { assertEquals(9,ReminderPlanner.next(automatic,periods(),now)!!.dateTime.hour) }
    @Test fun oneDayBeforeChangesReminderNotEstimatedStart() {
        val plan=ReminderPlanner.next(automatic.copy(leadDays=1),periods(),now)!!
        assertEquals(LocalDate.of(2026,10,20),plan.dateTime.toLocalDate()); assertEquals(LocalDate.of(2026,10,21),plan.targetDate)
    }
    @Test fun manualWorksWithoutPeriodRecords() {
        val config=ReminderConfig(true,ReminderMode.MANUAL,LocalDate.of(2026,10,3),14,30)
        assertEquals(LocalDateTime.of(2026,10,3,14,30),ReminderPlanner.next(config,emptyList(),now)!!.dateTime)
    }
    @Test fun manualIgnoresEstimateLeadPreference() {
        val config=ReminderConfig(true,ReminderMode.MANUAL,LocalDate.of(2026,10,3),leadDays=1)
        assertEquals(LocalDate.of(2026,10,3),ReminderPlanner.next(config,emptyList(),now)!!.dateTime.toLocalDate())
    }
    @Test fun missingManualDateCannotSchedule() { assertNull(ReminderPlanner.next(ReminderConfig(enabled=true),emptyList(),now)) }
    @Test fun pastEstimateIsNotRolledForward() { assertNull(ReminderPlanner.next(automatic,periods(),LocalDateTime.of(2026,11,1,9,0))) }
    @Test fun pastTimeTodayCannotSchedule() { assertNull(ReminderPlanner.next(automatic,periods(),LocalDateTime.of(2026,10,21,12,0))) }
    @Test fun previouslyDeliveredDoesNotRepeat() { val plan=ReminderPlanner.next(automatic,periods(),now)!!; assertNull(ReminderPlanner.next(automatic,periods(),now,plan.key)) }
    @Test fun invalidTimeCannotSchedule() { assertNull(ReminderPlanner.candidate(automatic.copy(hour=24),periods())) }
    @Test fun staleAlarmKeyDoesNotDeliver() { assertFalse(ReminderPlanner.mayDeliver(automatic,periods(),"stale",LocalDateTime.of(2026,10,21,10,0),"")) }
    @Test fun validAlarmMayDeliverLaterOnSameDay() { val plan=ReminderPlanner.candidate(automatic,periods())!!; assertTrue(ReminderPlanner.mayDeliver(automatic,periods(),plan.key,plan.dateTime.plusHours(2),"")) }
    @Test fun noDeliveryBeforeItsTime() { val plan=ReminderPlanner.candidate(automatic,periods())!!; assertFalse(ReminderPlanner.mayDeliver(automatic,periods(),plan.key,plan.dateTime.minusMinutes(1),"")) }
    @Test fun noStaleDeliveryOnFollowingDay() { val plan=ReminderPlanner.candidate(automatic,periods())!!; assertFalse(ReminderPlanner.mayDeliver(automatic,periods(),plan.key,plan.dateTime.plusDays(1),"")) }
    @Test fun noDuplicateDelivery() { val plan=ReminderPlanner.candidate(automatic,periods())!!; assertFalse(ReminderPlanner.mayDeliver(automatic,periods(),plan.key,plan.dateTime,plan.key)) }
    @Test fun disablingPreventsDelivery() { val plan=ReminderPlanner.candidate(automatic,periods())!!; assertFalse(ReminderPlanner.mayDeliver(automatic.copy(enabled=false),periods(),plan.key,plan.dateTime,"")) }
    @Test fun newActualDatesChangeTheNextCandidate() {
        val old=ReminderPlanner.candidate(automatic,periods())!!
        val updated=periods()+Period(5,LocalDate.of(2026,10,22),LocalDate.of(2026,10,25))
        val next=ReminderPlanner.candidate(automatic,updated)!!
        assertNotEquals(old.key,next.key); assertTrue(next.targetDate>old.targetDate)
    }
}
