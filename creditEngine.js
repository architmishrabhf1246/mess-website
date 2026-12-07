(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.CreditEngine = factory();
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  const STORAGE_KEY = 'mess_credit_tracker_v1';

  const DEFAULT_CATEGORIES = ['Breakfast', 'Lunch', 'Snacks', 'Dinner', 'Beverage', 'Extra'];

  function roundCredits(value) {
    const num = Number(value);
    if (!Number.isFinite(num)) return 0;
    return Math.round((num + Number.EPSILON) * 100) / 100;
  }

  function formatCredits(value) {
    const rounded = roundCredits(value);
    return Number.isInteger(rounded)
      ? rounded.toLocaleString('en-IN')
      : rounded.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  }

  function pad2(n) {
    return String(n).padStart(2, '0');
  }

  function getDateKey(date = new Date()) {
    return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;
  }

  function getMonthKey(date = new Date()) {
    return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}`;
  }

  function getDaysInMonth(year, monthIndexZeroBased) {
    return new Date(year, monthIndexZeroBased + 1, 0).getDate();
  }

  function parseMonthKey(monthKey) {
    const [yearStr, monthStr] = String(monthKey).split('-');
    const year = Number(yearStr);
    const monthIndex = Number(monthStr) - 1;
    return { year, monthIndex };
  }

  function getMonthLabel(monthKey) {
    const { year, monthIndex } = parseMonthKey(monthKey);
    const d = new Date(year, monthIndex, 1);
    return d.toLocaleDateString(undefined, { month: 'long', year: 'numeric' });
  }

  function generateId(prefix = 'id') {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return `${prefix}_${crypto.randomUUID()}`;
    }
    return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 8)}`;
  }

  function createInitialState(now = new Date()) {
    return {
      version: 1,
      activeMonth: getMonthKey(now),
      monthlyQuota: 0,
      quotaSetForMonth: false,
      foodItems: [],
      logs: [],
      history: []
    };
  }

  function normalizeState(rawState, now = new Date()) {
    const base = createInitialState(now);
    if (!rawState || typeof rawState !== 'object') {
      return base;
    }

    const foodItems = Array.isArray(rawState.foodItems)
      ? rawState.foodItems
          .filter((item) => item && typeof item.name === 'string' && Number(item.rate) >= 0)
          .map((item) => ({
            id: String(item.id || generateId('item')),
            name: item.name.trim(),
            rate: roundCredits(item.rate),
            category: DEFAULT_CATEGORIES.includes(item.category) ? item.category : 'Extra',
            createdAt: item.createdAt || new Date().toISOString()
          }))
      : [];

    const logs = Array.isArray(rawState.logs)
      ? rawState.logs
          .filter((log) => log && typeof log.date === 'string' && Number(log.rate) >= 0)
          .map((log) => ({
            id: String(log.id || generateId('log')),
            itemId: String(log.itemId || ''),
            name: String(log.name || 'Meal'),
            rate: roundCredits(log.rate),
            category: DEFAULT_CATEGORIES.includes(log.category) ? log.category : 'Extra',
            date: log.date,
            timestamp: log.timestamp || new Date().toISOString()
          }))
      : [];

    const history = Array.isArray(rawState.history)
      ? rawState.history
          .filter((entry) => entry && typeof entry.month === 'string')
          .map((entry) => ({
            month: entry.month,
            quota: roundCredits(entry.quota),
            spent: roundCredits(entry.spent),
            remaining: roundCredits(entry.remaining),
            mealCount: Number(entry.mealCount) || 0,
            logs: Array.isArray(entry.logs) ? entry.logs : []
          }))
      : [];

    const state = {
      version: 1,
      activeMonth: typeof rawState.activeMonth === 'string' ? rawState.activeMonth : base.activeMonth,
      monthlyQuota: roundCredits(rawState.monthlyQuota),
      quotaSetForMonth: Boolean(rawState.quotaSetForMonth) || roundCredits(rawState.monthlyQuota) > 0,
      foodItems,
      logs,
      history
    };

    return ensureCurrentMonth(state, now).state;
  }

  /**
   * Resets credits to 0 on the 1st of every new month and archives the previous month.
   */
  function ensureCurrentMonth(state, now = new Date()) {
    const currentMonthKey = getMonthKey(now);
    if (state.activeMonth === currentMonthKey) {
      return { state, rolledOver: false, previousMonth: null };
    }

    const previousMonthKey = state.activeMonth;
    const prevSpent = roundCredits(
      (state.logs || []).reduce((sum, log) => sum + roundCredits(log.rate), 0)
    );
    const prevQuota = roundCredits(state.monthlyQuota);
    const prevRemaining = roundCredits(prevQuota - prevSpent);

    const hasMeaningfulData =
      prevQuota > 0 || state.quotaSetForMonth || (state.logs && state.logs.length > 0);

    let nextHistory = Array.isArray(state.history) ? [...state.history] : [];
    if (hasMeaningfulData && previousMonthKey) {
      const existingIdx = nextHistory.findIndex((h) => h.month === previousMonthKey);
      const summary = {
        month: previousMonthKey,
        quota: prevQuota,
        spent: prevSpent,
        remaining: prevRemaining,
        mealCount: state.logs.length,
        logs: [...state.logs]
      };
      if (existingIdx >= 0) {
        nextHistory[existingIdx] = summary;
      } else {
        nextHistory.unshift(summary);
      }
      nextHistory.sort((a, b) => (a.month < b.month ? 1 : -1));
    }

    const nextState = {
      ...state,
      activeMonth: currentMonthKey,
      monthlyQuota: 0,
      quotaSetForMonth: false,
      foodItems: Array.isArray(state.foodItems) ? [...state.foodItems] : [],
      logs: [],
      history: nextHistory
    };

    return {
      state: nextState,
      rolledOver: true,
      previousMonth: previousMonthKey
    };
  }

  function setMonthlyQuota(state, quotaValue, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    const quota = roundCredits(quotaValue);
    if (quota < 0) {
      throw new Error('Monthly quota cannot be negative.');
    }
    return {
      ...currentState,
      monthlyQuota: quota,
      quotaSetForMonth: true
    };
  }

  function addFoodItem(state, { name, rate, category = 'Extra' }, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    const trimmedName = String(name || '').trim();
    const numericRate = roundCredits(rate);

    if (!trimmedName) {
      throw new Error('Food item name is required.');
    }
    if (!Number.isFinite(numericRate) || numericRate <= 0) {
      throw new Error('Food item rate must be greater than 0.');
    }

    const newItem = {
      id: generateId('item'),
      name: trimmedName,
      rate: numericRate,
      category: DEFAULT_CATEGORIES.includes(category) ? category : 'Extra',
      createdAt: now.toISOString()
    };

    return {
      state: {
        ...currentState,
        foodItems: [newItem, ...currentState.foodItems]
      },
      item: newItem
    };
  }

  function updateFoodItem(state, itemId, updates, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    const trimmedName = updates.name !== undefined ? String(updates.name).trim() : undefined;
    const numericRate = updates.rate !== undefined ? roundCredits(updates.rate) : undefined;

    if (trimmedName !== undefined && !trimmedName) {
      throw new Error('Food item name cannot be empty.');
    }
    if (numericRate !== undefined && (!Number.isFinite(numericRate) || numericRate <= 0)) {
      throw new Error('Food item rate must be greater than 0.');
    }

    return {
      ...currentState,
      foodItems: currentState.foodItems.map((item) => {
        if (item.id !== itemId) return item;
        return {
          ...item,
          name: trimmedName !== undefined ? trimmedName : item.name,
          rate: numericRate !== undefined ? numericRate : item.rate,
          category:
            updates.category && DEFAULT_CATEGORIES.includes(updates.category)
              ? updates.category
              : item.category
        };
      })
    };
  }

  function deleteFoodItem(state, itemId, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    return {
      ...currentState,
      foodItems: currentState.foodItems.filter((item) => item.id !== itemId)
    };
  }

  function logMealForDate(state, itemId, dateKey, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    const targetDate = dateKey || getDateKey(now);
    const item = currentState.foodItems.find((entry) => entry.id === itemId);
    if (!item) {
      throw new Error('Food item not found.');
    }

    const logEntry = {
      id: generateId('log'),
      itemId: item.id,
      name: item.name,
      rate: item.rate,
      category: item.category,
      date: targetDate,
      timestamp: now.toISOString()
    };

    return {
      ...currentState,
      logs: [logEntry, ...currentState.logs]
    };
  }

  function unlogLatestMealForDate(state, itemId, dateKey, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    const targetDate = dateKey || getDateKey(now);
    const idx = currentState.logs.findIndex(
      (log) => log.itemId === itemId && log.date === targetDate
    );
    if (idx === -1) return currentState;

    const nextLogs = [...currentState.logs];
    nextLogs.splice(idx, 1);
    return {
      ...currentState,
      logs: nextLogs
    };
  }

  function toggleMealCheckedForDate(state, itemId, checked, dateKey, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    const targetDate = dateKey || getDateKey(now);
    if (checked) {
      const alreadyLogged = currentState.logs.some(
        (log) => log.itemId === itemId && log.date === targetDate
      );
      if (alreadyLogged) return currentState;
      return logMealForDate(currentState, itemId, targetDate, now);
    }
    return {
      ...currentState,
      logs: currentState.logs.filter(
        (log) => !(log.itemId === itemId && log.date === targetDate)
      )
    };
  }

  function setMealQuantityForDate(state, itemId, quantity, dateKey, now = new Date()) {
    let currentState = ensureCurrentMonth(state, now).state;
    const targetDate = dateKey || getDateKey(now);
    const desired = Math.max(0, Math.floor(Number(quantity) || 0));
    const currentCount = getItemCountForDate(currentState, itemId, targetDate);

    if (desired === 0) {
      return {
        ...currentState,
        logs: currentState.logs.filter(
          (log) => !(log.itemId === itemId && log.date === targetDate)
        )
      };
    }

    if (desired > currentCount) {
      for (let i = 0; i < desired - currentCount; i++) {
        currentState = logMealForDate(currentState, itemId, targetDate, now);
      }
      return currentState;
    }

    if (desired < currentCount) {
      for (let i = 0; i < currentCount - desired; i++) {
        currentState = unlogLatestMealForDate(currentState, itemId, targetDate, now);
      }
      return currentState;
    }

    return currentState;
  }

  function removeLogEntry(state, logId, now = new Date()) {
    const { state: currentState } = ensureCurrentMonth(state, now);
    return {
      ...currentState,
      logs: currentState.logs.filter((log) => log.id !== logId)
    };
  }

  function getItemCountForDate(state, itemId, dateKey) {
    return state.logs.filter((log) => log.itemId === itemId && log.date === dateKey).length;
  }

  function computeMetrics(state, now = new Date()) {
    const todayKey = getDateKey(now);
    const year = now.getFullYear();
    const monthIndex = now.getMonth();
    const dayOfMonth = now.getDate();
    const totalDaysInMonth = getDaysInMonth(year, monthIndex);
    const daysLeftIncludingToday = Math.max(1, totalDaysInMonth - dayOfMonth + 1);
    const daysAfterToday = Math.max(0, totalDaysInMonth - dayOfMonth);

    const quota = roundCredits(state.monthlyQuota);
    const totalSpent = roundCredits(
      state.logs.reduce((sum, log) => sum + roundCredits(log.rate), 0)
    );
    const spentToday = roundCredits(
      state.logs
        .filter((log) => log.date === todayKey)
        .reduce((sum, log) => sum + roundCredits(log.rate), 0)
    );
    const remaining = roundCredits(quota - totalSpent);

    // Remaining credits divided by number of days left in the month (including today)
    const dailyAllowanceLive =
      remaining > 0 ? roundCredits(remaining / daysLeftIncludingToday) : 0;

    // Start-of-today daily budget: (remaining before today's meals) / daysLeftIncludingToday
    const remainingAtStartOfToday = roundCredits(remaining + spentToday);
    const todayAllowance =
      remainingAtStartOfToday > 0
        ? roundCredits(remainingAtStartOfToday / daysLeftIncludingToday)
        : 0;
    const remainingForToday = roundCredits(todayAllowance - spentToday);

    // Average per day for the days strictly after today
    const perDayAfterToday =
      daysAfterToday > 0 && remaining > 0 ? roundCredits(remaining / daysAfterToday) : 0;

    const spentPercent = quota > 0 ? Math.min(100, roundCredits((totalSpent / quota) * 100)) : 0;

    return {
      todayKey,
      monthKey: state.activeMonth,
      monthLabel: getMonthLabel(state.activeMonth),
      dayOfMonth,
      totalDaysInMonth,
      daysLeftIncludingToday,
      daysAfterToday,
      quota,
      quotaSetForMonth: Boolean(state.quotaSetForMonth),
      totalSpent,
      spentToday,
      remaining,
      dailyAllowanceLive,
      todayAllowance,
      remainingForToday,
      perDayAfterToday,
      spentPercent,
      isOverBudget: remaining < 0,
      mealCountThisMonth: state.logs.length
    };
  }

  return {
    STORAGE_KEY,
    DEFAULT_CATEGORIES,
    roundCredits,
    formatCredits,
    getDateKey,
    getMonthKey,
    getDaysInMonth,
    getMonthLabel,
    createInitialState,
    normalizeState,
    ensureCurrentMonth,
    setMonthlyQuota,
    addFoodItem,
    updateFoodItem,
    deleteFoodItem,
    logMealForDate,
    unlogLatestMealForDate,
    toggleMealCheckedForDate,
    setMealQuantityForDate,
    removeLogEntry,
    getItemCountForDate,
    computeMetrics
  };
});
