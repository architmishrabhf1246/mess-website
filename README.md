# MessLedger — Monthly Meal Credit Tracker

A lightweight web app to track monthly mess/dining credits, food item rates, daily meal checkboxes, and how many credits you can spend per day for the rest of the month.

## Features

- **Automatic 1st-of-Month Reset**: Credits automatically reset to `0` on the 1st of every month, archiving the previous month into **Past Months** while keeping all your saved food items and rates intact.
- **Monthly Quota Entry**: Enter or update your credit quota for the current month at any time.
- **Food Item Catalog & Instant Checkboxes**: Add a food item with its rate once (e.g., *Breakfast*, *Lunch Thali*, *Masala Chai*). Next time, just check its box to immediately subtract its rate from your remaining credits (or uncheck to restore). Supports multiple servings per day via `−` / `+`.
- **Daily Allowance Calculator**: Divides your remaining credits by the number of days left in the month (including today), and tracks today's spending pace.
- **Offline & Zero Build**: Runs directly in the browser using `localStorage`, with JSON export/import backup.

## Run Locally

Open `index.html` directly in your browser, or serve the folder with any static server:

```bash
python -m http.server 8080
```

## Run Tests

```bash
node --test
```
