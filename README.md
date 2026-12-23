# ♻️ EcoRecover

An Android app for selling e-waste responsibly: look up a device, get an estimated value from its recoverable metals, book a pickup and track the order.

[![CI](https://github.com/dragyo7/Ecorecover/actions/workflows/ci.yml/badge.svg)](https://github.com/dragyo7/Ecorecover/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Android-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![FastAPI](https://img.shields.io/badge/API-FastAPI-009688?logo=fastapi&logoColor=white)
![Supabase](https://img.shields.io/badge/DB-Supabase-3FCF8E?logo=supabase&logoColor=white)
![Status](https://img.shields.io/badge/status-academic%20prototype-orange)

**Summer research internship project** · Visvesvaraya National Institute of Technology (VNIT), Nagpur · 1 June – 15 July 2026
Faculty mentor: Prof. Gaurav Mishra · Intern: Abhyudaya Aware

## Why

E-waste is one of the fastest-growing waste streams, and most people have no idea what an old phone or laptop is worth or where it should go. EcoRecover makes the value transparent and turns disposal into a simple pickup.

## Features

| Area | What the app does |
|---|---|
| **Accounts** | Sign up, email verification, login, profile |
| **Discover** | Search 20 devices from a synthetic e-waste dataset |
| **Value estimate** | Estimates a device's worth from its metal content and a saved snapshot of metal prices (June 2026) |
| **Pickup** | Book a pickup appointment and see it in your history |
| **Orders** | Create an order, view transactions and order details |
| **Payments** | Simulated: opens the Razorpay checkout screen, but no money moves and the server does not verify payments |
| **Rewards** | Reward points for recycling |
| **Market** | Metal price history |

The device data is synthetic, so estimates show the method and are not real quotes. Tracking is a prototype; OCR scanning and ML-based valuation are planned.

## Architecture

```
Android app (Kotlin · Jetpack Compose · MVVM · Retrofit)
        │  REST  /api/v1
        ▼
FastAPI backend ── prices · estimate · auth · appointments · history
        │          search · orders · rewards · profile
        ▼
Supabase (auth + database)   +   CSV / JSON datasets (devices, metal prices)
```

## Run it locally

**Backend**

```bash
cd backend
python -m venv .venv
source .venv/bin/activate            # Windows: .venv\Scripts\activate
pip install -r requirements.txt
cp .env.example .env                 # add your own Supabase URL and anon key
uvicorn app.main:app --reload        # API docs at http://localhost:8000/docs
```

**Android app**

1. Open `android/` in Android Studio and let Gradle sync (min SDK 26).
2. Point `BASE_URL` in `app/src/main/java/com/ecorecover/app/data/remote/RetrofitClient.kt` at your backend. From the emulator, use `http://10.0.2.2:8000/`.
3. Run on an emulator or device.

> The original Railway deployment is offline, so the app needs a backend you run yourself.

**[How it works inside](docs/INTERNALS.md)**: the valuation formula, access rules, what is simulated and known gaps.

## Project structure

```
android/            Kotlin + Jetpack Compose app
  app/src/main/java/com/ecorecover/app/presentation/screens/
      auth · home · search · estimate · pickup · appointments
      orders · history · rewards · market · profile · scan
backend/
  app/api/v1/       REST routes
  app/services/     business logic
  app/engines/      e-waste lookup, metal market and cost engines
  app/data/         device dataset and metal price history
```

## Status

| Module | Status |
|---|---|
| Android app, FastAPI backend, auth, search, value estimate, pickup, orders | Done |
| Tracking | Prototype |
| Payments | Simulated |
| OCR scan, ML valuation | Planned |

## Author

[Abhyudaya Aware](https://github.com/dragyo7) · Computer Engineering, SVPCET Nagpur
