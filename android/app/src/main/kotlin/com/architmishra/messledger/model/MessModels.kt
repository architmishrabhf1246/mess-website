package com.architmishra.messledger.model

import kotlinx.serialization.Serializable

enum class MealCategory(val label: String) {
  Breakfast("Breakfast"),
  Lunch("Lunch"),
  Snacks("Snacks"),
  Dinner("Dinner"),
  Beverage("Beverage"),
  Extra("Extra");

  companion object {
    fun fromLabel(raw: String?): MealCategory =
      entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: Extra
  }
}

@Serializable
data class FoodItem(
  val id: String = "",
  val name: String = "",
  val rate: Double = 0.0,
  val category: String = MealCategory.Extra.label,
  val createdAt: String = "",
  val updatedAt: String = ""
)

@Serializable
data class MealLog(
  val id: String = "",
  val itemId: String = "",
  val name: String = "",
  val rate: Double = 0.0,
  val category: String = MealCategory.Extra.label,
  val date: String = "",
  val monthKey: String = "",
  val timestamp: String = ""
)

@Serializable
data class MonthRecord(
  val monthKey: String = "",
  val monthlyQuota: Double = 0.0,
  val quotaSetForMonth: Boolean = false,
  val updatedAt: String = ""
)

data class MonthHistorySummary(
  val monthKey: String,
  val monthLabel: String,
  val quota: Double,
  val spent: Double,
  val remaining: Double,
  val mealCount: Int
)

data class CreditMetrics(
  val todayKey: String,
  val monthKey: String,
  val monthLabel: String,
  val dayOfMonth: Int,
  val totalDaysInMonth: Int,
  val daysLeftIncludingToday: Int,
  val daysAfterToday: Int,
  val quota: Double,
  val quotaSetForMonth: Boolean,
  val totalSpent: Double,
  val spentToday: Double,
  val remaining: Double,
  val dailyAllowanceLive: Double,
  val todayAllowance: Double,
  val remainingForToday: Double,
  val perDayAfterToday: Double,
  val spentPercent: Float,
  val isOverBudget: Boolean,
  val mealCountThisMonth: Int
)
