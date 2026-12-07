package com.architmishra.messledger.ui

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.architmishra.messledger.domain.MessCreditEngine
import com.architmishra.messledger.model.FoodItem
import com.architmishra.messledger.model.MealCategory
import com.architmishra.messledger.model.MealLog
import com.architmishra.messledger.model.MonthHistorySummary
import com.architmishra.messledger.ui.theme.MessAccent
import com.architmishra.messledger.ui.theme.MessAccentSoft
import com.architmishra.messledger.ui.theme.MessAmber
import com.architmishra.messledger.ui.theme.MessAmberBorder
import com.architmishra.messledger.ui.theme.MessAmberSoft
import com.architmishra.messledger.ui.theme.MessAmberText
import com.architmishra.messledger.ui.theme.MessBg
import com.architmishra.messledger.ui.theme.MessBorder
import com.architmishra.messledger.ui.theme.MessBorderStrong
import com.architmishra.messledger.ui.theme.MessCheckedBg
import com.architmishra.messledger.ui.theme.MessCheckedBorder
import com.architmishra.messledger.ui.theme.MessDanger
import com.architmishra.messledger.ui.theme.MessDangerBorder
import com.architmishra.messledger.ui.theme.MessDangerSoft
import com.architmishra.messledger.ui.theme.MessLedgerTheme
import com.architmishra.messledger.ui.theme.MessPillBg
import com.architmishra.messledger.ui.theme.MessSurface
import com.architmishra.messledger.ui.theme.MessSurfaceSubtle
import com.architmishra.messledger.ui.theme.MessText
import com.architmishra.messledger.ui.theme.MessTextMuted
import com.architmishra.messledger.ui.theme.MessTrackBg
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val ITEMS_PER_PAGE = 3

