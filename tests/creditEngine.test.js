const test = require('node:test');
const assert = require('node:assert/strict');
const CreditEngine = require('../creditEngine.js');

test('initializes with zero credits and resets on the 1st of a new month', () => {
  const nov15 = new Date(2026, 10, 15, 12, 0, 0);
  let state = CreditEngine.createInitialState(nov15);
  assert.equal(state.activeMonth, '2026-11');
  assert.equal(state.monthlyQuota, 0);
  assert.equal(state.quotaSetForMonth, false);

  state = CreditEngine.setMonthlyQuota(state, 3000, nov15);
  const added = CreditEngine.addFoodItem(state, { name: 'Lunch Thali', rate: 120, category: 'Lunch' }, nov15);
  state = added.state;
  state = CreditEngine.toggleMealCheckedForDate(state, added.item.id, true, '2026-11-15', nov15);

  let metrics = CreditEngine.computeMetrics(state, nov15);
  assert.equal(metrics.remaining, 2880);
  assert.equal(metrics.daysLeftIncludingToday, 16); // Nov 15..30 = 16 days
  assert.equal(metrics.dailyAllowanceLive, 180); // 2880 / 16 = 180

  // Move to December 1st -> credits become zero, food items preserved, November archived
  const dec1 = new Date(2026, 11, 1, 0, 5, 0);
  const rollover = CreditEngine.ensureCurrentMonth(state, dec1);
  assert.equal(rollover.rolledOver, true);
  assert.equal(rollover.previousMonth, '2026-11');
  assert.equal(rollover.state.activeMonth, '2026-12');
  assert.equal(rollover.state.monthlyQuota, 0);
  assert.equal(rollover.state.quotaSetForMonth, false);
  assert.equal(rollover.state.logs.length, 0);
  assert.equal(rollover.state.foodItems.length, 1);
  assert.equal(rollover.state.foodItems[0].name, 'Lunch Thali');
  assert.equal(rollover.state.history.length, 1);
  assert.equal(rollover.state.history[0].month, '2026-11');
  assert.equal(rollover.state.history[0].spent, 120);
  assert.equal(rollover.state.history[0].remaining, 2880);

  metrics = CreditEngine.computeMetrics(rollover.state, dec1);
  assert.equal(metrics.quota, 0);
  assert.equal(metrics.remaining, 0);
  assert.equal(metrics.dailyAllowanceLive, 0);
});

test('checkbox toggle subtracts and restores credits and tracks daily pace', () => {
  const dec1 = new Date(2026, 11, 1, 9, 0, 0);
  let state = CreditEngine.createInitialState(dec1);
  state = CreditEngine.setMonthlyQuota(state, 3100, dec1);

  const itemRes = CreditEngine.addFoodItem(state, { name: 'Breakfast', rate: 62, category: 'Breakfast' }, dec1);
  state = itemRes.state;
  const itemId = itemRes.item.id;

  // Before checking
  let metrics = CreditEngine.computeMetrics(state, dec1);
  assert.equal(metrics.daysLeftIncludingToday, 31);
  assert.equal(metrics.dailyAllowanceLive, 100);
  assert.equal(metrics.todayAllowance, 100);

  // Check the box
  state = CreditEngine.toggleMealCheckedForDate(state, itemId, true, '2026-12-01', dec1);
  metrics = CreditEngine.computeMetrics(state, dec1);
  assert.equal(metrics.totalSpent, 62);
  assert.equal(metrics.spentToday, 62);
  assert.equal(metrics.remaining, 3038);
  assert.equal(metrics.dailyAllowanceLive, 98); // 3038 / 31 = 98
  assert.equal(metrics.todayAllowance, 100);
  assert.equal(metrics.remainingForToday, 38);

  // Uncheck the box -> credits restored
  state = CreditEngine.toggleMealCheckedForDate(state, itemId, false, '2026-12-01', dec1);
  metrics = CreditEngine.computeMetrics(state, dec1);
  assert.equal(metrics.totalSpent, 0);
  assert.equal(metrics.remaining, 3100);
  assert.equal(metrics.dailyAllowanceLive, 100);
});

