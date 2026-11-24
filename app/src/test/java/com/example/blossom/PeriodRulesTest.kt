package com.example.blossom

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PeriodRulesTest {
    private val today=LocalDate.of(2026,11,12)
    private fun p(id:Long=-1,start:String="2026-10-01",end:String?="2026-10-05") = Period(id,LocalDate.parse(start),end?.let(LocalDate::parse))
    @Test fun validClosedPeriod() { assertNull(PeriodRules.validate(p(),emptyList(),today)) }
    @Test fun ongoingAllowed() { assertNull(PeriodRules.validate(p(end=null),emptyList(),today)) }
    @Test fun futureStartRejected() { assertNotNull(PeriodRules.validate(p(start="2026-11-13",end=null),emptyList(),today)) }
    @Test fun futureEndRejected() { assertNotNull(PeriodRules.validate(p(end="2026-11-13"),emptyList(),today)) }
    @Test fun reversedDatesRejected() { assertNotNull(PeriodRules.validate(p(end="2026-09-30"),emptyList(),today)) }
    @Test fun overlapRejected() { assertNotNull(PeriodRules.validate(p(),listOf(p(1)),today)) }
    @Test fun sharedBoundaryRejected() { assertNotNull(PeriodRules.validate(p(start="2026-10-05",end="2026-10-08"),listOf(p(1)),today)) }
    @Test fun adjacentDatesAllowed() { assertNull(PeriodRules.validate(p(start="2026-10-06",end="2026-10-08"),listOf(p(1)),today)) }
    @Test fun editingSameRecordAllowed() { assertNull(PeriodRules.validate(p(1),listOf(p(1)),today)) }
    @Test fun secondOngoingRejected() { assertNotNull(PeriodRules.validate(p(start="2026-11-01",end=null),listOf(p(1,end=null)),today)) }
    @Test fun noCycleWithoutTwoStarts() { assertNull(PeriodRules.averageCycle(listOf(p()))) }
    @Test fun cycleSortedByDate() { assertEquals(31L,PeriodRules.averageCycle(listOf(p(start="2026-11-01",end=null),p()))) }
}