@Composable
fun MessDashboardScreen(
  uiState: MessUiState,
  onSaveQuota: (String) -> Unit,
  onToggleQuotaEditor: (Boolean) -> Unit,
  onDismissRolloverBanner: () -> Unit,
  onAddFoodItem: (String, String, MealCategory, Boolean, Int) -> Unit,
  onUpdateFoodItem: (String, String, String, MealCategory) -> Unit,
  onDeleteFoodItem: (FoodItem) -> Unit,
  onToggleMealChecked: (FoodItem, Boolean) -> Unit,
  onIncrementMeal: (FoodItem) -> Unit,
  onDecrementMeal: (FoodItem) -> Unit,
  onRemoveLog: (MealLog) -> Unit,
  onShiftDate: (Int) -> Unit,
  onSelectToday: () -> Unit,
  onSetDate: (String) -> Unit,
  onSearchChange: (String) -> Unit,
  onCategoryChange: (String) -> Unit,
  onLogScopeChange: (LogScope) -> Unit,
  onSignOut: () -> Unit,
  onClearToast: () -> Unit
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val context = LocalContext.current

  var showHistoryDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<FoodItem?>(null) }

  LaunchedEffect(uiState.toastMessage) {
    val msg = uiState.toastMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      onClearToast()
    }
  }

  val metrics = uiState.metrics
  val filteredItems = remember(uiState.foodItems, uiState.selectedCategory, uiState.searchQuery) {
    val q = uiState.searchQuery.trim()
    uiState.foodItems.filter { item ->
      val catOk = uiState.selectedCategory == "All" || item.category == uiState.selectedCategory
      val qOk = q.isEmpty() || item.name.contains(q, ignoreCase = true)
      catOk && qOk
    }
  }

  val visibleLogs = remember(uiState.currentMonthLogs, uiState.logScope, uiState.selectedDate) {
    if (uiState.logScope == LogScope.DAY) {
      uiState.currentMonthLogs.filter { it.date == uiState.selectedDate }
    } else {
      uiState.currentMonthLogs
    }
  }

  Scaffold(
    containerColor = MessBg,
    topBar = {
      PinnedTopBar(
        monthInfo = "${metrics.monthLabel} • Day ${metrics.dayOfMonth}/${metrics.totalDaysInMonth}",
        pastCount = uiState.pastMonths.size,
        onHistoryClick = { showHistoryDialog = true },
        onSignOutClick = onSignOut
      )
    },
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
  ) { innerPadding ->
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .imePadding(),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. User Account Chip
      item {
        UserAccountBanner(
          userName = uiState.userName,
          userEmail = uiState.userEmail,
          onSignOutClick = onSignOut
        )
      }

      // 2. 1st-of-month reset banner
      if (!metrics.quotaSetForMonth && !uiState.rolloverBannerDismissed) {
        item {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MessAmberSoft,
            border = BorderStroke(1.dp, MessAmberBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "New Month Reset: Credits automatically reset to 0 on the 1st. Your saved food items carried forward — enter this month's quota below.",
                color = MessAmberText,
                fontSize = 13.sp,
                lineHeight = 18.sp
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
              ) {
                OutlinedButton(
                  onClick = onDismissRolloverBanner,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MessAmberBorder),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.height(32.dp)
                ) {
                  Text("Dismiss", color = MessAmberText, fontSize = 12.sp)
                }
              }
            }
          }
        }
      }

      // 3. Remaining Credits & Quota Card
      item {
        RemainingCreditsCard(
          metrics = metrics,
          quotaEditorOpen = uiState.quotaEditorExpanded,
          onToggleQuotaEditor = onToggleQuotaEditor,
          onSaveQuota = onSaveQuota
        )
      }

      // 4. Daily Allowance Card
      item {
        DailyAllowanceCard(metrics = metrics)
      }

      // 5. This Month Summary Card
      item {
        MonthSummaryCard(
          metrics = metrics,
          savedItemsCount = uiState.foodItems.size
        )
      }

      // 6. Meal Checklist Card (3 items per swipeable page + quantity stepper)
      item {
        MealChecklistCard(
          metrics = metrics,
          selectedDate = uiState.selectedDate,
          searchQuery = uiState.searchQuery,
          selectedCategory = uiState.selectedCategory,
          allItemsCount = uiState.foodItems.size,
          filteredItems = filteredItems,
          currentMonthLogs = uiState.currentMonthLogs,
          onJumpToAdd = {
            scope.launch { listState.animateScrollToItem(6) }
          },
          onPrevDate = { onShiftDate(-1) },
          onNextDate = { onShiftDate(1) },
          onSelectToday = onSelectToday,
          onPickDate = {
            val parts = uiState.selectedDate.split("-")
            val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
            val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
            val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
            val picker = DatePickerDialog(
              context,
              { _, py, pm, pd ->
                val picked = String.format(java.util.Locale.US, "%04d-%02d-%02d", py, pm + 1, pd)
                onSetDate(picked)
              },
              y,
              m,
              d
            )
            val (minStr, maxStr) = MessCreditEngine.monthBounds(metrics.monthKey)
            fun toMillis(dateStr: String): Long {
              val p = dateStr.split("-")
              val c = Calendar.getInstance()
              c.clear()
              c.set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
              return c.timeInMillis
            }
            picker.datePicker.minDate = toMillis(minStr)
            picker.datePicker.maxDate = toMillis(maxStr)
            picker.show()
          },
          onSearchChange = onSearchChange,
          onCategoryChange = onCategoryChange,
          onToggleMealChecked = onToggleMealChecked,
          onIncrementMeal = onIncrementMeal,
          onDecrementMeal = onDecrementMeal,
          onEditItem = { editingItem = it },
          onDeleteItem = onDeleteFoodItem
        )
      }

      // 7. Add Food Item Card
      item {
        AddFoodItemCard(
          selectedDate = uiState.selectedDate,
          todayKey = metrics.todayKey,
          onAddFoodItem = onAddFoodItem
        )
      }

      // 8. Meal Log Card
      item {
        MealLogCard(
          monthLabel = metrics.monthLabel,
          selectedDate = uiState.selectedDate,
          todayKey = metrics.todayKey,
          logScope = uiState.logScope,
          logs = visibleLogs,
          onScopeChange = onLogScopeChange,
          onRemoveLog = onRemoveLog
        )
      }
    }
  }

  // Edit Item Dialog
  editingItem?.let { item ->
    EditItemDialog(
      item = item,
      onDismiss = { editingItem = null },
      onSave = { name, rateText, cat ->
        onUpdateFoodItem(item.id, name, rateText, cat)
        editingItem = null
      }
    )
  }

  // Past Months History Dialog
  if (showHistoryDialog) {
    PastMonthsDialog(
      pastMonths = uiState.pastMonths,
      onDismiss = { showHistoryDialog = false }
    )
  }
}

