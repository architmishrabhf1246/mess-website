(function () {
  'use strict';

  const CE = window.CreditEngine;
  const AE = window.AuthEngine;

  const ITEMS_PER_PAGE = 3;

  let currentAccount = null;
  let state = null;
  let cloudUid = null;
  let cloudUnsub = null;
  let cloudAuthBound = false;
  let authMode = 'signin'; // 'signin' | 'signup'
  let selectedDate = CE.getDateKey(new Date());
  let activeCategory = 'All';
  let searchQuery = '';
  let currentChecklistPage = 0;
  let totalChecklistPages = 1;
  let checklistScrollTimer = null;
  let logScope = 'date'; // 'date' | 'month'
  let quotaFormOpen = true;
  let toastTimer = null;
  let googleInitializedForClientId = '';

  // Login DOM
  const loginView = document.getElementById('loginView');
  const appView = document.getElementById('appView');
  const googleBtnContainer = document.getElementById('googleBtnContainer');
  const googleSetupPrompt = document.getElementById('googleSetupPrompt');
  const googleFallbackBtn = document.getElementById('googleFallbackBtn');
  const googleStatusHint = document.getElementById('googleStatusHint');
  const authModeSignInBtn = document.getElementById('authModeSignInBtn');
  const authModeSignUpBtn = document.getElementById('authModeSignUpBtn');
  const emailLoginForm = document.getElementById('emailLoginForm');
  const loginNameField = document.getElementById('loginNameField');
  const loginEmailInput = document.getElementById('loginEmailInput');
  const loginNameInput = document.getElementById('loginNameInput');
  const loginPasswordInput = document.getElementById('loginPasswordInput');
  const loginConfirmField = document.getElementById('loginConfirmField');
  const loginConfirmPasswordInput = document.getElementById('loginConfirmPasswordInput');
  const emailSubmitBtn = document.getElementById('emailSubmitBtn');
  const loginErrorText = document.getElementById('loginErrorText');
  const cloudConnectBanner = document.getElementById('cloudConnectBanner');
  const connectCloudBtn = document.getElementById('connectCloudBtn');
  const savedAccountsSection = document.getElementById('savedAccountsSection');
  const savedAccountsList = document.getElementById('savedAccountsList');

  // Google Setup Dialog DOM
  const googleSetupDialog = document.getElementById('googleSetupDialog');
  const googleSetupForm = document.getElementById('googleSetupForm');
  const closeGoogleSetupBtn = document.getElementById('closeGoogleSetupBtn');
  const currentOriginCode = document.getElementById('currentOriginCode');
  const copyOriginBtn = document.getElementById('copyOriginBtn');
  const googleClientIdInput = document.getElementById('googleClientIdInput');
  const clearGoogleClientIdBtn = document.getElementById('clearGoogleClientIdBtn');

  // User Topbar & Legacy Banner DOM
  const userAvatarImg = document.getElementById('userAvatarImg');
  const userAvatarFallback = document.getElementById('userAvatarFallback');
  const userDisplayName = document.getElementById('userDisplayName');
  const userEmailText = document.getElementById('userEmailText');
  const logoutBtn = document.getElementById('logoutBtn');
  const legacyMigrateBanner = document.getElementById('legacyMigrateBanner');
  const importLegacyBtn = document.getElementById('importLegacyBtn');
  const dismissLegacyBtn = document.getElementById('dismissLegacyBtn');

  // App DOM
  const headerMonthInfo = document.getElementById('headerMonthInfo');
  const rolloverBanner = document.getElementById('rolloverBanner');
  const dismissBannerBtn = document.getElementById('dismissBannerBtn');

  const balanceCard = document.getElementById('balanceCard');
  const remainingValue = document.getElementById('remainingValue');
  const quotaProgressFill = document.getElementById('quotaProgressFill');
  const quotaDisplayValue = document.getElementById('quotaDisplayValue');
  const spentPercentValue = document.getElementById('spentPercentValue');
  const editQuotaToggleBtn = document.getElementById('editQuotaToggleBtn');
  const quotaForm = document.getElementById('quotaForm');
  const quotaInput = document.getElementById('quotaInput');
  const quotaHint = document.getElementById('quotaHint');

  const daysLeftBadge = document.getElementById('daysLeftBadge');
  const dailyAllowanceValue = document.getElementById('dailyAllowanceValue');
  const dailyFormulaNote = document.getElementById('dailyFormulaNote');
  const todayShareValue = document.getElementById('todayShareValue');
  const spentTodayValue = document.getElementById('spentTodayValue');
  const leftTodayLabel = document.getElementById('leftTodayLabel');
  const leftTodayValue = document.getElementById('leftTodayValue');
  const leftTodayRow = leftTodayValue.closest('.pace-row');

  const activeMonthBadge = document.getElementById('activeMonthBadge');
  const totalSpentValue = document.getElementById('totalSpentValue');
  const mealCountValue = document.getElementById('mealCountValue');
  const savedItemsCountValue = document.getElementById('savedItemsCountValue');
  const afterTodayValue = document.getElementById('afterTodayValue');

  const prevDateBtn = document.getElementById('prevDateBtn');
  const nextDateBtn = document.getElementById('nextDateBtn');
  const selectedDateInput = document.getElementById('selectedDateInput');
  const todayDateBtn = document.getElementById('todayDateBtn');
  const itemSearchInput = document.getElementById('itemSearchInput');
  const jumpToAddBtn = document.getElementById('jumpToAddBtn');
  const categoryFilterBar = document.getElementById('categoryFilterBar');
  const checklistContainer = document.getElementById('checklistContainer');
  const checklistPager = document.getElementById('checklistPager');
  const prevChecklistPageBtn = document.getElementById('prevChecklistPageBtn');
  const checklistPagerDots = document.getElementById('checklistPagerDots');
  const checklistPagerLabel = document.getElementById('checklistPagerLabel');
  const nextChecklistPageBtn = document.getElementById('nextChecklistPageBtn');

  const addItemForm = document.getElementById('addItemForm');
  const itemNameInput = document.getElementById('itemNameInput');
  const itemRateInput = document.getElementById('itemRateInput');
  const itemCategorySelect = document.getElementById('itemCategorySelect');
  const logImmediatelyCheck = document.getElementById('logImmediatelyCheck');
  const logImmediatelyQtyWrap = document.getElementById('logImmediatelyQtyWrap');
  const logImmediatelyQty = document.getElementById('logImmediatelyQty');
  const logImmediatelyDateLabel = document.getElementById('logImmediatelyDateLabel');

  const logScopeDateBtn = document.getElementById('logScopeDateBtn');
  const logScopeMonthBtn = document.getElementById('logScopeMonthBtn');
  const logSubtitle = document.getElementById('logSubtitle');
  const logList = document.getElementById('logList');

  const editItemDialog = document.getElementById('editItemDialog');
  const editItemForm = document.getElementById('editItemForm');
  const editItemId = document.getElementById('editItemId');
  const editItemName = document.getElementById('editItemName');
  const editItemRate = document.getElementById('editItemRate');
  const editItemCategory = document.getElementById('editItemCategory');
  const closeEditDialogBtn = document.getElementById('closeEditDialogBtn');
  const cancelEditDialogBtn = document.getElementById('cancelEditDialogBtn');

  const historyBtn = document.getElementById('historyBtn');
  const historyCountBadge = document.getElementById('historyCountBadge');
  const historyDialog = document.getElementById('historyDialog');
  const closeHistoryDialogBtn = document.getElementById('closeHistoryDialogBtn');
  const historyList = document.getElementById('historyList');

  const backupBtn = document.getElementById('backupBtn');
  const backupDialog = document.getElementById('backupDialog');
  const closeBackupDialogBtn = document.getElementById('closeBackupDialogBtn');
  const exportDataBtn = document.getElementById('exportDataBtn');
  const importDataInput = document.getElementById('importDataInput');

  const toastEl = document.getElementById('toast');

  // --- Auth & Account Persistence ---

  function loadAccounts() {
    try {
      const raw = localStorage.getItem(AE.ACCOUNTS_KEY);
      return raw ? AE.normalizeAccountsList(JSON.parse(raw)) : [];
    } catch {
      return [];
    }
  }

  function saveAccounts(accounts) {
    localStorage.setItem(AE.ACCOUNTS_KEY, JSON.stringify(accounts));
  }

  function loadSession() {
    try {
      const raw = localStorage.getItem(AE.SESSION_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      if (!parsed || !AE.isValidEmail(parsed.email)) return null;
      return parsed;
    } catch {
      return null;
    }
  }

  function saveSession(account) {
    localStorage.setItem(
      AE.SESSION_KEY,
      JSON.stringify({
        email: account.email,
        provider: account.provider,
        loggedInAt: new Date().toISOString()
      })
    );
  }

  function clearSession() {
    localStorage.removeItem(AE.SESSION_KEY);
  }

  function getGoogleClientId() {
    const override = (localStorage.getItem(AE.GOOGLE_CLIENT_ID_OVERRIDE_KEY) || '').trim();
    if (override) return override;
    const configured =
      window.MESS_CONFIG && typeof window.MESS_CONFIG.GOOGLE_CLIENT_ID === 'string'
        ? window.MESS_CONFIG.GOOGLE_CLIENT_ID.trim()
        : '';
    return configured;
  }

  function loadUserState(email) {
    const now = new Date();
    const key = AE.getUserStorageKey(email);
    try {
      const raw = localStorage.getItem(key);
      if (!raw) return CE.createInitialState(now);
      const parsed = JSON.parse(raw);
      const prevMonth = parsed && parsed.activeMonth;
      const normalized = CE.normalizeState(parsed, now);
      if (prevMonth && prevMonth !== normalized.activeMonth) {
        localStorage.setItem(key, JSON.stringify(normalized));
        sessionStorage.setItem(`mess_just_rolled_over:${email}`, normalized.activeMonth);
      }
      return normalized;
    } catch (err) {
      console.error('Failed to load user state:', err);
      return CE.createInitialState(now);
    }
  }

  function saveState(nextState) {
    state = nextState;
    if (!currentAccount) return;
    try {
      const key = AE.getUserStorageKey(currentAccount.email);
      localStorage.setItem(key, JSON.stringify(state));
    } catch (err) {
      console.error('Failed to save user state:', err);
      showToast('Could not save to browser storage.');
    }
  }

  function hasLegacyDataAvailable(email) {
    if (localStorage.getItem(`mess_legacy_handled:${email}`) === '1') return false;
    try {
      const raw = localStorage.getItem(CE.STORAGE_KEY);
      if (!raw) return false;
      const parsed = JSON.parse(raw);
      return Boolean(
        parsed &&
          (Number(parsed.monthlyQuota) > 0 ||
            (Array.isArray(parsed.foodItems) && parsed.foodItems.length > 0) ||
            (Array.isArray(parsed.logs) && parsed.logs.length > 0))
      );
    } catch {
      return false;
    }
  }

  function stopCloudSync() {
    if (cloudUnsub) {
      cloudUnsub();
      cloudUnsub = null;
    }
    cloudUid = null;
  }

  function applyRemoteLedger(remote) {
    if (!currentAccount) return;
    const now = new Date();
    const activeMonthKey = CE.getMonthKey(now);

    const pendingKey = `mess_pending_cloud_upload:${currentAccount.email}`;
    const pendingRaw = sessionStorage.getItem(pendingKey);
    if (pendingRaw) {
      sessionStorage.removeItem(pendingKey);
      try {
        const pendingState = CE.normalizeState(JSON.parse(pendingRaw), now);
        window.MessCloud.migrateLocalStateToCloud(cloudUid, pendingState).catch((err) => {
          console.error('Pending cloud upload failed:', err);
        });
        return;
      } catch {
        // Fall through to normal sync
      }
    }

    const remoteHasData =
      remote.foodItems.length > 0 ||
      remote.logs.length > 0 ||
      Array.from(remote.monthsMap.values()).some((m) => Number(m.monthlyQuota) > 0);

    if (!remoteHasData) {
      const migratedFlag = `mess_cloud_migrated:${cloudUid}`;
      const hasLocalData =
        state &&
        (state.monthlyQuota > 0 ||
          state.quotaSetForMonth ||
          state.foodItems.length > 0 ||
          state.logs.length > 0 ||
          state.history.length > 0);
      if (hasLocalData && localStorage.getItem(migratedFlag) !== '1') {
        localStorage.setItem(migratedFlag, '1');
        window.MessCloud.migrateLocalStateToCloud(cloudUid, state).catch((err) => {
          console.error('Cloud migration failed:', err);
        });
        return;
      }
    }

    const activeMonthDoc = remote.monthsMap.get(activeMonthKey);
    const currentLogs = remote.logs.filter((l) => l.monthKey === activeMonthKey || l.date.startsWith(activeMonthKey));

    const logsByMonth = new Map();
    for (const log of remote.logs) {
      const mk = log.monthKey || String(log.date || '').slice(0, 7);
      if (!mk || mk >= activeMonthKey) continue;
      if (!logsByMonth.has(mk)) logsByMonth.set(mk, []);
      logsByMonth.get(mk).push(log);
    }

    const historyKeys = new Set([...logsByMonth.keys()]);
    for (const [mk] of remote.monthsMap.entries()) {
      if (mk < activeMonthKey) historyKeys.add(mk);
    }

    const history = Array.from(historyKeys)
      .sort((a, b) => (a < b ? 1 : -1))
      .map((mk) => {
        const mDoc = remote.monthsMap.get(mk);
        const mLogs = logsByMonth.get(mk) || [];
        const quota = CE.roundCredits(mDoc ? mDoc.monthlyQuota : 0);
        const spent = CE.roundCredits(mLogs.reduce((sum, l) => sum + CE.roundCredits(l.rate), 0));
        return {
          month: mk,
          quota,
          spent,
          remaining: CE.roundCredits(quota - spent),
          mealCount: mLogs.length,
          logs: mLogs
        };
      })
      .filter((h) => h.quota > 0 || h.mealCount > 0);

    const nextState = {
      version: 1,
      activeMonth: activeMonthKey,
      monthlyQuota: CE.roundCredits(activeMonthDoc ? activeMonthDoc.monthlyQuota : 0),
      quotaSetForMonth: Boolean(activeMonthDoc && activeMonthDoc.quotaSetForMonth),
      foodItems: remote.foodItems.map((item) => ({
        id: item.id,
        name: item.name,
        rate: CE.roundCredits(item.rate),
        category: item.category,
        createdAt: item.createdAt
      })),
      logs: currentLogs.map((l) => ({
        id: l.id,
        itemId: l.itemId,
        name: l.name,
        rate: CE.roundCredits(l.rate),
        category: l.category,
        date: l.date,
        timestamp: l.timestamp
      })),
      history
    };

    saveState(nextState);
    if (document.activeElement !== quotaInput) {
      quotaFormOpen = !nextState.quotaSetForMonth;
    }
    renderUserChip();
    render();
  }

  function startCloudSync(uid) {
    if (!uid || !window.MessCloud || !window.MessCloud.isConfigured()) return;
    if (cloudUid === uid && cloudUnsub) return;
    stopCloudSync();
    cloudUid = uid;
    renderUserChip();
    cloudUnsub = window.MessCloud.subscribeUserLedger(
      uid,
      applyRemoteLedger,
      (err) => {
        console.error('Firestore listener error:', err);
      }
    );
  }

  function cloudSync(action) {
    if (!cloudUid || !window.MessCloud || !window.MessCloud.isConfigured()) return;
    Promise.resolve(action(cloudUid)).catch((err) => {
      console.error('Cloud sync write error:', err);
      showToast('Saved locally — cloud sync will retry when online.');
    });
  }

  function enterAccount(account, uidOverride) {
    currentAccount = account;
    saveSession(account);
    state = loadUserState(account.email);
    selectedDate = CE.getDateKey(new Date());
    activeCategory = 'All';
    searchQuery = '';
    itemSearchInput.value = '';
    quotaFormOpen = !state.quotaSetForMonth;

    loginErrorText.hidden = true;
    loginView.hidden = true;
    appView.hidden = false;

    const fbUser = window.MessCloud && window.MessCloud.getCurrentUser();
    const effectiveUid =
      uidOverride ||
      (fbUser && fbUser.email && AE.normalizeEmail(fbUser.email) === account.email ? fbUser.uid : null);
    if (effectiveUid) {
      startCloudSync(effectiveUid);
    } else {
      stopCloudSync();
    }

    renderUserChip();
    render();
    showToast(`Signed in as ${account.name}`);
  }

  async function signOutToLogin() {
    stopCloudSync();
    clearSession();
    currentAccount = null;
    state = null;
    if (window.MessCloud && window.MessCloud.isConfigured()) {
      try {
        await window.MessCloud.signOut();
      } catch {
        // Ignore Firebase sign-out errors
      }
    }
    if (window.google && window.google.accounts && window.google.accounts.id) {
      try {
        window.google.accounts.id.disableAutoSelect();
      } catch {
        // Ignore GIS errors
      }
    }
    appView.hidden = true;
    loginView.hidden = false;
    loginPasswordInput.value = '';
    loginErrorText.hidden = true;
    renderLoginView();
  }

  function renderUserChip() {
    if (!currentAccount) return;
    userDisplayName.textContent = currentAccount.name;
    userEmailText.textContent = cloudUid
      ? `${currentAccount.email} • Cloud`
      : `${currentAccount.email} • Local`;

    if (currentAccount.picture) {
      userAvatarImg.src = currentAccount.picture;
      userAvatarImg.hidden = false;
      userAvatarFallback.hidden = true;
    } else {
      userAvatarImg.hidden = true;
      userAvatarFallback.hidden = false;
      userAvatarFallback.textContent = (currentAccount.name || currentAccount.email)
        .charAt(0)
        .toUpperCase();
    }
  }

  async function waitForMessCloud(timeoutMs = 2500) {
    if (window.MessCloud) return window.MessCloud;
    return new Promise((resolve) => {
      const done = () => {
        window.removeEventListener('messcloud-ready', onReady);
        clearTimeout(timer);
        resolve(window.MessCloud || null);
      };
      const onReady = () => done();
      const timer = setTimeout(done, timeoutMs);
      window.addEventListener('messcloud-ready', onReady);
    });
  }

  async function handleGoogleCredentialResponse(response) {
    if (!response || !response.credential) {
      showLoginError('Google sign-in did not return a credential.');
      return;
    }
    try {
      const accounts = loadAccounts();
      const res = AE.signInWithGoogleJwt(accounts, response.credential, new Date());
      saveAccounts(res.accounts);

      let uid = null;
      const mc = await waitForMessCloud();
      if (mc && mc.isConfigured()) {
        try {
          const fbUser = await mc.signInWithGoogleIdToken(response.credential);
          uid = fbUser ? fbUser.uid : null;
        } catch (fbErr) {
          console.error('Firebase Google auth failed:', fbErr);
        }
      }

      enterAccount(res.account, uid);
    } catch (err) {
      showLoginError(err.message || 'Google sign-in failed.');
    }
  }

  function initGoogleSignIn() {
    const clientId = getGoogleClientId();
    const hasGis = Boolean(window.google && window.google.accounts && window.google.accounts.id);

    if (!clientId) {
      googleBtnContainer.hidden = true;
      googleSetupPrompt.hidden = false;
      googleStatusHint.textContent =
        'Uses signed-in Google accounts in your browser (click to connect Client ID).';
      return false;
    }

    if (!hasGis) {
      googleBtnContainer.hidden = true;
      googleSetupPrompt.hidden = false;
      googleStatusHint.textContent =
        'Loading Google Sign-In... If offline, use email sign-in below.';
      return false;
    }

    if (googleInitializedForClientId !== clientId) {
      window.google.accounts.id.initialize({
        client_id: clientId,
        callback: handleGoogleCredentialResponse,
        auto_select: false,
        cancel_on_tap_outside: true,
        error_callback: () => {
          showLoginError('Google Sign-In failed. Check that this origin is authorized in Google Cloud Console.');
        }
      });
      const btnWidth = Math.min(
        380,
        Math.max(240, (googleBtnContainer.parentElement && googleBtnContainer.parentElement.clientWidth) || 360)
      );
      googleBtnContainer.innerHTML = '';
      window.google.accounts.id.renderButton(googleBtnContainer, {
        theme: 'outline',
        size: 'large',
        shape: 'rectangular',
        text: 'continue_with',
        width: btnWidth
      });
      googleInitializedForClientId = clientId;
    }

    googleBtnContainer.hidden = false;
    googleSetupPrompt.hidden = true;
    return true;
  }

  function showLoginError(msg) {
    loginErrorText.textContent = msg;
    loginErrorText.hidden = false;
  }

  function renderLoginView() {
    initGoogleSignIn();
    const accounts = loadAccounts();
    savedAccountsList.innerHTML = '';

    if (accounts.length === 0) {
      savedAccountsSection.hidden = true;
      return;
    }

    savedAccountsSection.hidden = false;
    for (const acc of accounts) {
      const row = document.createElement('div');
      row.className = 'saved-account-row';

      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'saved-account-btn';

      if (acc.picture) {
        const img = document.createElement('img');
        img.className = 'user-avatar-img';
        img.src = acc.picture;
        img.alt = '';
        btn.appendChild(img);
      } else {
        const fb = document.createElement('span');
        fb.className = 'user-avatar-fallback';
        fb.textContent = (acc.name || acc.email).charAt(0).toUpperCase();
        btn.appendChild(fb);
      }

      const meta = document.createElement('div');
      meta.className = 'saved-account-meta';
      const nameEl = document.createElement('span');
      nameEl.className = 'saved-account-name';
      nameEl.textContent = acc.name;
      const emailEl = document.createElement('span');
      emailEl.className = 'saved-account-email';
      emailEl.textContent = `${acc.email} • ${acc.provider === 'google' ? 'Google' : 'Email'}`;
      meta.append(nameEl, emailEl);
      btn.appendChild(meta);

      btn.addEventListener('click', async () => {
        if (acc.passwordHash) {
          setAuthMode('signin');
          loginEmailInput.value = acc.email;
          loginPasswordInput.focus();
          showLoginError('Enter your password above to sign in to this account.');
          return;
        }
        const refreshed = AE.upsertAccount(loadAccounts(), acc, new Date());
        saveAccounts(refreshed.accounts);
        enterAccount(refreshed.account);
      });

      const removeBtn = document.createElement('button');
      removeBtn.type = 'button';
      removeBtn.className = 'btn btn-icon danger';
      removeBtn.title = 'Remove from this device list';
      removeBtn.setAttribute('aria-label', `Remove ${acc.email} from saved list`);
      removeBtn.textContent = '×';
      removeBtn.addEventListener('click', () => {
        saveAccounts(AE.removeAccountFromList(loadAccounts(), acc.email));
        renderLoginView();
      });

      row.append(btn, removeBtn);
      savedAccountsList.appendChild(row);
    }
  }

  // --- App Logic ---

  function checkMonthRollover(showNotification) {
    if (!currentAccount || !state) return;
    const now = new Date();
    const res = CE.ensureCurrentMonth(state, now);
    if (res.rolledOver) {
      saveState(res.state);
      selectedDate = CE.getDateKey(now);
      quotaFormOpen = true;
      sessionStorage.setItem(`mess_just_rolled_over:${currentAccount.email}`, res.state.activeMonth);
      render();
      if (showNotification) {
        showToast('1st of the month! Credits reset to 0 — enter your new quota.');
      }
    }
  }

  function showToast(message) {
    toastEl.textContent = message;
    toastEl.hidden = false;
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toastEl.hidden = true;
    }, 3000);
  }

  function getMonthBounds(monthKey) {
    const [y, m] = monthKey.split('-').map(Number);
    const totalDays = CE.getDaysInMonth(y, m - 1);
    const mm = String(m).padStart(2, '0');
    const ddEnd = String(totalDays).padStart(2, '0');
    return {
      min: `${y}-${mm}-01`,
      max: `${y}-${mm}-${ddEnd}`
    };
  }

  function clampDateToMonth(dateKey, monthKey) {
    const { min, max } = getMonthBounds(monthKey);
    if (!dateKey || dateKey < min) return min;
    if (dateKey > max) return max;
    return dateKey;
  }

  function shiftDate(dateKey, deltaDays) {
    const [y, m, d] = dateKey.split('-').map(Number);
    const dt = new Date(y, m - 1, d + deltaDays);
    return clampDateToMonth(CE.getDateKey(dt), state.activeMonth);
  }

  function formatFriendlyDate(dateKey) {
    const todayKey = CE.getDateKey(new Date());
    if (dateKey === todayKey) return 'Today';
    const [y, m, d] = dateKey.split('-').map(Number);
    const dt = new Date(y, m - 1, d);
    return dt.toLocaleDateString(undefined, { month: 'short', day: 'numeric', weekday: 'short' });
  }

  function render() {
    if (!currentAccount || !state) return;
    const now = new Date();
    const metrics = CE.computeMetrics(state, now);
    selectedDate = clampDateToMonth(selectedDate, state.activeMonth);

    headerMonthInfo.textContent = `${metrics.monthLabel} • Day ${metrics.dayOfMonth} of ${metrics.totalDaysInMonth} • Resets on the 1st`;

    const rolledOverFlag =
      sessionStorage.getItem(`mess_just_rolled_over:${currentAccount.email}`) === state.activeMonth;
    rolloverBanner.hidden = !(rolledOverFlag && !state.quotaSetForMonth);

    cloudConnectBanner.hidden = Boolean(cloudUid);
    legacyMigrateBanner.hidden = !hasLegacyDataAvailable(currentAccount.email);

    // Card 1: Balance & Quota
    remainingValue.textContent = CE.formatCredits(metrics.remaining);
    balanceCard.classList.toggle('is-over', metrics.isOverBudget);

    quotaDisplayValue.textContent = CE.formatCredits(metrics.quota);
    spentPercentValue.textContent =
      metrics.quota > 0 ? `${Math.round((metrics.totalSpent / metrics.quota) * 100)}%` : '0%';

    quotaProgressFill.style.width = `${metrics.spentPercent}%`;
    quotaProgressFill.classList.remove('warn', 'danger');
    if (metrics.isOverBudget || metrics.spentPercent >= 95) {
      quotaProgressFill.classList.add('danger');
    } else if (metrics.spentPercent >= 75) {
      quotaProgressFill.classList.add('warn');
    }

    editQuotaToggleBtn.textContent = quotaFormOpen
      ? state.quotaSetForMonth
        ? 'Cancel'
        : 'Enter Quota'
      : 'Edit Quota';
    quotaForm.hidden = !quotaFormOpen;
    if (quotaFormOpen && document.activeElement !== quotaInput) {
      quotaInput.value = state.quotaSetForMonth ? String(metrics.quota) : '';
    }
    quotaHint.textContent = state.quotaSetForMonth
      ? 'Resets automatically to 0 on the 1st of next month.'
      : 'Credits are 0 for the new month — enter your quota to begin.';

    // Card 2: Daily Allowance
    const dayWord = metrics.daysLeftIncludingToday === 1 ? 'day' : 'days';
    daysLeftBadge.textContent = `${metrics.daysLeftIncludingToday} ${dayWord} left`;
    dailyAllowanceValue.textContent = CE.formatCredits(metrics.dailyAllowanceLive);
    dailyFormulaNote.textContent = `${CE.formatCredits(Math.max(0, metrics.remaining))} ÷ ${metrics.daysLeftIncludingToday} ${dayWord} left (incl. today)`;

    todayShareValue.textContent = CE.formatCredits(metrics.todayAllowance);
    spentTodayValue.textContent = CE.formatCredits(metrics.spentToday);

    leftTodayRow.classList.remove('over', 'good');
    if (metrics.remainingForToday < 0) {
      leftTodayLabel.textContent = 'Over today’s share';
      leftTodayValue.textContent = CE.formatCredits(Math.abs(metrics.remainingForToday));
      leftTodayRow.classList.add('over');
    } else {
      leftTodayLabel.textContent = 'Left for today';
      leftTodayValue.textContent = CE.formatCredits(metrics.remainingForToday);
      if (metrics.quota > 0) leftTodayRow.classList.add('good');
    }

    // Card 3: Month Summary
    activeMonthBadge.textContent = metrics.monthLabel;
    totalSpentValue.textContent = CE.formatCredits(metrics.totalSpent);
    mealCountValue.textContent = String(metrics.mealCountThisMonth);
    savedItemsCountValue.textContent = String(state.foodItems.length);
    afterTodayValue.textContent =
      metrics.daysAfterToday > 0 ? CE.formatCredits(metrics.perDayAfterToday) : 'Last day';

    // Date Controls
    const bounds = getMonthBounds(state.activeMonth);
    selectedDateInput.min = bounds.min;
    selectedDateInput.max = bounds.max;
    selectedDateInput.value = selectedDate;
    prevDateBtn.disabled = selectedDate <= bounds.min;
    nextDateBtn.disabled = selectedDate >= bounds.max;
    todayDateBtn.disabled = selectedDate === metrics.todayKey;
    logImmediatelyDateLabel.textContent =
      selectedDate === metrics.todayKey ? 'today' : formatFriendlyDate(selectedDate);

    // History badge
    if (state.history.length > 0) {
      historyCountBadge.hidden = false;
      historyCountBadge.textContent = String(state.history.length);
    } else {
      historyCountBadge.hidden = true;
    }

    renderCategoryPills();
    renderChecklist();
    renderLogs();
  }

  function renderCategoryPills() {
    const categories = ['All', ...CE.DEFAULT_CATEGORIES];
    categoryFilterBar.innerHTML = '';
    for (const cat of categories) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `cat-pill${activeCategory === cat ? ' active' : ''}`;
      btn.textContent = cat;
      btn.addEventListener('click', () => {
        activeCategory = cat;
        currentChecklistPage = 0;
        renderCategoryPills();
        renderChecklist();
      });
      categoryFilterBar.appendChild(btn);
    }
  }

  function buildMealRow(item) {
    const count = CE.getItemCountForDate(state, item.id, selectedDate);
    const isChecked = count > 0;

    const row = document.createElement('div');
    row.className = `meal-row${isChecked ? ' checked' : ''}`;

    const label = document.createElement('label');
    label.className = 'meal-check-label';

    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox';
    checkbox.className = 'meal-checkbox';
    checkbox.checked = isChecked;
    checkbox.setAttribute('aria-label', `Check ${item.name} (${CE.formatCredits(item.rate)} credits)`);
    checkbox.addEventListener('change', () => {
      const prevIds = new Set(state.logs.map((l) => l.id));
      const next = CE.toggleMealCheckedForDate(
        state,
        item.id,
        checkbox.checked,
        selectedDate,
        new Date()
      );
      const addedLogs = next.logs.filter((l) => !prevIds.has(l.id));
      const removedIds = state.logs
        .filter((l) => l.itemId === item.id && l.date === selectedDate)
        .map((l) => l.id);
      saveState(next);
      render();
      if (checkbox.checked) {
        for (const l of addedLogs) cloudSync((uid) => window.MessCloud.createLogDoc(uid, l));
      } else {
        cloudSync((uid) => window.MessCloud.deleteLogDocs(uid, removedIds));
      }
      showToast(
        checkbox.checked
          ? `Deducted ${CE.formatCredits(item.rate)} for ${item.name}`
          : `Restored ${CE.formatCredits(item.rate)} for ${item.name}`
      );
    });

    const info = document.createElement('div');
    info.className = 'meal-info';

    const nameEl = document.createElement('span');
    nameEl.className = 'meal-name';
    nameEl.textContent = item.name;

    const subEl = document.createElement('span');
    subEl.className = 'meal-sub';
    const catSpan = document.createElement('span');
    catSpan.className = 'meal-cat';
    catSpan.textContent = item.category;
    subEl.appendChild(catSpan);

    if (isChecked) {
      const totalForItem = CE.roundCredits(item.rate * count);
      const dedSpan = document.createElement('span');
      dedSpan.textContent = `-${CE.formatCredits(totalForItem)} on ${formatFriendlyDate(selectedDate)}`;
      subEl.appendChild(dedSpan);
    }

    info.append(nameEl, subEl);
    label.append(checkbox, info);

    const actions = document.createElement('div');
    actions.className = 'meal-actions';

    const rateTag = document.createElement('span');
    rateTag.className = 'rate-tag';
    rateTag.textContent = `${CE.formatCredits(item.rate)} cr`;
    actions.appendChild(rateTag);

    const stepper = document.createElement('div');
    stepper.className = 'qty-stepper';

    const minusBtn = document.createElement('button');
    minusBtn.type = 'button';
    minusBtn.className = 'qty-btn';
    minusBtn.title = 'Remove one serving';
    minusBtn.setAttribute('aria-label', `Decrease ${item.name} quantity`);
    minusBtn.textContent = '−';
    minusBtn.disabled = count === 0;
    minusBtn.addEventListener('click', () => {
      if (count <= 0) return;
      const next = CE.unlogLatestMealForDate(state, item.id, selectedDate, new Date());
      const nextIds = new Set(next.logs.map((l) => l.id));
      const removedIds = state.logs.filter((l) => !nextIds.has(l.id)).map((l) => l.id);
      saveState(next);
      render();
      cloudSync((uid) => window.MessCloud.deleteLogDocs(uid, removedIds));
      showToast(`Removed 1 ${item.name} (+${CE.formatCredits(item.rate)})`);
    });

    const qtyVal = document.createElement('span');
    qtyVal.className = 'qty-count';
    qtyVal.textContent = count > 0 ? `×${count}` : '0';

    const plusBtn = document.createElement('button');
    plusBtn.type = 'button';
    plusBtn.className = 'qty-btn';
    plusBtn.title = 'Add serving';
    plusBtn.setAttribute('aria-label', `Increase ${item.name} quantity`);
    plusBtn.textContent = '+';
    plusBtn.addEventListener('click', () => {
      const prevIds = new Set(state.logs.map((l) => l.id));
      const next = CE.logMealForDate(state, item.id, selectedDate, new Date());
      const addedLogs = next.logs.filter((l) => !prevIds.has(l.id));
      saveState(next);
      render();
      for (const l of addedLogs) cloudSync((uid) => window.MessCloud.createLogDoc(uid, l));
      showToast(`${item.name} ×${count + 1} (-${CE.formatCredits(item.rate)})`);
    });

    stepper.append(minusBtn, qtyVal, plusBtn);
    actions.appendChild(stepper);

    const rowTools = document.createElement('div');
    rowTools.className = 'row-tools';

    const editBtn = document.createElement('button');
    editBtn.type = 'button';
    editBtn.className = 'btn btn-icon';
    editBtn.title = 'Edit item';
    editBtn.setAttribute('aria-label', `Edit ${item.name}`);
    editBtn.textContent = '✎';
    editBtn.addEventListener('click', () => openEditDialog(item));

    const delBtn = document.createElement('button');
    delBtn.type = 'button';
    delBtn.className = 'btn btn-icon danger';
    delBtn.title = 'Delete food item';
    delBtn.setAttribute('aria-label', `Delete ${item.name}`);
    delBtn.textContent = '×';
    delBtn.addEventListener('click', () => {
      const next = CE.deleteFoodItem(state, item.id, new Date());
      saveState(next);
      render();
      cloudSync((uid) => window.MessCloud.deleteFoodItemDoc(uid, item.id));
      showToast(`Removed "${item.name}" from saved items`);
    });

    rowTools.append(editBtn, delBtn);
    actions.appendChild(rowTools);

    row.append(label, actions);
    return row;
  }

  function updateChecklistPagerUI() {
    if (totalChecklistPages <= 1) {
      checklistPager.hidden = true;
      return;
    }
    checklistPager.hidden = false;
    prevChecklistPageBtn.disabled = currentChecklistPage <= 0;
    nextChecklistPageBtn.disabled = currentChecklistPage >= totalChecklistPages - 1;
    checklistPagerLabel.textContent = `${currentChecklistPage + 1} / ${totalChecklistPages}`;

    checklistPagerDots.innerHTML = '';
    for (let i = 0; i < totalChecklistPages; i++) {
      const dot = document.createElement('button');
      dot.type = 'button';
      dot.className = `pager-dot${i === currentChecklistPage ? ' active' : ''}`;
      dot.setAttribute('aria-label', `Page ${i + 1} of ${totalChecklistPages}`);
      dot.addEventListener('click', () => goToChecklistPage(i));
      checklistPagerDots.appendChild(dot);
    }
  }

  function goToChecklistPage(pageIdx) {
    currentChecklistPage = Math.max(0, Math.min(totalChecklistPages - 1, pageIdx));
    const width = checklistContainer.clientWidth || 0;
    if (width > 0) {
      checklistContainer.scrollTo({
        left: currentChecklistPage * width,
        behavior: 'smooth'
      });
    }
    updateChecklistPagerUI();
  }

  function renderChecklist() {
    const query = searchQuery.trim().toLowerCase();
    const filtered = state.foodItems.filter((item) => {
      const matchesCategory = activeCategory === 'All' || item.category === activeCategory;
      const matchesQuery = !query || item.name.toLowerCase().includes(query);
      return matchesCategory && matchesQuery;
    });

    checklistContainer.innerHTML = '';

    if (state.foodItems.length === 0) {
      totalChecklistPages = 1;
      currentChecklistPage = 0;
      updateChecklistPagerUI();
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      const title = document.createElement('strong');
      title.textContent = 'No food items added yet';
      const desc = document.createElement('span');
      desc.textContent =
        'Add a meal and its rate in "Add Food Item" — once added, just check its box to subtract credits.';
      empty.append(title, desc);
      checklistContainer.appendChild(empty);
      return;
    }

    if (filtered.length === 0) {
      totalChecklistPages = 1;
      currentChecklistPage = 0;
      updateChecklistPagerUI();
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'No food items match your current filter.';
      checklistContainer.appendChild(empty);
      return;
    }

    totalChecklistPages = Math.ceil(filtered.length / ITEMS_PER_PAGE);
    if (currentChecklistPage >= totalChecklistPages) {
      currentChecklistPage = totalChecklistPages - 1;
    }

    for (let i = 0; i < filtered.length; i += ITEMS_PER_PAGE) {
      const pageEl = document.createElement('div');
      pageEl.className = 'checklist-page';
      const slice = filtered.slice(i, i + ITEMS_PER_PAGE);
      for (const item of slice) {
        pageEl.appendChild(buildMealRow(item));
      }
      checklistContainer.appendChild(pageEl);
    }

    // Preserve active swipe page across re-renders without smooth animation jump
    requestAnimationFrame(() => {
      const width = checklistContainer.clientWidth || 0;
      if (width > 0) {
        checklistContainer.scrollLeft = currentChecklistPage * width;
      }
    });

    updateChecklistPagerUI();
  }

  function renderLogs() {
    logScopeDateBtn.classList.toggle('active', logScope === 'date');
    logScopeMonthBtn.classList.toggle('active', logScope === 'month');

    const visibleLogs =
      logScope === 'date'
        ? state.logs.filter((l) => l.date === selectedDate)
        : state.logs;

    logSubtitle.textContent =
      logScope === 'date'
        ? `Meals checked on ${formatFriendlyDate(selectedDate)}`
        : `All meals checked in ${CE.getMonthLabel(state.activeMonth)}`;

    logList.innerHTML = '';

    if (visibleLogs.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent =
        logScope === 'date'
          ? `No meals checked for ${formatFriendlyDate(selectedDate)}.`
          : 'No meals logged yet this month.';
      logList.appendChild(empty);
      return;
    }

    for (const log of visibleLogs) {
      const row = document.createElement('div');
      row.className = 'log-item';

      const main = document.createElement('div');
      main.className = 'log-item-main';

      const name = document.createElement('span');
      name.className = 'log-item-name';
      name.textContent = log.name;

      const meta = document.createElement('span');
      meta.className = 'log-item-meta';
      const timeStr = new Date(log.timestamp).toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit'
      });
      meta.textContent = `${formatFriendlyDate(log.date)} • ${log.category} • ${timeStr}`;

      main.append(name, meta);

      const right = document.createElement('div');
      right.className = 'log-item-right';

      const amount = document.createElement('span');
      amount.className = 'log-amount';
      amount.textContent = `-${CE.formatCredits(log.rate)}`;

      const removeBtn = document.createElement('button');
      removeBtn.type = 'button';
      removeBtn.className = 'btn btn-icon danger';
      removeBtn.title = 'Remove entry and restore credits';
      removeBtn.setAttribute('aria-label', `Remove ${log.name}`);
      removeBtn.textContent = '×';
      removeBtn.addEventListener('click', () => {
        const next = CE.removeLogEntry(state, log.id, new Date());
        saveState(next);
        render();
        cloudSync((uid) => window.MessCloud.deleteLogDocs(uid, [log.id]));
        showToast(`Restored ${CE.formatCredits(log.rate)} credits`);
      });

      right.append(amount, removeBtn);
      row.append(main, right);
      logList.appendChild(row);
    }
  }

  function openEditDialog(item) {
    editItemId.value = item.id;
    editItemName.value = item.name;
    editItemRate.value = String(item.rate);
    editItemCategory.value = item.category;
    editItemDialog.showModal();
  }

  function renderHistoryDialog() {
    historyList.innerHTML = '';
    if (state.history.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent =
        'No archived months yet. Your first archive will appear here on the 1st of next month.';
      historyList.appendChild(empty);
      return;
    }

    for (const entry of state.history) {
      const card = document.createElement('div');
      card.className = 'history-card';

      const head = document.createElement('div');
      head.className = 'history-card-head';
      const title = document.createElement('strong');
      title.textContent = CE.getMonthLabel(entry.month);
      const countBadge = document.createElement('span');
      countBadge.className = 'badge badge-neutral';
      countBadge.textContent = `${entry.mealCount} meals`;
      head.append(title, countBadge);

      const stats = document.createElement('div');
      stats.className = 'history-stats';

      const cols = [
        ['Quota', CE.formatCredits(entry.quota)],
        ['Spent', CE.formatCredits(entry.spent)],
        ['Remaining', CE.formatCredits(entry.remaining)],
        ['Used %', entry.quota > 0 ? `${Math.round((entry.spent / entry.quota) * 100)}%` : '0%']
      ];

      for (const [labelText, valText] of cols) {
        const box = document.createElement('div');
        const lbl = document.createElement('span');
        lbl.textContent = labelText;
        const val = document.createElement('strong');
        val.textContent = valText;
        box.append(lbl, val);
        stats.appendChild(box);
      }

      card.append(head, stats);
      historyList.appendChild(card);
    }
  }

  // --- Event Listeners: Auth ---

  function setAuthMode(mode) {
    authMode = mode === 'signup' ? 'signup' : 'signin';
    const isSignup = authMode === 'signup';
    authModeSignInBtn.classList.toggle('active', !isSignup);
    authModeSignInBtn.setAttribute('aria-selected', String(!isSignup));
    authModeSignUpBtn.classList.toggle('active', isSignup);
    authModeSignUpBtn.setAttribute('aria-selected', String(isSignup));

    loginNameField.hidden = !isSignup;
    loginConfirmField.hidden = !isSignup;
    loginPasswordInput.placeholder = isSignup
      ? 'Create password (6+ chars)'
      : 'Enter password (6+ chars)';
    loginPasswordInput.autocomplete = isSignup ? 'new-password' : 'current-password';
    emailSubmitBtn.textContent = isSignup ? 'Create Account' : 'Sign In with Email';
    loginErrorText.hidden = true;
  }

  authModeSignInBtn.addEventListener('click', () => setAuthMode('signin'));
  authModeSignUpBtn.addEventListener('click', () => setAuthMode('signup'));

  connectCloudBtn.addEventListener('click', async () => {
    if (!currentAccount || !state) return;
    const emailToSync = currentAccount.email;
    sessionStorage.setItem(`mess_pending_cloud_upload:${emailToSync}`, JSON.stringify(state));
    await signOutToLogin();
    setAuthMode('signin');
    loginEmailInput.value = emailToSync;
    showToast('Sign in with Google or Password (6+ chars) to upload & sync your data!');
  });

  emailLoginForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    loginErrorText.hidden = true;
    try {
      const email = loginEmailInput.value;
      const name = loginNameInput.value;
      const password = loginPasswordInput.value;
      const confirmPwd = loginConfirmPasswordInput.value;
      const accounts = loadAccounts();

      let uid = null;
      const mc = await waitForMessCloud(2000);

      if (authMode === 'signup') {
        if (password.length < 6) {
          showLoginError('Password must be at least 6 characters.');
          return;
        }
        if (password !== confirmPwd) {
          showLoginError('Passwords do not match.');
          return;
        }
        if (!mc || !mc.isConfigured()) {
          showLoginError('Cloud service unavailable right now. Check your internet connection.');
          return;
        }
        const fbUser = await mc.registerWithEmail(email, password, name);
        uid = fbUser ? fbUser.uid : null;
      } else if (mc && mc.isConfigured()) {
        if (password.length >= 6) {
          const fbUser = await mc.signInWithEmailOnly(email, password);
          uid = fbUser ? fbUser.uid : null;
        } else {
          const localMatch = accounts.find((a) => a.email === AE.normalizeEmail(email));
          if (!localMatch || localMatch.passwordHash) {
            showLoginError('Enter your password (6+ characters), or switch to "New User (Sign Up)".');
            return;
          }
        }
      }

      const res = await AE.signInWithEmail(
        accounts,
        { email, name, password },
        new Date()
      );
      saveAccounts(res.accounts);
      emailLoginForm.reset();
      setAuthMode('signin');
      enterAccount(res.account, uid);
    } catch (err) {
      showLoginError(err.message || 'Could not sign in.');
    }
  });

  googleFallbackBtn.addEventListener('click', () => {
    const clientId = getGoogleClientId();
    if (clientId) {
      if (!initGoogleSignIn()) {
        showLoginError(
          'Google Sign-In could not load (check internet or ad/tracker blocker), or use email sign-in below.'
        );
      }
      return;
    }
    currentOriginCode.textContent =
      window.location.origin && window.location.origin !== 'null'
        ? window.location.origin
        : 'http://127.0.0.1:4173';
    googleClientIdInput.value = '';
    googleSetupDialog.showModal();
  });

  closeGoogleSetupBtn.addEventListener('click', () => googleSetupDialog.close());

  copyOriginBtn.addEventListener('click', async () => {
    const originText = currentOriginCode.textContent || '';
    if (!originText) return;
    try {
      await navigator.clipboard.writeText(originText);
      showToast('Origin copied to clipboard');
    } catch {
      showToast(`Origin: ${originText}`);
    }
  });

  clearGoogleClientIdBtn.addEventListener('click', () => {
    localStorage.removeItem(AE.GOOGLE_CLIENT_ID_OVERRIDE_KEY);
    googleClientIdInput.value = '';
    googleInitializedForClientId = '';
    googleSetupDialog.close();
    initGoogleSignIn();
    showToast('Cleared saved Google Client ID');
  });

  googleSetupForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const clientId = googleClientIdInput.value.trim();
    if (clientId && !clientId.endsWith('.apps.googleusercontent.com')) {
      showToast('Client ID usually ends with .apps.googleusercontent.com');
      return;
    }
    if (clientId) {
      localStorage.setItem(AE.GOOGLE_CLIENT_ID_OVERRIDE_KEY, clientId);
    } else {
      localStorage.removeItem(AE.GOOGLE_CLIENT_ID_OVERRIDE_KEY);
    }
    googleInitializedForClientId = '';
    googleSetupDialog.close();
    const ready = initGoogleSignIn();
    showToast(ready ? 'Google Sign-In enabled!' : 'Saved Client ID — waiting for Google SDK');
  });

  logoutBtn.addEventListener('click', signOutToLogin);

  importLegacyBtn.addEventListener('click', () => {
    if (!currentAccount) return;
    try {
      const raw = localStorage.getItem(CE.STORAGE_KEY);
      if (raw) {
        const imported = CE.normalizeState(JSON.parse(raw), new Date());
        saveState(imported);
        quotaFormOpen = !imported.quotaSetForMonth;
      }
      localStorage.setItem(`mess_legacy_handled:${currentAccount.email}`, '1');
      render();
      showToast('Imported earlier data into your account');
    } catch {
      showToast('Could not import earlier data.');
    }
  });

  dismissLegacyBtn.addEventListener('click', () => {
    if (!currentAccount) return;
    localStorage.setItem(`mess_legacy_handled:${currentAccount.email}`, '1');
    legacyMigrateBanner.hidden = true;
  });

  // --- Event Listeners: Tracker ---

  dismissBannerBtn.addEventListener('click', () => {
    if (currentAccount) {
      sessionStorage.removeItem(`mess_just_rolled_over:${currentAccount.email}`);
    }
    rolloverBanner.hidden = true;
  });

  editQuotaToggleBtn.addEventListener('click', () => {
    quotaFormOpen = !quotaFormOpen;
    render();
    if (quotaFormOpen) quotaInput.focus();
  });

  quotaForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const rawVal = Number(quotaInput.value);
    if (!Number.isFinite(rawVal) || rawVal < 0) {
      showToast('Please enter a valid non-negative quota.');
      return;
    }
    const next = CE.setMonthlyQuota(state, rawVal, new Date());
    saveState(next);
    quotaFormOpen = false;
    if (currentAccount) {
      sessionStorage.removeItem(`mess_just_rolled_over:${currentAccount.email}`);
    }
    render();
    cloudSync((uid) => window.MessCloud.saveMonthQuota(uid, next.activeMonth, next.monthlyQuota, true));
    showToast(`Monthly quota set to ${CE.formatCredits(rawVal)} credits`);
  });

  logImmediatelyCheck.addEventListener('change', () => {
    logImmediatelyQtyWrap.hidden = !logImmediatelyCheck.checked;
    if (logImmediatelyCheck.checked) {
      logImmediatelyQty.value = '1';
    }
  });

  addItemForm.addEventListener('submit', (e) => {
    e.preventDefault();
    try {
      const name = itemNameInput.value;
      const rate = Number(itemRateInput.value);
      const category = itemCategorySelect.value;
      const logNow = logImmediatelyCheck.checked;
      const qty = Math.max(1, Math.min(50, Math.floor(Number(logImmediatelyQty.value) || 1)));

      const now = new Date();
      const added = CE.addFoodItem(state, { name, rate, category }, now);
      let next = added.state;

      let addedLogs = [];
      if (logNow) {
        const prevIds = new Set(next.logs.map((l) => l.id));
        next = CE.setMealQuantityForDate(next, added.item.id, qty, selectedDate, now);
        addedLogs = next.logs.filter((l) => !prevIds.has(l.id));
      }

      saveState(next);
      addItemForm.reset();
      itemCategorySelect.value = category;
      logImmediatelyQtyWrap.hidden = true;
      logImmediatelyQty.value = '1';
      currentChecklistPage = 0;
      render();
      itemNameInput.focus();
      cloudSync((uid) => window.MessCloud.saveFoodItem(uid, added.item));
      for (const l of addedLogs) cloudSync((uid) => window.MessCloud.createLogDoc(uid, l));
      const totalDeducted = CE.roundCredits(added.item.rate * qty);
      showToast(
        logNow
          ? `Added "${added.item.name}" ×${qty} (-${CE.formatCredits(totalDeducted)})`
          : `Added "${added.item.name}" (${CE.formatCredits(added.item.rate)} cr) to checklist`
      );
    } catch (err) {
      showToast(err.message || 'Could not add food item.');
    }
  });

  prevDateBtn.addEventListener('click', () => {
    selectedDate = shiftDate(selectedDate, -1);
    render();
  });

  nextDateBtn.addEventListener('click', () => {
    selectedDate = shiftDate(selectedDate, 1);
    render();
  });

  selectedDateInput.addEventListener('change', () => {
    selectedDate = clampDateToMonth(selectedDateInput.value, state.activeMonth);
    render();
  });

  todayDateBtn.addEventListener('click', () => {
    selectedDate = CE.getDateKey(new Date());
    render();
  });

  jumpToAddBtn.addEventListener('click', () => {
    addItemForm.scrollIntoView({ behavior: 'smooth', block: 'center' });
    setTimeout(() => itemNameInput.focus(), 250);
  });

  itemSearchInput.addEventListener('input', () => {
    searchQuery = itemSearchInput.value;
    currentChecklistPage = 0;
    renderChecklist();
  });

  prevChecklistPageBtn.addEventListener('click', () => {
    goToChecklistPage(currentChecklistPage - 1);
  });

  nextChecklistPageBtn.addEventListener('click', () => {
    goToChecklistPage(currentChecklistPage + 1);
  });

  checklistContainer.addEventListener('scroll', () => {
    if (totalChecklistPages <= 1) return;
    if (checklistScrollTimer) clearTimeout(checklistScrollTimer);
    checklistScrollTimer = setTimeout(() => {
      const width = checklistContainer.clientWidth || 1;
      const detected = Math.max(
        0,
        Math.min(totalChecklistPages - 1, Math.round(checklistContainer.scrollLeft / width))
      );
      if (detected !== currentChecklistPage) {
        currentChecklistPage = detected;
        updateChecklistPagerUI();
      }
    }, 60);
  });

  logScopeDateBtn.addEventListener('click', () => {
    logScope = 'date';
    renderLogs();
  });

  logScopeMonthBtn.addEventListener('click', () => {
    logScope = 'month';
    renderLogs();
  });

  editItemForm.addEventListener('submit', (e) => {
    e.preventDefault();
    try {
      const itemId = editItemId.value;
      const updates = {
        name: editItemName.value.trim(),
        rate: Number(editItemRate.value),
        category: editItemCategory.value
      };
      const next = CE.updateFoodItem(state, itemId, updates, new Date());
      saveState(next);
      editItemDialog.close();
      render();
      cloudSync((uid) => window.MessCloud.updateFoodItemDoc(uid, itemId, updates));
      showToast('Food item updated');
    } catch (err) {
      showToast(err.message || 'Failed to update item.');
    }
  });

  closeEditDialogBtn.addEventListener('click', () => editItemDialog.close());
  cancelEditDialogBtn.addEventListener('click', () => editItemDialog.close());

  historyBtn.addEventListener('click', () => {
    renderHistoryDialog();
    historyDialog.showModal();
  });
  closeHistoryDialogBtn.addEventListener('click', () => historyDialog.close());

  backupBtn.addEventListener('click', () => backupDialog.showModal());
  closeBackupDialogBtn.addEventListener('click', () => backupDialog.close());

  exportDataBtn.addEventListener('click', () => {
    const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    const safeEmail = currentAccount ? currentAccount.email.replace(/[^a-z0-9@._-]/gi, '_') : 'user';
    a.href = url;
    a.download = `messledger-${safeEmail}-${state.activeMonth}.json`;
    a.click();
    URL.revokeObjectURL(url);
    showToast('Backup JSON exported');
  });

  importDataInput.addEventListener('change', async (e) => {
    const file = e.target.files && e.target.files[0];
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = JSON.parse(text);
      const restored = CE.normalizeState(parsed, new Date());
      saveState(restored);
      quotaFormOpen = !restored.quotaSetForMonth;
      backupDialog.close();
      render();
      cloudSync((uid) => window.MessCloud.migrateLocalStateToCloud(uid, restored));
      showToast('Backup restored successfully');
    } catch {
      showToast('Invalid backup JSON file.');
    } finally {
      importDataInput.value = '';
    }
  });

  // Watch for 1st-of-month boundary while tab stays open
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) checkMonthRollover(true);
  });
  setInterval(() => checkMonthRollover(true), 60000);

  // Wait for Google GIS script if configured
  window.onGoogleLibraryLoad = () => {
    if (!loginView.hidden) initGoogleSignIn();
  };
  let gisTries = 0;
  const gisPoller = setInterval(() => {
    gisTries += 1;
    if (!loginView.hidden && initGoogleSignIn()) {
      clearInterval(gisPoller);
    } else if (gisTries >= 50) {
      clearInterval(gisPoller);
    }
  }, 200);
  window.addEventListener('load', () => {
    if (!loginView.hidden) initGoogleSignIn();
  });

  function bindCloudAuth() {
    if (cloudAuthBound || !window.MessCloud || !window.MessCloud.isConfigured()) return;
    cloudAuthBound = true;
    window.MessCloud.observeAuth((fbUser) => {
      if (!fbUser || !fbUser.email) return;
      const fbEmail = AE.normalizeEmail(fbUser.email);
      if (currentAccount && currentAccount.email === fbEmail) {
        startCloudSync(fbUser.uid);
        return;
      }
      if (!currentAccount) {
        const accounts = loadAccounts();
        const upserted = AE.upsertAccount(
          accounts,
          {
            email: fbEmail,
            name: fbUser.displayName || AE.deriveNameFromEmail(fbEmail),
            picture: fbUser.photoURL || '',
            provider: fbUser.providerData.some((p) => p.providerId === 'google.com')
              ? 'google'
              : 'email'
          },
          new Date()
        );
        saveAccounts(upserted.accounts);
        enterAccount(upserted.account, fbUser.uid);
      }
    });
  }

  window.addEventListener('messcloud-ready', bindCloudAuth);
  bindCloudAuth();

  // Boot session
  const existingSession = loadSession();
  if (existingSession) {
    const accounts = loadAccounts();
    const matched = accounts.find((a) => a.email === AE.normalizeEmail(existingSession.email));
    if (matched) {
      enterAccount(matched);
      return;
    }
  }
  loginView.hidden = false;
  appView.hidden = true;
  renderLoginView();
})();
