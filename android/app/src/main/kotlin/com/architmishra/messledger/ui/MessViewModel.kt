package com.architmishra.messledger.ui

import android.app.Application
import android.content.Context
import android.util.Patterns
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.architmishra.messledger.R
import com.architmishra.messledger.data.MessFirebaseRepository
import com.architmishra.messledger.domain.MessCreditEngine
import com.architmishra.messledger.model.CreditMetrics
import com.architmishra.messledger.model.FoodItem
import com.architmishra.messledger.model.MealCategory
import com.architmishra.messledger.model.MealLog
import com.architmishra.messledger.model.MonthHistorySummary
import com.architmishra.messledger.model.MonthRecord
import com.architmishra.messledger.ui.theme.AppThemeMode
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class LogScope { DAY, MONTH }

data class MessUiState(
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val isAuthBusy: Boolean = false,
  val isLedgerLoaded: Boolean = false,
  val userUid: String? = null,
  val userName: String = "",
  val userEmail: String = "",
  val authError: String? = null,
  val foodItems: List<FoodItem> = emptyList(),
  val currentMonthLogs: List<MealLog> = emptyList(),
  val pastMonths: List<MonthHistorySummary> = emptyList(),
  val metrics: CreditMetrics = MessCreditEngine.computeMetrics(null, emptyList()),
  val selectedDate: String = MessCreditEngine.dateKey(),
  val searchQuery: String = "",
  val selectedCategory: String = "All",
  val logScope: LogScope = LogScope.DAY,
  val quotaEditorExpanded: Boolean = false,
  val rolloverBannerDismissed: Boolean = false,
  val toastMessage: String? = null
)

class MessViewModel(application: Application) : AndroidViewModel(application) {

  private val repo: MessFirebaseRepository = MessFirebaseRepository()
  private val prefs = application.getSharedPreferences("messledger_prefs", Context.MODE_PRIVATE)

  private val _uiState = MutableStateFlow(
    MessUiState(themeMode = readSavedThemeMode())
  )
  val uiState: StateFlow<MessUiState> = _uiState.asStateFlow()

  private var ledgerJob: Job? = null
  private var latestMonths: List<MonthRecord> = emptyList()
  private var latestLogs: List<MealLog> = emptyList()
  private var quotaEditorTouchedByUser: Boolean = false

  init {
    viewModelScope.launch {
      repo.currentUserFlow.collect { user ->
        onAuthUserChanged(user)
      }
    }
  }

  private fun readSavedThemeMode(): AppThemeMode {
    val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
    return AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.SYSTEM
  }

  private fun isRolloverDismissed(uid: String, monthKey: String): Boolean =
    prefs.getBoolean("$KEY_ROLLOVER_DISMISSED_PREFIX${uid}_$monthKey", false)

  fun toggleDarkLight(currentlyDark: Boolean) {
    val next = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
    prefs.edit().putString(KEY_THEME_MODE, next.name).apply()
    _uiState.update { it.copy(themeMode = next) }
  }

  private fun onAuthUserChanged(user: FirebaseUser?) {
    ledgerJob?.cancel()
    quotaEditorTouchedByUser = false
    val currentTheme = _uiState.value.themeMode

    if (user == null) {
      latestMonths = emptyList()
      latestLogs = emptyList()
      _uiState.value = MessUiState(themeMode = currentTheme)
      return
    }

    val email = user.email.orEmpty()
    val name = user.displayName?.takeIf { it.isNotBlank() }
      ?: email.substringBefore("@").ifBlank { "User" }
    val activeMonthKey = MessCreditEngine.monthKey()

    _uiState.update {
      it.copy(
        userUid = user.uid,
        userName = name,
        userEmail = email,
        authError = null,
        isAuthBusy = false,
        isLedgerLoaded = false,
        quotaEditorExpanded = false,
        rolloverBannerDismissed = isRolloverDismissed(user.uid, activeMonthKey),
        selectedDate = MessCreditEngine.dateKey()
      )
    }

    ledgerJob = viewModelScope.launch {
      repo.observeUserLedger(user.uid)
        .catch { err ->
          _uiState.update {
            it.copy(
              isLedgerLoaded = true,
              toastMessage = err.message ?: "Sync error"
            )
          }
        }
        .collect { snap ->
          latestMonths = snap.months
          latestLogs = snap.logs
          val now = Calendar.getInstance()
          val monthKey = MessCreditEngine.monthKey(now)
          val activeMonthRec = snap.months.firstOrNull { it.monthKey == monthKey }
          val monthLogs = snap.logs.filter {
            it.monthKey == monthKey || it.date.startsWith(monthKey)
          }
          val metrics = MessCreditEngine.computeMetrics(activeMonthRec, monthLogs, now)
          val past = MessCreditEngine.computePastMonths(monthKey, snap.months, snap.logs)

          _uiState.update { curr ->
            val keepEditorOpen = quotaEditorTouchedByUser && curr.quotaEditorExpanded
            curr.copy(
              isLedgerLoaded = true,
              foodItems = snap.foodItems,
              currentMonthLogs = monthLogs,
              pastMonths = past,
              metrics = metrics,
              quotaEditorExpanded = keepEditorOpen,
              rolloverBannerDismissed = curr.rolloverBannerDismissed ||
                isRolloverDismissed(user.uid, monthKey)
            )
          }
        }
    }
  }