@Composable
private fun PinnedTopBar(
  monthInfo: String,
  pastCount: Int,
  onHistoryClick: () -> Unit,
  onSignOutClick: () -> Unit
) {
  Surface(
    color = MessSurface,
    shadowElevation = 2.dp
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MessAccent),
          contentAlignment = Alignment.Center
        ) {
          Text("M", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "MessLedger",
            color = MessText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            maxLines = 1
          )
          Text(
            text = monthInfo,
            color = MessTextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        OutlinedButton(
          onClick = onHistoryClick,
          shape = RoundedCornerShape(9.dp),
          border = BorderStroke(1.dp, MessBorder),
          contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
          modifier = Modifier.height(34.dp)
        ) {
          Icon(
            imageVector = Icons.Default.History,
            contentDescription = "Past Months",
            tint = MessText,
            modifier = Modifier.size(16.dp)
          )
          if (pastCount > 0) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(pastCount.toString(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MessAccent)
          }
        }

        OutlinedButton(
          onClick = onSignOutClick,
          shape = RoundedCornerShape(9.dp),
          border = BorderStroke(1.dp, MessDangerBorder),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MessDangerSoft,
            contentColor = MessDanger
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          modifier = Modifier.height(34.dp)
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Log Out",
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text("Log Out", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
      }
      HorizontalDivider(color = MessBorder)
    }
  }
}

@Composable
private fun UserAccountBanner(
  userName: String,
  userEmail: String,
  onSignOutClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MessSurface,
    border = BorderStroke(1.dp, MessBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(MessAccentSoft),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = (userName.ifBlank { userEmail }).take(1).uppercase(),
          color = MessAccent,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = userName,
          color = MessText,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "$userEmail • Cloud Synced",
          color = MessTextMuted,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        text = "Switch",
        color = MessAccent,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .clickable { onSignOutClick() }
          .padding(horizontal = 8.dp, vertical = 4.dp)
      )
    }
  }
}

@Composable
private fun MessCard(
  modifier: Modifier = Modifier,
  topStripeColor: Color? = null,
  borderColor: Color = MessBorder,
  backgroundColor: Color = MessSurface,
  content: @Composable () -> Unit
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = backgroundColor,
    border = BorderStroke(1.dp, borderColor),
    shadowElevation = 1.dp
  ) {
    Column {
      if (topStripeColor != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(topStripeColor)
        )
      }
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        content()
      }
    }
  }
}

@Composable
private fun RemainingCreditsCard(
  metrics: com.architmishra.messledger.model.CreditMetrics,
  quotaEditorOpen: Boolean,
  onToggleQuotaEditor: (Boolean) -> Unit,
  onSaveQuota: (String) -> Unit
) {
  var quotaText by remember(metrics.quota, quotaEditorOpen) {
    mutableStateOf(if (metrics.quotaSetForMonth) MessCreditEngine.formatCredits(metrics.quota).replace(",", "") else "")
  }

  val isOver = metrics.isOverBudget
  val fillRatio = metrics.spentPercent.coerceIn(0f, 1f)
  val barColor = when {
    isOver || fillRatio >= 0.95f -> MessDanger
    fillRatio >= 0.75f -> MessAmber
    else -> MessAccent
  }

  MessCard(
    topStripeColor = if (isOver) MessDanger else MessAccent,
    borderColor = if (isOver) MessDangerBorder else MessBorder
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "REMAINING CREDITS",
        color = MessTextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
      )
      Text(
        text = if (quotaEditorOpen) {
          if (metrics.quotaSetForMonth) "Cancel" else "Enter Quota"
        } else {
          "Edit Quota"
        },
        color = MessAccent,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable { onToggleQuotaEditor(!quotaEditorOpen) }
      )
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = MessCreditEngine.formatCredits(metrics.remaining),
        color = if (isOver) MessDanger else MessText,
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "credits",
        color = MessTextMuted,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 4.dp)
      )
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(CircleShape)
        .background(MessTrackBg)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(fillRatio)
          .height(8.dp)
          .clip(CircleShape)
          .background(barColor)
      )
    }

    val usedPct = if (metrics.quota > 0.0) {
      ((metrics.totalSpent / metrics.quota) * 100.0).roundToInt()
    } else 0
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = "Quota: ${MessCreditEngine.formatCredits(metrics.quota)}",
        color = MessTextMuted,
        fontSize = 13.sp,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "Used: $usedPct%",
        color = MessTextMuted,
        fontSize = 13.sp,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
    }

    AnimatedVisibility(visible = quotaEditorOpen) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalDivider(color = MessBorder)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = quotaText,
            onValueChange = { quotaText = it },
            placeholder = { Text("Quota (e.g. 3000)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MessAccent,
              unfocusedBorderColor = MessBorderStrong,
              focusedContainerColor = MessSurface,
              unfocusedContainerColor = MessSurfaceSubtle
            ),
            modifier = Modifier.weight(1f)
          )
          Button(
            onClick = { onSaveQuota(quotaText) },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MessAccent),
            modifier = Modifier.height(52.dp)
          ) {
            Text("Save", color = Color.White, fontWeight = FontWeight.SemiBold)
          }
        }
        Text(
          text = if (metrics.quotaSetForMonth) {
            "Resets automatically to 0 on the 1st of next month."
          } else {
            "Credits are 0 for the new month — enter your quota to begin."
          },
          color = MessTextMuted,
          fontSize = 12.sp
        )
      }
    }
  }
}

