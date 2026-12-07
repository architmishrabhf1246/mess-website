package com.architmishra.messledger.domain

import com.architmishra.messledger.model.MealLog
import com.architmishra.messledger.model.MonthRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MessCreditEngineTest {

  private fun cal(year: Int, monthOneBased: Int, day: Int): Calendar =
    Calendar.getInstance().apply {
      clear()
      set(year, monthOneBased - 1, day, 10, 0, 0)
    }

  @Test
  fun resetsCreditsOnFirstOfMonthWhilePreservingPastHistory() {
    val dec7 = cal(2026, 12, 7)
    val decMonth = MonthRecord("2026-12", monthlyQuota = 3100.0, quotaSetForMonth = true)
    val decLogs = listOf(
      MealLog("l1", "i1", "Lunch", 100.0, "Lunch", "2026-12-07", "2026-12", "2026-12-07T12:00:00Z"),
      MealLog("l2", "i2", "Chai", 25.0, "Beverage", "2026-12-07", "2026-12", "2026-12-07T17:00:00Z")
    )

    val decMetrics = MessCreditEngine.computeMetrics(decMonth, decLogs, dec7)
    assertEquals(2975.0, decMetrics.remaining, 0.001)
    assertEquals(25, decMetrics.daysLeftIncludingToday) // Dec 7..31 = 25 days
    assertEquals(119.0, decMetrics.dailyAllowanceLive, 0.001) // 2975 / 25 = 119

    // Move to Jan 1st -> no MonthRecord for 2027-01 yet -> quota resets to 0
    val jan1 = cal(2027, 1, 1)
    val janMetrics = MessCreditEngine.computeMetrics(null, emptyList(), jan1)
    assertEquals("2027-01", janMetrics.monthKey)
    assertEquals(0.0, janMetrics.quota, 0.001)
    assertEquals(0.0, janMetrics.remaining, 0.001)
    assertFalse(janMetrics.quotaSetForMonth)
    assertEquals(31, janMetrics.daysLeftIncludingToday)

    val past = MessCreditEngine.computePastMonths("2027-01", listOf(decMonth), decLogs)
    assertEquals(1, past.size)
    assertEquals("2026-12", past[0].monthKey)
    assertEquals(125.0, past[0].spent, 0.001)
    assertEquals(2975.0, past[0].remaining, 0.001)
  }

  @Test
  fun countsMultipleServingsAndHandlesLeapYearAndOverspending() {
    val feb28Leap = cal(2024, 2, 28)
    val febMonth = MonthRecord("2024-02", monthlyQuota = 200.0, quotaSetForMonth = true)
    val logs = listOf(
      MealLog("l1", "chai", "Masala Chai", 20.0, "Beverage", "2024-02-28", "2024-02", "t1"),
      MealLog("l2", "chai", "Masala Chai", 20.0, "Beverage", "2024-02-28", "2024-02", "t2")
    )
    assertEquals(2, MessCreditEngine.itemCountForDate(logs, "chai", "2024-02-28"))

    var metrics = MessCreditEngine.computeMetrics(febMonth, logs, feb28Leap)
    assertEquals(2, metrics.daysLeftIncludingToday) // Feb 28 & 29
    assertEquals(160.0, metrics.remaining, 0.001)
    assertEquals(80.0, metrics.dailyAllowanceLive, 0.001)

    // Overspending
    val overLogs = logs + MealLog("l3", "feast", "Dinner", 250.0, "Dinner", "2024-02-28", "2024-02", "t3")
    metrics = MessCreditEngine.computeMetrics(febMonth, overLogs, feb28Leap)
    assertEquals(-90.0, metrics.remaining, 0.001)
    assertTrue(metrics.isOverBudget)
    assertEquals(0.0, metrics.dailyAllowanceLive, 0.001)
  }
}
