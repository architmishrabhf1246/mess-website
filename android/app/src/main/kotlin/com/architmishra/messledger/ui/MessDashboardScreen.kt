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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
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
import androidx.compose.material3.TextFieldColors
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
import com.architmishra.messledger.ui.theme.MessColors
import com.architmishra.messledger.ui.theme.MessLedgerTheme
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val ITEMS_PER_PAGE = 3

@Composable
private fun messFieldColors(): TextFieldColors {
  val c = MessColors.current
  return OutlinedTextFieldDefaults.colors(
    focusedBorderColor = c.accent,
    unfocusedBorderColor = c.borderStrong,
    focusedContainerColor = c.surface,
    unfocusedContainerColor = c.surfaceSubtle,
    focusedTextColor = c.text,
    unfocusedTextColor = c.text,
    focusedLabelColor = c.accent,
    unfocusedLabelColor = c.textMuted,
    focusedPlaceholderColor = c.textMuted,
    unfocusedPlaceholderColor = c.textMuted,
    cursorColor = c.accent
  )
}

@Composable
fun MessDashboardScreen(
  uiState: MessUiState,
  isDarkTheme: Boolean = false,
  onToggleTheme: () -> Unit = {},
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
  val c = MessColors.current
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
    containerColor = c.bg,
    topBar = {
      PinnedTopBar(
        monthInfo = "${metrics.monthLabel} • Day ${metrics.dayOfMonth}/${metrics.totalDaysInMonth}",
        pastCount = uiState.pastMonths.size,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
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
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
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

      // 2. 1st-of-month reset notice (only after cloud state loads, never flashes, dismisses for the whole month)
      if (uiState.isLedgerLoaded && !metrics.quotaSetForMonth && !uiState.rolloverBannerDismissed) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = c.amberSoft,
            border = BorderStroke(1.dp, c.amberBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "New month: credits reset to 0 and your food menu carried forward. Tap Set quota when ready.",
                color = c.amberText,
                fontSize = 13.sp,
                lineHeight = 18.sp
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
              ) {
                OutlinedButton(
                  onClick = onDismissRolloverBanner,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, c.amberBorder),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.height(32.dp)
                ) {
                  Text("Dismiss", color = c.amberText, fontSize = 12.sp)
                }
                Button(
                  onClick = { onToggleQuotaEditor(true) },
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = c.accentDark,
                    contentColor = Color.White
                  ),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.height(32.dp)
                ) {
                  Text("Set quota", fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
        MonthSummaryCard(metrics = metrics, savedItemsCount = uiState.foodItems.size)
      }

      // 6. Meal Checklist Card (3 items per swipeable page + always-visible stepper)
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
            val cal = Calendar.getInstance()
            val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
            val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
            val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
            val picker = DatePickerDialog(
              context,
              { _, pickedYear, pickedMonth, pickedDay ->
                val cPicked = Calendar.getInstance()
                cPicked.clear()
                cPicked.set(pickedYear, pickedMonth, pickedDay)
                onSetDate(MessCreditEngine.dateKey(cPicked))
              },
              y, m, d
            )
            val (minStr, maxStr) = MessCreditEngine.monthBounds(metrics.monthKey)
            fun toMillis(dateStr: String): Long {
              val p = dateStr.split("-")
              val calMin = Calendar.getInstance()
              calMin.clear()
              calMin.set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
              return calMin.timeInMillis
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
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  onHistoryClick: () -> Unit,
  onSignOutClick: () -> Unit
) {
  val c = MessColors.current
  Surface(
    color = c.surface,
    shadowElevation = if (c.isDark) 0.dp else 1.dp
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MessBrandLogo(size = 36.dp, cornerRadius = 10.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "MessLedger",
            color = c.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 1
          )
          Text(
            text = monthInfo,
            color = c.textMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        OutlinedButton(
          onClick = onToggleTheme,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, c.border),
          contentPadding = PaddingValues(0.dp),
          modifier = Modifier.size(36.dp)
        ) {
          Icon(
            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = if (isDarkTheme) "Light mode" else "Dark mode",
            tint = c.text,
            modifier = Modifier.size(16.dp)
          )
        }

        OutlinedButton(
          onClick = onHistoryClick,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, c.border),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          modifier = Modifier.height(36.dp)
        ) {
          Icon(
            imageVector = Icons.Default.History,
            contentDescription = "Past months",
            tint = c.text,
            modifier = Modifier.size(16.dp)
          )
          if (pastCount > 0) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = pastCount.toString(),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = c.accent
            )
          }
        }

        OutlinedButton(
          onClick = onSignOutClick,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, c.dangerBorder),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = c.dangerSoft,
            contentColor = c.danger
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          modifier = Modifier.height(36.dp)
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Log out",
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Log out", fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
      }
      HorizontalDivider(color = c.border)
    }
  }
}

