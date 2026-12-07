package com.architmishra.messledger

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.architmishra.messledger.ui.LoginScreen
import com.architmishra.messledger.ui.MessDashboardScreen
import com.architmishra.messledger.ui.MessViewModel

@Composable
fun MainNavigation(
  viewModel: MessViewModel = viewModel(),
  isDarkTheme: Boolean = false
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  Crossfade(targetState = uiState.userUid != null, label = "authCrossfade") { loggedIn ->
    if (!loggedIn) {
      LoginScreen(
        isBusy = uiState.isAuthBusy,
        errorText = uiState.authError,
        isDarkTheme = isDarkTheme,
        onToggleTheme = { viewModel.toggleDarkLight(isDarkTheme) },
        onGoogleClick = { viewModel.signInWithGoogle(context) },
        onSignInEmail = { email, password ->
          viewModel.signInWithEmail(email, password)
        },
        onSignUpEmail = { email, password, confirmPassword, name ->
          viewModel.registerWithEmail(email, password, confirmPassword, name)
        }
      )
    } else {
      MessDashboardScreen(
        uiState = uiState,
        isDarkTheme = isDarkTheme,
        onToggleTheme = { viewModel.toggleDarkLight(isDarkTheme) },
        onSaveQuota = viewModel::saveMonthlyQuota,
        onToggleQuotaEditor = viewModel::toggleQuotaEditor,
        onDismissRolloverBanner = viewModel::dismissRolloverBanner,
        onAddFoodItem = viewModel::addFoodItem,
        onUpdateFoodItem = viewModel::updateFoodItem,
        onDeleteFoodItem = viewModel::deleteFoodItem,
        onToggleMealChecked = viewModel::toggleMealChecked,
        onIncrementMeal = viewModel::incrementMeal,
        onDecrementMeal = viewModel::decrementMeal,
        onRemoveLog = viewModel::removeLog,
        onShiftDate = viewModel::shiftDate,
        onSelectToday = viewModel::selectToday,
        onSetDate = viewModel::setDate,
        onSearchChange = viewModel::setSearchQuery,
        onCategoryChange = viewModel::setCategory,
        onLogScopeChange = viewModel::setLogScope,
        onSignOut = viewModel::signOut,
        onClearToast = viewModel::clearToast
      )
    }
  }
}
