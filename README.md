# MessLedger — Monthly Meal Credit Tracker

A lightweight multi-user web app to track monthly mess/dining credits, food item rates, daily meal checkboxes, and how many credits you can spend per day for the rest of the month.

## Features

- **Multi-User Login Page**: Sign in by entering an email address (with optional name & passcode lock) or using **Sign in with Google** (Google Identity Services) for signed-in Google accounts. Each account gets its own isolated monthly quota, food items, meal logs, and history.
- **Automatic 1st-of-Month Reset**: Credits automatically reset to `0` on the 1st of every month, archiving the previous month into **Past Months** while keeping all your saved food items and rates intact.
- **Food Item Catalog & Instant Checkboxes**: Add a food item with its rate once (e.g., *Breakfast*, *Lunch Thali*, *Masala Chai*). Next time, just check its box to immediately subtract its rate from your remaining credits (or uncheck to restore). Supports multiple servings per day via `−` / `+`.
- **Daily Allowance Calculator**: Divides your remaining credits by the number of days left in the month (including today), and tracks today's spending pace.
- **Offline & Zero Build**: Runs directly in the browser using `localStorage`, with per-account JSON export/import backup.

## Enabling "Sign in with Google"

Email login works out of the box. To activate the **Continue with Google** button for signed-in browser Google accounts:

1. Create an **OAuth 2.0 Web Client ID** in Google Cloud Console → **APIs & Services → Credentials**.
2. Add your hosted origin (for example `https://architmishrabhf1246.github.io` and/or `http://127.0.0.1:4173`) under **Authorized JavaScript origins**.
3. Paste the Client ID into `config.js` (`GOOGLE_CLIENT_ID`), or click **Continue with Google** on the login page to save it directly in your browser.

## Run Tests

```bash
node --test
```
