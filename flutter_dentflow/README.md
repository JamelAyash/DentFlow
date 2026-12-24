# DentFlow (Flutter / Dart)

Complete native Flutter / Dart port of the **DentFlow** dental clinic management app (`Light Mode`, `AR/EN` with `RTL/LTR`, `Cash` & `Sham Cash` in `SYP`, Firebase Firestore + offline cache & pending queue, Staff PIN lock, interactive FDI Odontogram, and Medical Alerts).

> Note: This project lives in `flutter_dentflow/` alongside the live Kotlin/Jetpack Compose Android app so the AI Studio Android preview remains intact.

## Setup & Verification Steps

1. Make sure you have **Flutter 3.24+** installed:
   ```bash
   flutter --version
   ```
2. Navigate into this folder and install packages:
   ```bash
   cd flutter_dentflow
   flutter pub get
   ```
3. Generate platform runner folders (`android/`, `ios/`, etc.) if needed (and if `flutter create .` generates a default `test/widget_test.dart` referencing `MyApp`, delete it so `flutter test` runs `test/dentflow_critical_test.dart` cleanly):
   ```bash
   flutter create . --org com.aistudio.dentflow --project-name dentflow
   ```
4. Configure Firebase with the official FlutterFire CLI (replaces `lib/firebase_options.dart` with your real platform keys and downloads `google-services.json` / `GoogleService-Info.plist`; `firestoreDatabaseId` lives safely in `lib/core/config/app_config.dart`):
   ```bash
   dart pub global activate flutterfire_cli
   flutterfire configure --project=gen-lang-client-0068880006
   ```
   Or supply keys at run/build time via `--dart-define`:
   ```bash
   flutter run \
     --dart-define=FIREBASE_API_KEY=... \
     --dart-define=FIREBASE_APP_ID=... \
     --dart-define=FIREBASE_MESSAGING_SENDER_ID=829805642619 \
     --dart-define=FIREBASE_PROJECT_ID=gen-lang-client-0068880006 \
     --dart-define=FIREBASE_STORAGE_BUCKET=gen-lang-client-0068880006.firebasestorage.app \
     --dart-define=FIRESTORE_DATABASE_ID=ai-studio-android-4a98a5ca-75fb-47d6-96f9-d18223b62d62
   ```
5. Enable **Google Sign-In** in Firebase Authentication and add your debug SHA-1 fingerprint for Android.
6. Analyze, test, and run:
   ```bash
   flutter analyze
   flutter test
   flutter run
   ```

## Included Features (Exact Parity with Android DentFlow)
- **Strict Syrian Mobile Validation:** `+9639XXXXXXXX` only (Arabic-Indic digits, spaces, and dashes auto-normalized) with inline dialog validation.
- **Role-Based Workspaces:** Doctor & Receptionist modes with salted SHA-256 4-digit Staff PIN lock (5-attempt shake + 15s cooldown).
- **Interactive FDI Odontogram (11–48):** CustomPainter anatomical silhouettes (incisors, canines, premolars, molars), status tinting, condition overlays (`X` missing, endo canals, crown rim, implant screw, caries/filling dot), Fit/Zoom toggle, and quick clinical actions.
- **Prominent Medical Alerts:** Keyword detection for penicillin/anesthetic allergies, blood thinners, hypertension, diabetes, pregnancy + doctor quick-add/edit dialog.
- **Offline-First Sync Engine:** Local cache + pending write queue (`CREATE`, `UPDATE`, `DELETE`) with auto-sync on reconnect, manual offline mode, and >30-minute outage warning.
- **Finance & Ledger:** Cash & Sham Cash only (SYP), period comparison (Daily/Weekly/Monthly/Custom), Receipts/Invoices/Expenses, Finance CSV export, and printable/shareable backups.
- **Inventory & Purchases:** Low-stock threshold alerts, +/- steppers, purchase logging with optional expense mirroring and safe stock deduction during treatments.
- **Immutable Activity Log:** Doctor-only audit trail with keyword, date range, section, user, and action filters.
- **Full AR/EN & RTL/LTR:** `Tajawal` (Arabic) and `Inter` (English) typography via `google_fonts`.