  fun signInWithGoogle(activityContext: Context) {
    viewModelScope.launch {
      _uiState.update { it.copy(isAuthBusy = true, authError = null) }
      try {
        val credentialManager = CredentialManager.create(activityContext)
        val serverClientId = activityContext.getString(R.string.default_web_client_id)

        val result = try {
          val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(false)
            .build()
          credentialManager.getCredential(
            activityContext,
            GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
          )
        } catch (_: NoCredentialException) {
          val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
          credentialManager.getCredential(
            activityContext,
            GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
          )
        }

        val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
        repo.signInWithGoogleIdToken(googleCred.idToken)
      } catch (_: GetCredentialCancellationException) {
        _uiState.update { it.copy(isAuthBusy = false) }
      } catch (_: NoCredentialException) {
        _uiState.update {
          it.copy(
            isAuthBusy = false,
            authError = "No Google account found on this device. Add one in Settings or sign in with Email."
          )
        }
      } catch (err: Exception) {
        _uiState.update {
          it.copy(
            isAuthBusy = false,
            authError = err.message ?: "Google Sign-In failed. Check network or device Google account."
          )
        }
      }
    }
  }

  fun signInWithEmail(email: String, password: String) {
    val cleanEmail = email.trim()
    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
      _uiState.update { it.copy(authError = "Enter a valid email address.") }
      return
    }
    if (password.length < 6) {
      _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isAuthBusy = true, authError = null) }
      try {
        repo.signInWithEmailOnly(cleanEmail, password)
      } catch (err: Exception) {
        _uiState.update {
          it.copy(isAuthBusy = false, authError = err.message ?: "Sign-in failed.")
        }
      }
    }
  }

  fun registerWithEmail(email: String, password: String, confirmPassword: String, name: String) {
    val cleanEmail = email.trim()
    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
      _uiState.update { it.copy(authError = "Enter a valid email address.") }
      return
    }
    if (password.length < 6) {
      _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
      return
    }
    if (password != confirmPassword) {
      _uiState.update { it.copy(authError = "Passwords do not match.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isAuthBusy = true, authError = null) }
      try {
        repo.registerWithEmail(cleanEmail, password, name)
      } catch (err: Exception) {
        _uiState.update {
          it.copy(isAuthBusy = false, authError = err.message ?: "Could not create account.")
        }
      }
    }
  }

  fun signOut() {
    repo.signOut()
  }

  fun toggleQuotaEditor(open: Boolean) {
    quotaEditorTouchedByUser = true
    _uiState.update { it.copy(quotaEditorExpanded = open) }
  }

  fun dismissRolloverBanner() {
    val uid = _uiState.value.userUid
    val monthKey = _uiState.value.metrics.monthKey
    if (uid != null) {
      prefs.edit().putBoolean("$KEY_ROLLOVER_DISMISSED_PREFIX${uid}_$monthKey", true).apply()
    }
    _uiState.update { it.copy(rolloverBannerDismissed = true) }
  }

  fun saveMonthlyQuota(rawInput: String) {
    val uid = _uiState.value.userUid ?: return
    val quota = rawInput.trim().toDoubleOrNull()
    if (quota == null || quota < 0.0) {
      showToast("Enter a valid non-negative quota.")
      return
    }
    val monthKey = _uiState.value.metrics.monthKey
    viewModelScope.launch {
      try {
        repo.saveMonthQuota(uid, monthKey, quota)
        quotaEditorTouchedByUser = false
        _uiState.update { it.copy(quotaEditorExpanded = false) }
        showToast("Monthly quota set to ${MessCreditEngine.formatCredits(quota)} credits")
      } catch (err: Exception) {
        showToast(err.message ?: "Could not save quota.")
      }
    }
  }

  fun addFoodItem(
    name: String,
    rateText: String,
    category: MealCategory,
    logImmediately: Boolean,
    initialQty: Int
  ) {
    val uid = _uiState.value.userUid ?: return
    val cleanName = name.trim()
    val rate = rateText.trim().toDoubleOrNull()
    if (cleanName.isEmpty()) {
      showToast("Food item name is required.")
      return
    }
    if (rate == null || rate <= 0.0) {
      showToast("Rate must be greater than 0.")
      return
    }
    val qty = initialQty.coerceIn(1, 50)
    val dateKey = _uiState.value.selectedDate
    viewModelScope.launch {
      try {
        val created = repo.addFoodItem(uid, cleanName, rate, category)
        if (logImmediately) {
          repo.createLogs(uid, created, dateKey, qty)
          val total = MessCreditEngine.roundCredits(created.rate * qty)
          showToast("Added ${created.name} ×$qty (-${MessCreditEngine.formatCredits(total)})")
        } else {
          showToast("Added ${created.name} (${MessCreditEngine.formatCredits(created.rate)} cr)")
        }
      } catch (err: Exception) {
        showToast(err.message ?: "Failed to add food item.")
      }
    }
  }

  fun updateFoodItem(itemId: String, name: String, rateText: String, category: MealCategory) {
    val uid = _uiState.value.userUid ?: return
    val cleanName = name.trim()
    val rate = rateText.trim().toDoubleOrNull()
    if (cleanName.isEmpty() || rate == null || rate <= 0.0) {
      showToast("Enter a valid name and rate > 0.")
      return
    }
    viewModelScope.launch {
      try {
        repo.updateFoodItem(uid, itemId, cleanName, rate, category)
        showToast("Food item updated")
      } catch (err: Exception) {
        showToast(err.message ?: "Failed to update item.")
      }
    }
  }

  fun deleteFoodItem(item: FoodItem) {
    val uid = _uiState.value.userUid ?: return
    viewModelScope.launch {
      try {
        repo.deleteFoodItem(uid, item.id)
        showToast("Removed ${item.name}")
      } catch (err: Exception) {
        showToast(err.message ?: "Failed to remove item.")
      }
    }
  }

  fun toggleMealChecked(item: FoodItem, checked: Boolean) {
    val uid = _uiState.value.userUid ?: return
    val dateKey = _uiState.value.selectedDate
    val existingForDate = _uiState.value.currentMonthLogs.filter {
      it.itemId == item.id && it.date == dateKey
    }
    viewModelScope.launch {
      try {
        if (checked) {
          if (existingForDate.isEmpty()) {
            repo.createLogs(uid, item, dateKey, 1)
            showToast("Deducted ${MessCreditEngine.formatCredits(item.rate)} for ${item.name}")
          }
        } else if (existingForDate.isNotEmpty()) {
          repo.deleteLogs(uid, existingForDate.map { it.id })
          showToast("Restored credits for ${item.name}")
        }
      } catch (err: Exception) {
        showToast(err.message ?: "Could not update meal.")
      }
    }
  }

  fun incrementMeal(item: FoodItem) {
    val uid = _uiState.value.userUid ?: return
    val dateKey = _uiState.value.selectedDate
    val prevCount = MessCreditEngine.itemCountForDate(_uiState.value.currentMonthLogs, item.id, dateKey)
    viewModelScope.launch {
      try {
        repo.createLogs(uid, item, dateKey, 1)
        showToast("${item.name} ×${prevCount + 1} (-${MessCreditEngine.formatCredits(item.rate)})")
      } catch (err: Exception) {
        showToast(err.message ?: "Could not add serving.")
      }
    }
  }

  fun decrementMeal(item: FoodItem) {
    val uid = _uiState.value.userUid ?: return
    val dateKey = _uiState.value.selectedDate
    val latestForDate = _uiState.value.currentMonthLogs
      .firstOrNull { it.itemId == item.id && it.date == dateKey } ?: return
    viewModelScope.launch {
      try {
        repo.deleteLogs(uid, listOf(latestForDate.id))
        showToast("Removed 1 ${item.name} (+${MessCreditEngine.formatCredits(item.rate)})")
      } catch (err: Exception) {
        showToast(err.message ?: "Could not remove serving.")
      }
    }
  }

  fun removeLog(log: MealLog) {
    val uid = _uiState.value.userUid ?: return
    viewModelScope.launch {
      try {
        repo.deleteLogs(uid, listOf(log.id))
        showToast("Restored ${MessCreditEngine.formatCredits(log.rate)} credits")
      } catch (err: Exception) {
        showToast(err.message ?: "Could not remove log.")
      }
    }
  }

  fun shiftDate(deltaDays: Int) {
    _uiState.update { curr ->
      curr.copy(
        selectedDate = MessCreditEngine.shiftDateInMonth(
          curr.selectedDate,
          deltaDays,
          curr.metrics.monthKey
        )
      )
    }
  }

  fun selectToday() {
    _uiState.update { it.copy(selectedDate = MessCreditEngine.dateKey()) }
  }

  fun setDate(dateKey: String) {
    val (minD, maxD) = MessCreditEngine.monthBounds(_uiState.value.metrics.monthKey)
    val clamped = when {
      dateKey < minD -> minD
      dateKey > maxD -> maxD
      else -> dateKey
    }
    _uiState.update { it.copy(selectedDate = clamped) }
  }

  fun setSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun setCategory(category: String) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun setLogScope(scope: LogScope) {
    _uiState.update { it.copy(logScope = scope) }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  private fun showToast(msg: String) {
    _uiState.update { it.copy(toastMessage = msg) }
  }

  companion object {
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ROLLOVER_DISMISSED_PREFIX = "rollover_dismissed_"
  }
}