@Composable
private fun DailyAllowanceCard(metrics: com.architmishra.messledger.model.CreditMetrics) {
  val dayWord = if (metrics.daysLeftIncludingToday == 1) "day" else "days"
  MessCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "DAILY ALLOWANCE",
        color = MessTextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
      )
      Surface(shape = CircleShape, color = MessAccentSoft) {
        Text(
          text = "${metrics.daysLeftIncludingToday} $dayWord left",
          color = MessAccent,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
      }
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = MessCreditEngine.formatCredits(metrics.dailyAllowanceLive),
        color = MessText,
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "/ day",
        color = MessTextMuted,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 4.dp)
      )
    }

    Text(
      text = "${MessCreditEngine.formatCredits(max(0.0, metrics.remaining))} ÷ ${metrics.daysLeftIncludingToday} $dayWord left (incl. today)",
      color = MessTextMuted,
      fontSize = 13.sp,
      style = TextStyle(fontFeatureSettings = "tnum")
    )

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MessSurfaceSubtle,
      border = BorderStroke(1.dp, MessBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        PaceRow("Today's share", MessCreditEngine.formatCredits(metrics.todayAllowance), MessText)
        PaceRow("Spent today", MessCreditEngine.formatCredits(metrics.spentToday), MessText)
        HorizontalDivider(color = MessBorder)
        val overToday = metrics.remainingForToday < 0.0
        PaceRow(
          label = if (overToday) "Over today's share" else "Left for today",
          value = MessCreditEngine.formatCredits(abs(metrics.remainingForToday)),
          valueColor = when {
            overToday -> MessDanger
            metrics.quota > 0.0 -> MessAccent
            else -> MessText
          },
          boldLabel = true
        )
      }
    }
  }
}

@Composable
private fun PaceRow(
  label: String,
  value: String,
  valueColor: Color,
  boldLabel: Boolean = false
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      text = label,
      color = if (boldLabel) MessText else MessTextMuted,
      fontSize = 13.sp,
      fontWeight = if (boldLabel) FontWeight.SemiBold else FontWeight.Normal
    )
    Text(
      text = value,
      color = valueColor,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
      style = TextStyle(fontFeatureSettings = "tnum")
    )
  }
}

@Composable
private fun MonthSummaryCard(
  metrics: com.architmishra.messledger.model.CreditMetrics,
  savedItemsCount: Int
) {
  MessCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "THIS MONTH",
        color = MessTextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
      )
      Surface(shape = CircleShape, color = MessPillBg) {
        Text(
          text = metrics.monthLabel,
          color = MessTextMuted,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
      }
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = MessCreditEngine.formatCredits(metrics.totalSpent),
        color = MessText,
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "spent",
        color = MessTextMuted,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 3.dp)
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      SummaryStatTile(
        label = "Meals Checked",
        value = metrics.mealCountThisMonth.toString(),
        modifier = Modifier.weight(1f)
      )
      SummaryStatTile(
        label = "Saved Items",
        value = savedItemsCount.toString(),
        modifier = Modifier.weight(1f)
      )
      SummaryStatTile(
        label = "After Today / Day",
        value = if (metrics.daysAfterToday > 0) {
          MessCreditEngine.formatCredits(metrics.perDayAfterToday)
        } else {
          "Last day"
        },
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun SummaryStatTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MessSurfaceSubtle,
    border = BorderStroke(1.dp, MessBorder)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(text = label, color = MessTextMuted, fontSize = 11.sp, lineHeight = 14.sp)
      Text(
        text = value,
        color = MessText,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
    }
  }
}

