package com.example.blossom
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate
class PeriodDurationTest {
    @Test fun sameDayIsOneDay() { val date=LocalDate.of(2026,10,1); assertEquals(1L,PeriodRules.duration(Period(start=date,end=date))) }
    @Test fun countsBothEndpoints() { assertEquals(5L,PeriodRules.duration(Period(start=LocalDate.of(2026,10,1),end=LocalDate.of(2026,10,5)))) }
    @Test fun ongoingHasNoCompletedDuration() { assertNull(PeriodRules.duration(Period(start=LocalDate.of(2026,10,1),end=null))) }
}