@Composable
private fun UserAccountBanner(
  userName: String,
  userEmail: String,
  onSignOutClick: () -> Unit
) {
  val c = MessColors.current
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = c.surface,
    border = BorderStroke(1.dp, c.border),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(c.accentSoft),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = (userName.ifBlank { userEmail }).take(1).uppercase(),
          color = c.accent,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = userName,
          color = c.text,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "$userEmail • Cloud synced",
          color = c.textMuted,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        text = "Switch",
        color = c.accent,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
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
  borderColor: Color? = null,
  backgroundColor: Color? = null,
  content: @Composable () -> Unit
) {
  val c = MessColors.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = backgroundColor ?: c.surface,
    border = BorderStroke(1.dp, borderColor ?: c.border),
    shadowElevation = 0.dp
  ) {
    Column {
      if (topStripeColor != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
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
  val c = MessColors.current
  var quotaText by remember(metrics.quota, quotaEditorOpen) {
    mutableStateOf(
      if (metrics.quotaSetForMonth) {
        MessCreditEngine.formatCredits(metrics.quota).replace(",", "")
      } else ""
    )
  }

  val isOver = metrics.isOverBudget
  val fillRatio = metrics.spentPercent.coerceIn(0f, 1f)
  val barColor = when {
    isOver || fillRatio >= 0.95f -> c.danger
    fillRatio >= 0.75f -> c.amber
    else -> c.accent
  }

  MessCard(
    topStripeColor = if (isOver) c.danger else c.accent,
    borderColor = if (isOver) c.dangerBorder else c.border
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Remaining credits",
        color = c.textMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
      )
      Text(
        text = if (quotaEditorOpen) {
          "Close"
        } else if (metrics.quotaSetForMonth) {
          "Edit quota"
        } else {
          "Set quota"
        },
        color = c.accent,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .clickable { onToggleQuotaEditor(!quotaEditorOpen) }
          .padding(horizontal = 6.dp, vertical = 2.dp)
      )
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = MessCreditEngine.formatCredits(metrics.remaining),
        color = if (isOver) c.danger else c.text,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "credits",
        color = c.textMuted,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 4.dp)
      )
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(CircleShape)
        .background(c.trackBg)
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
        color = c.textMuted,
        fontSize = 13.sp,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "Used: $usedPct%",
        color = c.textMuted,
        fontSize = 13.sp,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
    }

    AnimatedVisibility(visible = quotaEditorOpen) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = c.border)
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
            colors = messFieldColors(),
            modifier = Modifier.weight(1f)
          )
          Button(
            onClick = { onSaveQuota(quotaText) },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = c.accentDark,
              contentColor = Color.White
            ),
            modifier = Modifier.height(56.dp)
          ) {
            Text("Save", fontWeight = FontWeight.Medium)
          }
        }
        Text(
          text = "Resets automatically to 0 on the 1st of next month.",
          color = c.textMuted,
          fontSize = 12.sp
        )
      }
    }
  }
}

