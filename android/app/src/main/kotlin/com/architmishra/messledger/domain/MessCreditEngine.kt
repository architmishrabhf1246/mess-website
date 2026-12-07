package com.architmishra.messledger.domain

import com.architmishra.messledger.model.CreditMetrics
import com.architmishra.messledger.model.FoodItem
import com.architmishra.messledger.model.MealLog
import com.architmishra.messledger.model.MonthHistorySummary
import com.architmishra.messledger.model.MonthRecord
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

object MessCreditEngine {

  fun roundCredits(value: Double): Double {
    if (!value.isFinite()) return 0.0
    return round(value * 100.0) / 100.0
  }

  fun formatCredits(value: Double): String {
    val rounded = roundCredits(value)
    return if (rounded % 1.0 == 0.0) {
      DecimalFormat("#,##0").format(rounded.toLong())
    } else {
      DecimalFormat("#,##0.00").format(rounded)
    }
  }

  fun dateKey(cal: Calendar = Calendar.getInstance()): String {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
  }

  fun monthKey(cal: Calendar = Calendar.getInstance()): String {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    return String.format(Locale.US, "%04d-%02d", y, m)
  }

  fun daysInMonth(year: Int, monthZeroBased: Int): Int {
    val c = Calendar.getInstance()
    c.clear()
    c.set(year, monthZeroBased, 1)
    return c.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun monthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0].toIntOrNull() ?: return monthKey
    val month = (parts[1].toIntOrNull() ?: 1) - 1
    val c = Calendar.getInstance()
    c.clear()
    c.set(year, month, 1)
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.time)
  }

  fun friendlyDate(dateKey: String, now: Calendar = Calendar.getInstance()): String {
    if (dateKey == dateKey(now)) return "Today"
    val parts = dateKey.split("-")
    if (parts.size != 3) return dateKey
    val y = parts[0].toIntOrNull() ?: return dateKey
    val m = (parts[1].toIntOrNull() ?: 1) - 1
    val d = parts[2].toIntOrNull() ?: 1
    val c = Calendar.getInstance()
    c.clear()
    c.set(y, m, d)
    return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(c.time)
  }

  fun monthBounds(monthKey: String): Pair<String, String> {
    val parts = monthKey.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val maxDay = daysInMonth(y, m)
    return String.format(Locale.US, "%04d-%02d-01", y, m + 1) to
      String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, maxDay)
  }

  fun shiftDateInMonth(dateKey: String, deltaDays: Int, activeMonth: String): String {
    val parts = dateKey.split("-")
    if (parts.size != 3) return dateKey
    val y = parts[0].toIntOrNull() ?: return dateKey
    val m = (parts[1].toIntOrNull() ?: 1) - 1
    val d = parts[2].toIntOrNull() ?: 1
    val c = Calendar.getInstance()
    c.clear()
    c.set(y, m, d)
    c.add(Calendar.DAY_OF_MONTH, deltaDays)
    val shifted = dateKey(c)
    val (minDate, maxDate) = monthBounds(activeMonth)
    return when {
      shifted < minDate -> minDate
      shifted > maxDate -> maxDate
      else -> shifted
    }
  }

  fun itemCountForDate(logs: List<MealLog>, itemId: String, dateKey: String): Int =
    logs.count { it.itemId == itemId && it.date == dateKey }

  fun computeMetrics(
    activeMonthRecord: MonthRecord?,
    currentMonthLogs: List<MealLog>,
    now: Calendar = Calendar.getInstance()
  ): CreditMetrics {
    val activeMonthKey = monthKey(now)
    val todayKey = dateKey(now)
    val year = now.get(Calendar.YEAR)
    val monthZero = now.get(Calendar.MONTH)
    val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
    val totalDaysInMonth = daysInMonth(year, monthZero)
    val daysLeftIncludingToday = max(1, totalDaysInMonth - dayOfMonth + 1)
    val daysAfterToday = max(0, totalDaysInMonth - dayOfMonth)

    val quota = roundCredits(activeMonthRecord?.monthlyQuota ?: 0.0)
    val quotaSet = activeMonthRecord?.quotaSetForMonth == true || quota > 0.0
    val totalSpent = roundCredits(currentMonthLogs.sumOf { roundCredits(it.rate) })
    val spentToday = roundCredits(
      currentMonthLogs.filter { it.date == todayKey }.sumOf { roundCredits(it.rate) }
    )
    val remaining = roundCredits(quota - totalSpent)

    val dailyAllowanceLive =
      if (remaining > 0.0) roundCredits(remaining / daysLeftIncludingToday) else 0.0

    val remainingAtStartOfToday = roundCredits(remaining + spentToday)
    val todayAllowance =
      if (remainingAtStartOfToday > 0.0) {
        roundCredits(remainingAtStartOfToday / daysLeftIncludingToday)
      } else {
        0.0
      }
    val remainingForToday = roundCredits(todayAllowance - spentToday)
    val perDayAfterToday =
      if (daysAfterToday > 0 && remaining > 0.0) roundCredits(remaining / daysAfterToday) else 0.0

    val spentPercent =
      if (quota > 0.0) min(1f, (totalSpent / quota).toFloat().coerceAtLeast(0f)) else 0f

    return CreditMetrics(
      todayKey = todayKey,
      monthKey = activeMonthKey,
      monthLabel = monthLabel(activeMonthKey),
      dayOfMonth = dayOfMonth,
      totalDaysInMonth = totalDaysInMonth,
      daysLeftIncludingToday = daysLeftIncludingToday,
      daysAfterToday = daysAfterToday,
      quota = quota,
      quotaSetForMonth = quotaSet,
      totalSpent = totalSpent,
      spentToday = spentToday,
      remaining = remaining,
      dailyAllowanceLive = dailyAllowanceLive,
      todayAllowance = todayAllowance,
      remainingForToday = remainingForToday,
      perDayAfterToday = perDayAfterToday,
      spentPercent = spentPercent,
      isOverBudget = remaining < 0.0,
      mealCountThisMonth = currentMonthLogs.size
    )
  }

  fun computePastMonths(
    activeMonthKey: String,
    months: List<MonthRecord>,
    allLogs: List<MealLog>
  ): List<MonthHistorySummary> {
    val logsByMonth = allLogs.groupBy { log ->
      if (log.monthKey.isNotBlank()) log.monthKey else log.date.take(7)
    }
    val allKeys = (months.map { it.monthKey } + logsByMonth.keys)
      .distinct()
      .filter { it.isNotBlank() && it < activeMonthKey }
      .sortedDescending()

    return allKeys.mapNotNull { mk ->
      val rec = months.firstOrNull { it.monthKey == mk }
      val mLogs = logsByMonth[mk].orEmpty()
      val quota = roundCredits(rec?.monthlyQuota ?: 0.0)
      val spent = roundCredits(mLogs.sumOf { roundCredits(it.rate) })
      if (quota == 0.0 && rec?.quotaSetForMonth != true && mLogs.isEmpty()) {
        null
      } else {
        MonthHistorySummary(
          monthKey = mk,
          monthLabel = monthLabel(mk),
          quota = quota,
          spent = spent,
          remaining = roundCredits(quota - spent),
          mealCount = mLogs.size
        )
      }
    }
  }

  fun isoNow(date: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(date)
}