test('handles multiple servings per day, leap year February, and overspending', () => {
  const feb28Leap = new Date(2024, 1, 28, 10, 0, 0); // 2024 is leap year -> 29 days
  let state = CreditEngine.createInitialState(feb28Leap);
  state = CreditEngine.setMonthlyQuota(state, 200, feb28Leap);

  const chaiRes = CreditEngine.addFoodItem(state, { name: 'Masala Chai', rate: 20, category: 'Beverage' }, feb28Leap);
  state = chaiRes.state;

  state = CreditEngine.logMealForDate(state, chaiRes.item.id, '2024-02-28', feb28Leap);
  state = CreditEngine.logMealForDate(state, chaiRes.item.id, '2024-02-28', feb28Leap);
  assert.equal(CreditEngine.getItemCountForDate(state, chaiRes.item.id, '2024-02-28'), 2);

  let metrics = CreditEngine.computeMetrics(state, feb28Leap);
  assert.equal(metrics.daysLeftIncludingToday, 2); // Feb 28 & 29
  assert.equal(metrics.remaining, 160);
  assert.equal(metrics.dailyAllowanceLive, 80); // 160 / 2

  // Unlog one serving
  state = CreditEngine.unlogLatestMealForDate(state, chaiRes.item.id, '2024-02-28', feb28Leap);
  assert.equal(CreditEngine.getItemCountForDate(state, chaiRes.item.id, '2024-02-28'), 1);

  // Overspend with expensive item
  const feastRes = CreditEngine.addFoodItem(state, { name: 'Special Dinner', rate: 250, category: 'Dinner' }, feb28Leap);
  state = feastRes.state;
  state = CreditEngine.toggleMealCheckedForDate(state, feastRes.item.id, true, '2024-02-28', feb28Leap);

  metrics = CreditEngine.computeMetrics(state, feb28Leap);
  assert.equal(metrics.remaining, -70);
  assert.equal(metrics.isOverBudget, true);
  assert.equal(metrics.dailyAllowanceLive, 0);
});

test('forwards saved food items constantly across consecutive month resets', () => {
  const dec1 = new Date(2026, 11, 1, 9, 0, 0);
  let state = CreditEngine.createInitialState(dec1);
  state = CreditEngine.setMonthlyQuota(state, 3000, dec1);
  state = CreditEngine.addFoodItem(state, { name: 'Breakfast', rate: 50, category: 'Breakfast' }, dec1).state;
  state = CreditEngine.addFoodItem(state, { name: 'Dinner Thali', rate: 90, category: 'Dinner' }, dec1).state;

  // Roll over to Jan 1, 2027 (even without logging anything in Dec)
  const jan1 = new Date(2027, 0, 1, 0, 1, 0);
  state = CreditEngine.normalizeState(state, jan1);
  assert.equal(state.activeMonth, '2027-01');
  assert.equal(state.monthlyQuota, 0);
  assert.equal(state.foodItems.length, 2);

  // Add another item in January, then roll over to Feb 1, 2027
  state = CreditEngine.addFoodItem(state, { name: 'Cold Coffee', rate: 45, category: 'Beverage' }, jan1).state;
  const feb1 = new Date(2027, 1, 1, 8, 0, 0);
  state = CreditEngine.normalizeState(state, feb1);

  assert.equal(state.activeMonth, '2027-02');
  assert.equal(state.monthlyQuota, 0);
  assert.equal(state.logs.length, 0);
  assert.deepEqual(
    state.foodItems.map((i) => ({ name: i.name, rate: i.rate, category: i.category })),
    [
      { name: 'Cold Coffee', rate: 45, category: 'Beverage' },
      { name: 'Dinner Thali', rate: 90, category: 'Dinner' },
      { name: 'Breakfast', rate: 50, category: 'Breakfast' }
    ]
  );
});

test('setMealQuantityForDate adjusts multi-serving orders cleanly', () => {
  const dec2 = new Date(2026, 11, 2, 12, 0, 0);
  let state = CreditEngine.createInitialState(dec2);
  state = CreditEngine.setMonthlyQuota(state, 1000, dec2);
  const dosa = CreditEngine.addFoodItem(state, { name: 'Masala Dosa', rate: 60, category: 'Breakfast' }, dec2);
  state = dosa.state;

  // Order 2 servings at once
  state = CreditEngine.setMealQuantityForDate(state, dosa.item.id, 2, '2026-12-02', dec2);
  assert.equal(CreditEngine.getItemCountForDate(state, dosa.item.id, '2026-12-02'), 2);
  assert.equal(CreditEngine.computeMetrics(state, dec2).remaining, 880);

  // Increase to 3, then reduce to 1, then clear to 0
  state = CreditEngine.setMealQuantityForDate(state, dosa.item.id, 3, '2026-12-02', dec2);
  assert.equal(CreditEngine.computeMetrics(state, dec2).remaining, 820);

  state = CreditEngine.setMealQuantityForDate(state, dosa.item.id, 1, '2026-12-02', dec2);
  assert.equal(CreditEngine.getItemCountForDate(state, dosa.item.id, '2026-12-02'), 1);
  assert.equal(CreditEngine.computeMetrics(state, dec2).remaining, 940);

  state = CreditEngine.setMealQuantityForDate(state, dosa.item.id, 0, '2026-12-02', dec2);
  assert.equal(CreditEngine.getItemCountForDate(state, dosa.item.id, '2026-12-02'), 0);
  assert.equal(CreditEngine.computeMetrics(state, dec2).remaining, 1000);
});