@Composable
private fun MealChecklistCard(
  metrics: com.architmishra.messledger.model.CreditMetrics,
  selectedDate: String,
  searchQuery: String,
  selectedCategory: String,
  allItemsCount: Int,
  filteredItems: List<FoodItem>,
  currentMonthLogs: List<MealLog>,
  onJumpToAdd: () -> Unit,
  onPrevDate: () -> Unit,
  onNextDate: () -> Unit,
  onSelectToday: () -> Unit,
  onPickDate: () -> Unit,
  onSearchChange: (String) -> Unit,
  onCategoryChange: (String) -> Unit,
  onToggleMealChecked: (FoodItem, Boolean) -> Unit,
  onIncrementMeal: (FoodItem) -> Unit,
  onDecrementMeal: (FoodItem) -> Unit,
  onEditItem: (FoodItem) -> Unit,
  onDeleteItem: (FoodItem) -> Unit
) {
  val (minDate, maxDate) = MessCreditEngine.monthBounds(metrics.monthKey)
  val pages = remember(filteredItems) { filteredItems.chunked(ITEMS_PER_PAGE) }
  val pageCount = max(1, pages.size)
  val pagerState = rememberPagerState(pageCount = { pageCount })
  val scope = rememberCoroutineScope()

  LaunchedEffect(selectedCategory, searchQuery, filteredItems.size) {
    if (pagerState.currentPage >= pageCount) {
      pagerState.scrollToPage(max(0, pageCount - 1))
    }
  }

  MessCard {
    // Title + Quick + Add button
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Meal Checklist", color = MessText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
          text = "Check a box or tap + for multiple servings.",
          color = MessTextMuted,
          fontSize = 12.sp
        )
      }
      Button(
        onClick = onJumpToAdd,
        shape = RoundedCornerShape(9.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MessAccent),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.height(34.dp)
      ) {
        Text("+ Add", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    // Date controls
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      OutlinedButton(
        onClick = onPrevDate,
        enabled = selectedDate > minDate,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, MessBorder),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(40.dp)
      ) {
        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous day", tint = MessText)
      }

      Surface(
        shape = RoundedCornerShape(9.dp),
        color = MessSurfaceSubtle,
        border = BorderStroke(1.dp, MessBorderStrong),
        modifier = Modifier
          .weight(1f)
          .height(40.dp)
          .clickable { onPickDate() }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "${MessCreditEngine.friendlyDate(selectedDate)} ($selectedDate)",
            color = MessText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp)
          )
        }
      }

      OutlinedButton(
        onClick = onNextDate,
        enabled = selectedDate < maxDate,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, MessBorder),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(40.dp)
      ) {
        Icon(Icons.Default.ChevronRight, contentDescription = "Next day", tint = MessText)
      }

      OutlinedButton(
        onClick = onSelectToday,
        enabled = selectedDate != metrics.todayKey,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, MessBorder),
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier.height(40.dp)
      ) {
        Text("Today", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    // Search
    OutlinedTextField(
      value = searchQuery,
      onValueChange = {
        onSearchChange(it)
        scope.launch { pagerState.scrollToPage(0) }
      },
      placeholder = { Text("Search food items...") },
      singleLine = true,
      shape = RoundedCornerShape(10.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MessAccent,
        unfocusedBorderColor = MessBorderStrong,
        focusedContainerColor = MessSurface,
        unfocusedContainerColor = MessSurfaceSubtle
      ),
      modifier = Modifier.fillMaxWidth()
    )

    // Horizontal category filter pills
    val categories = listOf("All") + MealCategory.entries.map { it.label }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      categories.forEach { cat ->
        val active = selectedCategory == cat
        Surface(
          shape = CircleShape,
          color = if (active) MessAccent else MessSurfaceSubtle,
          border = BorderStroke(1.dp, if (active) MessAccent else MessBorder),
          modifier = Modifier.clickable {
            onCategoryChange(cat)
            scope.launch { pagerState.scrollToPage(0) }
          }
        ) {
          Text(
            text = cat,
            color = if (active) Color.White else MessTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
          )
        }
      }
    }

    // 3-items-per-swipeable-page HorizontalPager
    if (allItemsCount == 0) {
      EmptyStateBox(
        title = "No food items added yet",
        subtitle = "Add a meal and its rate in \"Add Food Item\" below — once added, just check its box or tap + for multiple servings."
      )
    } else if (filteredItems.isEmpty()) {
      EmptyStateBox(
        title = "No matching food items",
        subtitle = "Try clearing your search or switching category."
      )
    } else {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        pageSpacing = 12.dp,
        verticalAlignment = Alignment.Top
      ) { pageIdx ->
        val slice = pages.getOrElse(pageIdx) { emptyList() }
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          slice.forEach { item ->
            val count = MessCreditEngine.itemCountForDate(currentMonthLogs, item.id, selectedDate)
            MealRowCard(
              item = item,
              count = count,
              selectedDate = selectedDate,
              onToggleChecked = { checked -> onToggleMealChecked(item, checked) },
              onIncrement = { onIncrementMeal(item) },
              onDecrement = { onDecrementMeal(item) },
              onEdit = { onEditItem(item) },
              onDelete = { onDeleteItem(item) }
            )
          }
        }
      }

      if (pages.size > 1) {
        HorizontalDivider(color = MessBorder)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
            enabled = pagerState.currentPage > 0,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MessBorder),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.height(34.dp)
          ) {
            Text("‹ Prev", fontSize = 12.sp)
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            repeat(pages.size) { i ->
              val active = i == pagerState.currentPage
              Box(
                modifier = Modifier
                  .height(7.dp)
                  .width(if (active) 18.dp else 7.dp)
                  .clip(CircleShape)
                  .background(if (active) MessAccent else MessBorderStrong)
                  .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
              )
            }
            Text(
              text = "${pagerState.currentPage + 1} / ${pages.size}",
              color = MessTextMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              style = TextStyle(fontFeatureSettings = "tnum")
            )
          }

          OutlinedButton(
            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
            enabled = pagerState.currentPage < pages.size - 1,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MessBorder),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.height(34.dp)
          ) {
            Text("Next ›", fontSize = 12.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun MealRowCard(
  item: FoodItem,
  count: Int,
  selectedDate: String,
  onToggleChecked: (Boolean) -> Unit,
  onIncrement: () -> Unit,
  onDecrement: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  val isChecked = count > 0
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (isChecked) MessCheckedBg else MessSurface,
    border = BorderStroke(1.dp, if (isChecked) MessCheckedBorder else MessBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onToggleChecked(!isChecked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Custom Checkbox
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isChecked) MessAccent else Color.White)
            .border(
              width = 2.dp,
              color = if (isChecked) MessAccent else MessBorderStrong,
              shape = RoundedCornerShape(6.dp)
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isChecked) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Checked",
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            color = MessText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(shape = CircleShape, color = MessPillBg) {
              Text(
                text = item.category,
                color = MessTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
              )
            }
            if (isChecked) {
              val total = MessCreditEngine.roundCredits(item.rate * count)
              Text(
                text = "-${MessCreditEngine.formatCredits(total)} on ${MessCreditEngine.friendlyDate(selectedDate)}",
                color = MessTextMuted,
                fontSize = 12.sp
              )
            }
          }
        }
      }

      // Rate + Always-visible Quantity Stepper + Edit/Delete
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 36.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${MessCreditEngine.formatCredits(item.rate)} cr",
          color = if (isChecked) MessAccent else MessText,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          style = TextStyle(fontFeatureSettings = "tnum")
        )

        // Quantity Stepper (always visible for ordering 2+ servings)
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (isChecked) Color.White else MessSurfaceSubtle,
          border = BorderStroke(1.dp, if (isChecked) MessCheckedBorder else MessBorderStrong)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clickable(enabled = count > 0) { onDecrement() },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "Decrease quantity",
                tint = if (count > 0) MessAccent else MessBorderStrong,
                modifier = Modifier.size(16.dp)
              )
            }
            Text(
              text = if (count > 0) "×$count" else "0",
              color = if (isChecked) MessAccent else MessTextMuted,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              style = TextStyle(fontFeatureSettings = "tnum"),
              modifier = Modifier.padding(horizontal = 8.dp)
            )
            Box(
              modifier = Modifier
                .size(34.dp)
                .clickable { onIncrement() },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Increase quantity",
                tint = MessAccent,
                modifier = Modifier.size(16.dp)
              )
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MessTextMuted, modifier = Modifier.size(17.dp))
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Delete", tint = MessDanger, modifier = Modifier.size(17.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun AddFoodItemCard(
  selectedDate: String,
  todayKey: String,
  onAddFoodItem: (String, String, MealCategory, Boolean, Int) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var rate by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(MealCategory.Lunch) }
  var logNow by remember { mutableStateOf(false) }
  var initialQty by remember { mutableIntStateOf(1) }

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MessAccent,
    unfocusedBorderColor = MessBorderStrong,
    focusedContainerColor = MessSurface,
    unfocusedContainerColor = MessSurfaceSubtle
  )

  MessCard {
    Column {
      Text("Add Food Item", color = MessText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
      Text(
        text = "Saved items & rates stay permanently across every month.",
        color = MessTextMuted,
        fontSize = 12.sp
      )
    }

    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("Food / Meal Name") },
      placeholder = { Text("e.g. Lunch Thali, Masala Dosa, Chai") },
      singleLine = true,
      shape = RoundedCornerShape(10.dp),
      colors = fieldColors,
      modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
      value = rate,
      onValueChange = { rate = it },
      label = { Text("Rate (Credits)") },
      placeholder = { Text("e.g. 80") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      shape = RoundedCornerShape(10.dp),
      colors = fieldColors,
      modifier = Modifier.fillMaxWidth()
    )

    Text("Category", color = MessTextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      MealCategory.entries.forEach { cat ->
        val active = category == cat
        Surface(
          shape = CircleShape,
          color = if (active) MessAccent else MessSurfaceSubtle,
          border = BorderStroke(1.dp, if (active) MessAccent else MessBorder),
          modifier = Modifier.clickable { category = cat }
        ) {
          Text(
            text = cat.label,
            color = if (active) Color.White else MessTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }
    }

    // Optional check-off immediately + initial quantity
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .clickable { logNow = !logNow },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (logNow) MessAccent else Color.White)
            .border(1.5.dp, if (logNow) MessAccent else MessBorderStrong, RoundedCornerShape(4.dp)),
          contentAlignment = Alignment.Center
        ) {
          if (logNow) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
          }
        }
        val dateLabel = if (selectedDate == todayKey) "today" else MessCreditEngine.friendlyDate(selectedDate)
        Text("Also check off for $dateLabel", color = MessTextMuted, fontSize = 13.sp)
      }

      if (logNow) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MessSurfaceSubtle,
          border = BorderStroke(1.dp, MessBorderStrong)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clickable { if (initialQty > 1) initialQty-- },
              contentAlignment = Alignment.Center
            ) {
              Text("−", fontWeight = FontWeight.Bold, color = MessAccent)
            }
            Text(
              text = "Qty $initialQty",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp)
            )
            Box(
              modifier = Modifier
                .size(30.dp)
                .clickable { if (initialQty < 50) initialQty++ },
              contentAlignment = Alignment.Center
            ) {
              Text("+", fontWeight = FontWeight.Bold, color = MessAccent)
            }
          }
        }
      }
    }

    Button(
      onClick = {
        onAddFoodItem(name, rate, category, logNow, initialQty)
        if (name.trim().isNotEmpty() && (rate.trim().toDoubleOrNull() ?: 0.0) > 0.0) {
          name = ""
          rate = ""
          logNow = false
          initialQty = 1
        }
      },
      modifier = Modifier
        .fillMaxWidth()
        .height(46.dp),
      shape = RoundedCornerShape(10.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MessAccent)
    ) {
      Text("Add Food Item", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
  }
}