@Composable
private fun DailyAllowanceCard(metrics: com.architmishra.messledger.model.CreditMetrics) {
  val c = MessColors.current
  val dayWord = if (metrics.daysLeftIncludingToday == 1) "day" else "days"
  MessCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Daily allowance",
        color = c.textMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
      )
      Surface(shape = CircleShape, color = c.accentSoft) {
        Text(
          text = "${metrics.daysLeftIncludingToday} $dayWord left",
          color = c.accent,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = MessCreditEngine.formatCredits(metrics.dailyAllowanceLive),
        color = c.text,
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "/ day",
        color = c.textMuted,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 4.dp)
      )
    }

    Text(
      text = "${MessCreditEngine.formatCredits(max(0.0, metrics.remaining))} ÷ ${metrics.daysLeftIncludingToday} $dayWord left (incl. today)",
      color = c.textMuted,
      fontSize = 13.sp,
      style = TextStyle(fontFeatureSettings = "tnum")
    )

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = c.surfaceSubtle,
      border = BorderStroke(1.dp, c.border),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        PaceRow("Today's share", MessCreditEngine.formatCredits(metrics.todayAllowance), c.text)
        PaceRow("Spent today", MessCreditEngine.formatCredits(metrics.spentToday), c.text)
        HorizontalDivider(color = c.border)
        val overToday = metrics.remainingForToday < 0.0
        PaceRow(
          label = if (overToday) "Over today's share" else "Left for today",
          value = MessCreditEngine.formatCredits(abs(metrics.remainingForToday)),
          valueColor = when {
            overToday -> c.danger
            metrics.quota > 0.0 -> c.accent
            else -> c.text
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
  val c = MessColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      text = label,
      color = if (boldLabel) c.text else c.textMuted,
      fontSize = 13.sp,
      fontWeight = if (boldLabel) FontWeight.Medium else FontWeight.Normal
    )
    Text(
      text = value,
      color = valueColor,
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      style = TextStyle(fontFeatureSettings = "tnum")
    )
  }
}

