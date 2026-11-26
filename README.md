# Hisaab — UPI Spend Tracker with AI Categorization

Hisaab is an Android app with a Node.js backend that helps you track UPI spending. It uses Claude to categorize transactions as necessary or not ("necessary/faltu") and to write a short summary of your spending.

## Features

- Add, list and delete transactions through a backend API
- AI categorization and written summary of spending, powered by Claude
- Android UI built with Jetpack Compose, connected to the backend
- Notification listener that picks up GPay, PhonePe, Paytm, BHIM and CRED payment notifications and forwards the parsed payments to the backend

## Tech stack

| Part | Technology |
| --- | --- |
| Android app | Kotlin, Jetpack Compose |
| Backend | Node.js |
| AI | Claude (Anthropic API) |

## Project structure

```
hisaab-app/
├── backend/    Node.js server: stores transactions, calls Claude for categorization
└── android/    Android Studio project: app UI and notification listener
```

## Getting started

Full setup steps (running the backend, opening the Android project, and trying the app) are in [hisaab-app/README.md](hisaab-app/README.md).

## Status

Working prototype. Planned next steps include testing notification parsing on real devices, deploying the backend, moving from JSON-file storage to a database, and adding user login.

## Author

Nitish Ruhal — [GitHub](https://github.com/ruhilnitish07-maker) · [Website](https://aboutnitish.netlify.app)
