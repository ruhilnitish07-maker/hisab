# Hisaab — UPI spend tracker with AI categorization

This is the full project: an Android app + backend, wired together.

```
hisaab-app/
├── backend/          Node.js server: stores transactions, calls Claude for AI categorization
└── android/          Android Studio project: app UI + notification listener
```

## 1. Run the backend first

```bash
cd backend
npm install
cp .env.example .env
# open .env and paste your real Anthropic API key
node server.js
```

You should see `Hisaab backend running on port 3000`.

## 2. Open the Android project

Open the `android/` folder in **Android Studio** (not the repo root — Android
Studio needs to see `settings.gradle` at the top level of what it opens).
Let it sync Gradle (first sync downloads dependencies, can take a few minutes).

- **Emulator**: no changes needed — `ApiClient.BASE_URL` already points to
  `http://10.0.2.2:3000`, which is how the Android emulator reaches your
  laptop's localhost.
- **Real device on the same wifi**: change `BASE_URL` in `ApiClient.kt` to
  your laptop's LAN IP, e.g. `http://192.168.1.5:3000`.

Run the app (▶ in Android Studio) on an emulator or a real phone.

## 3. Try it

- Add a transaction manually in the app → tap **Analyze with AI** → it calls
  your backend, which calls Claude, and results come back with
  necessary/faltu tags and a written summary.
- Tap **Enable notification access** to let the app auto-detect real UPI
  payment notifications (GPay/PhonePe/Paytm) — this only works on a real
  device with those apps installed and actual transactions happening.

## What's genuinely done vs. what still needs your work

**Done and working as a real, runnable project:**
- Backend API (add/list/delete transactions, AI categorization via Claude)
- Android UI (Compose) matching the receipt design, wired to the backend
- Notification listener that filters GPay/PhonePe/Paytm/BHIM/CRED
  notifications and forwards parsed payments to the backend

**You'll need to do before this is a "real" shipped app:**
- **Test notification parsing on your own phone.** The regex patterns are a
  starting point — actual notification wording varies by app and changes
  with updates. Log the raw text you get and refine the patterns.
- **Deploy the backend somewhere real** (Render, Railway, a VPS, etc.) with
  HTTPS, instead of running it on your laptop — otherwise the app only
  works while your laptop and phone are on the same network.
- **Swap the JSON-file storage for a real database** and add per-user login
  if more than one person will use it.
- **App icon, proper launcher assets** — this project uses the default
  Android Studio ones as placeholders.
- **Play Store requirements**: privacy policy + clear in-app disclosure
  before you can ship an app requesting notification access.
- Handle **edge cases**: no internet when a notification comes in (queue
  and retry), duplicate notifications for the same payment, apps that only
  share an image/PDF instead of a text notification.

This gets you a working skeleton you can genuinely build on and demo — not
a Play-Store-ready product yet, but every core piece (UI, storage, AI,
notification capture) is implemented and connected.