@Composable
private fun MonthSummaryCard(
  metrics: com.architmishra.messledger.model.CreditMetrics,
  savedItemsCount: Int
) {
  val c = MessColors.current
  MessCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "This month",
        color = c.textMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
      )
      Surface(shape = CircleShape, color = c.pillBg) {
        Text(
          text = metrics.monthLabel,
          color = c.textMuted,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    }

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = MessCreditEngine.formatCredits(metrics.totalSpent),
        color = c.text,
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        style = TextStyle(fontFeatureSettings = "tnum")
      )
      Text(
        text = "spent",
        color = c.textMuted,
        fontSize = 14.sp,
        modifier = Modifier.padding(bottom = 3.dp)
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      SummaryStatTile(
        label = "Meals checked",
        value = metrics.mealCountThisMonth.toString(),
        modifier = Modifier.weight(1f)
      )
      SummaryStatTile(
        label = "Saved items",
        value = savedItemsCount.toString(),
        modifier = Modifier.weight(1f)
      )
      SummaryStatTile(
        label = "After today / day",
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
  val c = MessColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = c.surfaceSubtle,
    border = BorderStroke(1.dp, c.border)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(text = label, color = c.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
      Text(
        text = value,
        color = c.text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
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
  val c = MessColors.current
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
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Meal checklist", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(
          text = "Check to log or use steppers for servings.",
          color = c.textMuted,
          fontSize = 12.sp
        )
      }
      OutlinedButton(
        onClick = onJumpToAdd,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, c.borderStrong),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier.height(34.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = null,
          tint = c.accent,
          modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Add item", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
      }
    }

    // Date controls
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      OutlinedButton(
        onClick = onPrevDate,
        enabled = selectedDate > minDate,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, c.border),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(40.dp)
      ) {
        Icon(
          Icons.Default.ChevronLeft,
          contentDescription = "Previous day",
          tint = if (selectedDate > minDate) c.text else c.textMuted
        )
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = c.surfaceSubtle,
        border = BorderStroke(1.dp, c.borderStrong),
        modifier = Modifier
          .weight(1f)
          .height(40.dp)
          .clip(RoundedCornerShape(10.dp))
          .clickable { onPickDate() }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "${MessCreditEngine.friendlyDate(selectedDate)} ($selectedDate)",
            color = c.text,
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
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, c.border),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(40.dp)
      ) {
        Icon(
          Icons.Default.ChevronRight,
          contentDescription = "Next day",
          tint = if (selectedDate < maxDate) c.text else c.textMuted
        )
      }

      OutlinedButton(
        onClick = onSelectToday,
        enabled = selectedDate != metrics.todayKey,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, c.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.text),
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier.height(40.dp)
      ) {
        Text("Today", fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
      colors = messFieldColors(),
      modifier = Modifier.fillMaxWidth()
    )

    // Horizontal category filter pills
    val categories = listOf("All") + MealCategory.entries.map { it.label }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      categories.forEach { cat ->
        val active = selectedCategory == cat
        Surface(
          shape = CircleShape,
          color = if (active) c.accentDark else c.surfaceSubtle,
          border = BorderStroke(1.dp, if (active) c.accentDark else c.border),
          modifier = Modifier
            .clip(CircleShape)
            .clickable {
              onCategoryChange(cat)
              scope.launch { pagerState.scrollToPage(0) }
            }
        ) {
          Text(
            text = cat,
            color = if (active) Color.White else c.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }
    }

    // 3-items-per-swipeable-page HorizontalPager
    if (allItemsCount == 0) {
      EmptyStateBox(
        title = "No food items yet",
        subtitle = "Add a meal and rate below to start logging daily meals."
      )
    } else if (filteredItems.isEmpty()) {
      EmptyStateBox(
        title = "No matching items",
        subtitle = "Clear your search or switch category."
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
        HorizontalDivider(color = c.border)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
            enabled = pagerState.currentPage > 0,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, c.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.text),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.height(34.dp)
          ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
            Text("Prev", fontSize = 12.sp)
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            repeat(pages.size) { i ->
              val active = i == pagerState.currentPage
              Box(
                modifier = Modifier
                  .height(6.dp)
                  .width(if (active) 18.dp else 6.dp)
                  .clip(CircleShape)
                  .background(if (active) c.accent else c.borderStrong)
                  .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
              )
            }
            Text(
              text = "${pagerState.currentPage + 1} / ${pages.size}",
              color = c.textMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              style = TextStyle(fontFeatureSettings = "tnum")
            )
          }

          OutlinedButton(
            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
            enabled = pagerState.currentPage < pages.size - 1,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, c.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.text),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.height(34.dp)
          ) {
            Text("Next", fontSize = 12.sp)
            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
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
  val c = MessColors.current
  val isChecked = count > 0
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (isChecked) c.checkedBg else c.surfaceSubtle,
    border = BorderStroke(1.dp, if (isChecked) c.checkedBorder else c.border),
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
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isChecked) c.accentDark else c.checkboxEmptyBg)
            .border(
              width = 1.5.dp,
              color = if (isChecked) c.accentDark else c.borderStrong,
              shape = RoundedCornerShape(6.dp)
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isChecked) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Checked",
              tint = Color.White,
              modifier = Modifier.size(14.dp)
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            color = c.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(shape = CircleShape, color = c.pillBg) {
              Text(
                text = item.category,
                color = c.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
              )
            }
            if (isChecked) {
              val total = MessCreditEngine.roundCredits(item.rate * count)
              Text(
                text = "-${MessCreditEngine.formatCredits(total)} on ${MessCreditEngine.friendlyDate(selectedDate)}",
                color = c.textMuted,
                fontSize = 12.sp
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${MessCreditEngine.formatCredits(item.rate)} cr",
          color = if (isChecked) c.accent else c.text,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          style = TextStyle(fontFeatureSettings = "tnum")
        )

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (isChecked) c.stepperCheckedBg else c.surface,
          border = BorderStroke(1.dp, if (isChecked) c.checkedBorder else c.borderStrong)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .clickable(enabled = count > 0) { onDecrement() },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "Decrease quantity",
                tint = if (count > 0) c.accent else c.borderStrong,
                modifier = Modifier.size(16.dp)
              )
            }
            Text(
              text = if (count > 0) "×$count" else "0",
              color = if (isChecked) c.accent else c.textMuted,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              style = TextStyle(fontFeatureSettings = "tnum"),
              modifier = Modifier.padding(horizontal = 8.dp)
            )
            Box(
              modifier = Modifier
                .size(32.dp)
                .clickable { onIncrement() },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Increase quantity",
                tint = c.accent,
                modifier = Modifier.size(16.dp)
              )
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = c.textMuted, modifier = Modifier.size(16.dp))
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Delete", tint = c.danger, modifier = Modifier.size(16.dp))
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
  val c = MessColors.current
  var name by remember { mutableStateOf("") }
  var rate by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(MealCategory.Lunch) }
  var logNow by remember { mutableStateOf(false) }
  var initialQty by remember { mutableIntStateOf(1) }

  MessCard {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text("Add food item", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
      Text(
        text = "Saved items carry forward across every month.",
        color = c.textMuted,
        fontSize = 12.sp
      )
    }

    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("Meal name") },
      placeholder = { Text("e.g. Lunch Thali, Dosa, Chai") },
      singleLine = true,
      shape = RoundedCornerShape(10.dp),
      colors = messFieldColors(),
      modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
      value = rate,
      onValueChange = { rate = it },
      label = { Text("Rate (credits)") },
      placeholder = { Text("e.g. 80") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      shape = RoundedCornerShape(10.dp),
      colors = messFieldColors(),
      modifier = Modifier.fillMaxWidth()
    )

    Text("Category", color = c.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MealCategory.entries.forEach { cat ->
        val active = category == cat
        Surface(
          shape = CircleShape,
          color = if (active) c.accentDark else c.surfaceSubtle,
          border = BorderStroke(1.dp, if (active) c.accentDark else c.border),
          modifier = Modifier
            .clip(CircleShape)
            .clickable { category = cat }
        ) {
          Text(
            text = cat.label,
            color = if (active) Color.White else c.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }
    }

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
            .background(if (logNow) c.accentDark else c.checkboxEmptyBg)
            .border(1.5.dp, if (logNow) c.accentDark else c.borderStrong, RoundedCornerShape(4.dp)),
          contentAlignment = Alignment.Center
        ) {
          if (logNow) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
          }
        }
        val dateLabel = if (selectedDate == todayKey) "today" else MessCreditEngine.friendlyDate(selectedDate)
        Text("Also log for $dateLabel", color = c.textMuted, fontSize = 13.sp)
      }

      if (logNow) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = c.surfaceSubtle,
          border = BorderStroke(1.dp, c.borderStrong)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clickable { if (initialQty > 1) initialQty-- },
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = c.accent, modifier = Modifier.size(14.dp))
            }
            Text(
              text = "Qty $initialQty",
              color = c.text,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              style = TextStyle(fontFeatureSettings = "tnum"),
              modifier = Modifier.padding(horizontal = 6.dp)
            )
            Box(
              modifier = Modifier
                .size(30.dp)
                .clickable { if (initialQty < 50) initialQty++ },
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Add, contentDescription = "Increase", tint = c.accent, modifier = Modifier.size(14.dp))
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
      colors = ButtonDefaults.buttonColors(
        containerColor = c.accentDark,
        contentColor = Color.White
      )
    ) {
      Text("Add food item", fontWeight = FontWeight.Medium, fontSize = 15.sp)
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
  val c = MessColors.current
  MessCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Meal log", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(
          text = if (logScope == LogScope.DAY) {
            "Logged on ${MessCreditEngine.friendlyDate(selectedDate)}"
          } else {
            "All meals in $monthLabel"
          },
          color = c.textMuted,
          fontSize = 12.sp
        )
      }

      Surface(
        shape = RoundedCornerShape(9.dp),
        color = c.surfaceSubtle,
        border = BorderStroke(1.dp, c.border)
      ) {
        Row(modifier = Modifier.padding(3.dp)) {
          listOf(LogScope.DAY to "Day", LogScope.MONTH to "Month").forEach { (scopeVal, label) ->
            val active = logScope == scopeVal
            Surface(
              shape = RoundedCornerShape(7.dp),
              color = if (active) c.segmentActiveBg else Color.Transparent,
              shadowElevation = if (active && !c.isDark) 1.dp else 0.dp,
              modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .clickable { onScopeChange(scopeVal) }
            ) {
              Text(
                text = label,
                color = if (active) c.text else c.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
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
        subtitle = if (logScope == LogScope.DAY) "No meals checked for $dateLabel." else "No meals logged this month."
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        logs.take(50).forEach { log ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = c.surfaceSubtle,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = log.name,
                  color = c.text,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${MessCreditEngine.friendlyDate(log.date)} • ${log.category}",
                  color = c.textMuted,
                  fontSize = 11.sp
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "-${MessCreditEngine.formatCredits(log.rate)}",
                  color = c.danger,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  style = TextStyle(fontFeatureSettings = "tnum")
                )
                IconButton(onClick = { onRemoveLog(log) }, modifier = Modifier.size(32.dp)) {
                  Icon(Icons.Default.Close, contentDescription = "Remove log", tint = c.danger, modifier = Modifier.size(16.dp))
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
  val c = MessColors.current
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = c.surfaceSubtle,
    border = BorderStroke(1.dp, c.borderStrong),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
      Text(subtitle, color = c.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
    }
  }
}

@Composable
private fun EditItemDialog(
  item: FoodItem,
  onDismiss: () -> Unit,
  onSave: (String, String, MealCategory) -> Unit
) {
  val c = MessColors.current
  var name by remember(item) { mutableStateOf(item.name) }
  var rate by remember(item) { mutableStateOf(MessCreditEngine.formatCredits(item.rate).replace(",", "")) }
  var category by remember(item) { mutableStateOf(MealCategory.fromLabel(item.category)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = c.surface,
    title = { Text("Edit food item", fontWeight = FontWeight.SemiBold, color = c.text) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Meal name") },
          singleLine = true,
          colors = messFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = rate,
          onValueChange = { rate = it },
          label = { Text("Rate (credits)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          colors = messFieldColors(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          MealCategory.entries.forEach { cat ->
            val active = category == cat
            Surface(
              shape = CircleShape,
              color = if (active) c.accentDark else c.surfaceSubtle,
              border = BorderStroke(1.dp, if (active) c.accentDark else c.border),
              modifier = Modifier
                .clip(CircleShape)
                .clickable { category = cat }
            ) {
              Text(
                text = cat.label,
                color = if (active) Color.White else c.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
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
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = c.accentDark, contentColor = Color.White)
      ) {
        Text("Save changes")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = c.textMuted) }
    }
  )
}

@Composable
private fun PastMonthsDialog(
  pastMonths: List<MonthHistorySummary>,
  onDismiss: () -> Unit
) {
  val c = MessColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = c.surface,
    title = { Text("Past months", fontWeight = FontWeight.SemiBold, color = c.text) },
    text = {
      if (pastMonths.isEmpty()) {
        Text(
          text = "No archived months yet. On the 1st of next month, credits reset to 0 while saved food items carry forward.",
          color = c.textMuted,
          fontSize = 13.sp
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          pastMonths.forEach { entry ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = c.surfaceSubtle,
              border = BorderStroke(1.dp, c.border),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(entry.monthLabel, fontWeight = FontWeight.SemiBold, color = c.text)
                  Text("${entry.mealCount} meals", fontSize = 12.sp, color = c.textMuted)
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    "Quota: ${MessCreditEngine.formatCredits(entry.quota)}",
                    fontSize = 12.sp,
                    color = c.textMuted,
                    style = TextStyle(fontFeatureSettings = "tnum")
                  )
                  Text(
                    "Spent: ${MessCreditEngine.formatCredits(entry.spent)}",
                    fontSize = 12.sp,
                    color = c.textMuted,
                    style = TextStyle(fontFeatureSettings = "tnum")
                  )
                  Text(
                    "Left: ${MessCreditEngine.formatCredits(entry.remaining)}",
                    fontSize = 12.sp,
                    color = c.accent,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                  )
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
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = c.accentDark, contentColor = Color.White)
      ) {
        Text("Close")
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