@Composable
private fun MealLogCard(
  monthLabel: String,
  selectedDate: String,
  todayKey: String,
  logScope: LogScope,
  logs: List<MealLog>,
  onScopeChange: (LogScope) -> Unit,
  onRemoveLog: (MealLog) -> Unit
) {
  MessCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Meal Log", color = MessText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
          text = if (logScope == LogScope.DAY) {
            "Meals checked on ${MessCreditEngine.friendlyDate(selectedDate)}"
          } else {
            "All meals checked in $monthLabel"
          },
          color = MessTextMuted,
          fontSize = 12.sp
        )
      }

      Surface(
        shape = RoundedCornerShape(9.dp),
        color = MessSurfaceSubtle,
        border = BorderStroke(1.dp, MessBorder)
      ) {
        Row(modifier = Modifier.padding(2.dp)) {
          listOf(LogScope.DAY to "Day", LogScope.MONTH to "Month").forEach { (scopeVal, label) ->
            val active = logScope == scopeVal
            Surface(
              shape = RoundedCornerShape(7.dp),
              color = if (active) Color.White else Color.Transparent,
              shadowElevation = if (active) 1.dp else 0.dp,
              modifier = Modifier.clickable { onScopeChange(scopeVal) }
            ) {
              Text(
                text = label,
                color = if (active) MessText else MessTextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
              )
            }
          }
        }
      }
    }

    if (logs.isEmpty()) {
      val dateLabel = if (selectedDate == todayKey) "Today" else MessCreditEngine.friendlyDate(selectedDate)
      EmptyStateBox(
        title = "No meals checked",
        subtitle = if (logScope == LogScope.DAY) "No meals checked for $dateLabel." else "No meals logged yet this month."
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        logs.take(50).forEach { log ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MessSurfaceSubtle,
            border = BorderStroke(1.dp, MessBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = log.name,
                  color = MessText,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${MessCreditEngine.friendlyDate(log.date)} • ${log.category}",
                  color = MessTextMuted,
                  fontSize = 11.sp
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "-${MessCreditEngine.formatCredits(log.rate)}",
                  color = MessDanger,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  style = TextStyle(fontFeatureSettings = "tnum")
                )
                IconButton(onClick = { onRemoveLog(log) }, modifier = Modifier.size(32.dp)) {
                  Icon(Icons.Default.Close, contentDescription = "Remove log", tint = MessDanger, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyStateBox(title: String, subtitle: String) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MessSurfaceSubtle,
    border = BorderStroke(1.dp, MessBorderStrong),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Text(title, color = MessText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
      Text(subtitle, color = MessTextMuted, fontSize = 12.sp, lineHeight = 17.sp)
    }
  }
}

@Composable
private fun EditItemDialog(
  item: FoodItem,
  onDismiss: () -> Unit,
  onSave: (String, String, MealCategory) -> Unit
) {
  var name by remember(item) { mutableStateOf(item.name) }
  var rate by remember(item) { mutableStateOf(MessCreditEngine.formatCredits(item.rate).replace(",", "")) }
  var category by remember(item) { mutableStateOf(MealCategory.fromLabel(item.category)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MessSurface,
    title = { Text("Edit Food Item", fontWeight = FontWeight.Bold, color = MessText) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Food / Meal Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = rate,
          onValueChange = { rate = it },
          label = { Text("Rate (Credits)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          MealCategory.entries.forEach { cat ->
            val active = category == cat
            Surface(
              shape = CircleShape,
              color = if (active) MessAccent else MessSurfaceSubtle,
              border = BorderStroke(1.dp, if (active) MessAccent else MessBorder),
              modifier = Modifier.clickable { category = cat }
            ) {
              Text(
                text = cat.label,
                color = if (active) Color.White else MessTextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, rate, category) },
        colors = ButtonDefaults.buttonColors(containerColor = MessAccent)
      ) {
        Text("Save Changes", color = Color.White)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = MessTextMuted) }
    }
  )
}

@Composable
private fun PastMonthsDialog(
  pastMonths: List<MonthHistorySummary>,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MessSurface,
    title = { Text("Past Months", fontWeight = FontWeight.Bold, color = MessText) },
    text = {
      if (pastMonths.isEmpty()) {
        Text(
          text = "No archived months yet. On the 1st of next month, your credits reset to 0 while saved food items carry forward.",
          color = MessTextMuted,
          fontSize = 13.sp
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          pastMonths.forEach { entry ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MessSurfaceSubtle,
              border = BorderStroke(1.dp, MessBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(entry.monthLabel, fontWeight = FontWeight.Bold, color = MessText)
                  Text("${entry.mealCount} meals", fontSize = 12.sp, color = MessTextMuted)
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Quota: ${MessCreditEngine.formatCredits(entry.quota)}", fontSize = 12.sp, color = MessTextMuted)
                  Text("Spent: ${MessCreditEngine.formatCredits(entry.spent)}", fontSize = 12.sp, color = MessTextMuted)
                  Text("Left: ${MessCreditEngine.formatCredits(entry.remaining)}", fontSize = 12.sp, color = MessAccent, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = MessAccent)
      ) {
        Text("Close", color = Color.White)
      }
    }
  )
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
  MessLedgerTheme {
    MessDashboardScreen(
      uiState = MessUiState(
        userUid = "demo",
        userName = "Archit",
        userEmail = "archit@example.com",
        foodItems = listOf(
          FoodItem("1", "Breakfast", 50.0, "Breakfast"),
          FoodItem("2", "Lunch Thali", 80.0, "Lunch"),
          FoodItem("3", "Masala Chai", 20.0, "Beverage"),
          FoodItem("4", "Dinner", 90.0, "Dinner")
        )
      ),
      onSaveQuota = {},
      onToggleQuotaEditor = {},
      onDismissRolloverBanner = {},
      onAddFoodItem = { _, _, _, _, _ -> },
      onUpdateFoodItem = { _, _, _, _ -> },
      onDeleteFoodItem = {},
      onToggleMealChecked = { _, _ -> },
      onIncrementMeal = {},
      onDecrementMeal = {},
      onRemoveLog = {},
      onShiftDate = {},
      onSelectToday = {},
      onSetDate = {},
      onSearchChange = {},
      onCategoryChange = {},
      onLogScopeChange = {},
      onSignOut = {},
      onClearToast = {}
    )
  }
}
