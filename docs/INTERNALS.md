# How EcoRecover works inside

## A sale from start to finish

1. **Search.** `GET /api/v1/search/?q=` does a case-insensitive match on the device name and returns up to 20 names.
2. **Estimate.** `POST /api/v1/estimate/` finds every dataset row for that device and values its metals (next section).
3. **Book.** `POST /api/v1/appointments/` stores a pickup in Supabase. The owner is taken from the login token, not from the
   request, so nobody can book as someone else.
4. **Track and pay.** The order screens read the same `appointments` table. Tracking and payment are simulated.
5. **Rewards.** `GET /api/v1/rewards/` works out points from completed pickups each time: 100 per device plus 1 per ₹10.

## How a device is valued

`CostFetcher.calculate()` in `backend/app/engines/cost_fetcher.py`:

```
value = Σ (lowest grams of the metal across matching rows × price in ₹ per gram)
```

- It uses the **lowest** metal content on purpose, so the app does not promise more than a device might hold.
- Prices are converted to ₹ per gram: precious metals from USD per troy ounce (31.1034768 g), nickel, tin and aluminium from
  USD per tonne, lithium from CNY per tonne.
- Carbon is ignored because it is not a traded metal here.

### What the estimates are worth today

The dataset is **synthetic**: 10,000 rows for 20 devices, with metal weights spread across the same ranges for every device. Taking the
lowest of about 500 such rows gives nearly the same answer each time. The 20 devices come out between ₹1,524 and ₹2,259, and an
Amazon Kindle is valued above a Dell XPS 13. The calculation is right, but the input is not real, so the figures show the method and
are not real quotes. Real use needs measured metal content for each device.

Prices are a saved snapshot from 30 June 2026 (`backend/app/data/economic_latest.json`). `fetch_prices()` returns that file when it
exists and only goes online when it is missing. It also stamps the saved prices with the current time, so the timestamp in the API
response is not the age of the price.

## Android app

Kotlin and Jetpack Compose with MVVM: `Screen → ViewModel → Repository → ApiService (Retrofit)`. ViewModels expose one UI state at a
time (loading, success, error), and the screen draws whatever the state says. `AuthInterceptor` adds the login token to each request
and clears the session on a 401.

## Access rules

| Routes | Login needed |
|---|---|
| Search, estimate, prices, price history, sign-up and login | No |
| Bookings, orders, payments, rewards, profile | Yes, and only the user's own data |

`backend/tests/test_access.py` checks these rules for bookings, payments and login.

## What is simulated

- **Payments.** The app opens Razorpay's checkout screen, but the backend makes up the order ID and does not check the payment
  signature. Real payments need orders created through Razorpay's API and signature checks on the server.
- **Tracking.** The route, ETA and status are scripted.
- **Leaderboard.** The other names and scores are sample data.

## Known gaps

- The backend uses one shared Supabase client for all users. Row-level security in Supabase should be on, with a client per request.
- Metal data and prices need real sources, as described above.
- The Android app has only the default template tests.
