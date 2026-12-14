# Debels Tech Academy (Android LMS & Digital Certification Platform)

**Parent Organization:** DEBELS ICT SOLUTIONS  
**Tagline:** *Learn Technology. Build Skills. Earn Recognition.*  
**Primary Market & Currency:** Nigeria & Africa — Nigerian Naira (`NGN` / `₦`)

---

## Overview
**Debels Tech Academy** is a Kotlin + Jetpack Compose Android Learning Management System (LMS), practical training lab workspace, and QR-verifiable digital certification platform backed by Firebase Authentication and Cloud Firestore.

### Key Capabilities
- **7 Specialized Academies (A–G) + Dynamic Admin Academies:**
  - **Academy A:** ICT Fundamentals
  - **Academy B:** Programming & Software Development
  - **Academy C:** Cybersecurity (isolated educational training sandboxes)
  - **Academy D:** Computer Engineering
  - **Academy E:** Networking
  - **Academy F:** Artificial Intelligence
  - **Academy G:** Database & Cloud Engineering
- **Interactive Learning & Assessments:** Structured lessons, isolated practical labs, randomized final examinations (`>=70%` pass threshold), and instructor grading queues.
- **Bank Transfer & Direct Deposit Payments (Moniepoint MFB):**
  - Students pay certification fees via **Bank Transfer** or **Direct Bank Deposit** to:
    - **Account Name:** `Debels ICT Solutions`
    - **Account Number:** `8224910078`
    - **Bank Name:** `Moniepoint MFB`
  - Students upload their payment receipt / deposit slip image using the zero-permission Android Photo Picker (`PickVisualMedia`), track verification status (`PENDING`, `VERIFIED`, `REJECTED`, `REFUNDED`), and re-upload updated receipts if needed.
  - Admins inspect uploaded receipts directly inside the **Finance & Receipts** portal and approve or reject with an audit trail.
- **Verifiable Digital Certificates:** Certificate generation (`PdfDocument` + ZXing QR code + `FileProvider` sharing) is gated by verified coursework/exams **and** Admin-verified payment receipts enforced in `firestore.rules`.

---

## Architecture & Tech Stack
- **UI:** Kotlin, Jetpack Compose, Material Design 3, adaptive `NavigationBar` / `NavigationRail`, Light & Dark Theme persisted with DataStore.
- **Auth:** Firebase Authentication + Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`).
- **Database & Security:** Cloud Firestore (`R.string.firestore_database_id`) with zero-trust `firestore.rules`, schema blueprint (`firebase-blueprint.json`), immutable `audit_logs`, and `@firebase/rules-unit-testing` test suite (`firestore.test.js`).
- **CI/CD:** GitHub Actions workflow (`.github/workflows/android-ci.yml`) running Kotlin compilation, unit tests, and Debug APK builds on every push/PR.

---

## Local Build & Getting the APK File
1. **Prerequisites:** Android Studio (Ladybug+), Android SDK 36 (36.1), JDK 21.
2. **Environment File:**
   ```bash
   cp .env.example .env
   ```
3. **Run Unit Tests & Build Debug APK:**
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
   The installable APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
   You can also generate the APK/AAB directly from the **AI Studio settings menu** (**Generate APK / AAB**), or download it from your GitHub **Actions** artifacts / **Releases** page.
4. **Deploy / Test Firestore Rules (optional local Firebase CLI):**
   ```bash
   firebase emulators:exec --only firestore "node --test firestore.test.js"
   ```

---

## Publishing to GitHub
You can publish this project to GitHub in either of two ways:

### Option A: Directly from Google AI Studio
Open the AI Studio settings menu and select **Push to GitHub** to create or connect your repository directly.

### Option B: Using Git CLI
From your exported project folder:
```bash
git init -b main
git add .
git commit -m "feat: Debels Tech Academy with Moniepoint bank transfer receipt verification"
git remote add origin https://github.com/<your-username>/debels-tech-academy-android.git
git push -u origin main
```

Once pushed, the **Android CI** GitHub Action in `.github/workflows/android-ci.yml` automatically compiles, tests, and uploads a Debug APK artifact.

---

## Publishing Release v2.0.0 (Downloadable APK)
This repository includes `.github/workflows/release.yml`, which automatically builds an installable Android `.apk` and attaches it to a public **GitHub Release** (`v2.0.0`) for visitors to download:

1. Push the latest changes from AI Studio to your GitHub repository.
2. In GitHub, pushing to `main` automatically creates and publishes **Release v2.0.0** (`Debels Tech Academy v2.0.0`), or you can trigger it manually from **Actions** → **Release v2.0.0 APK** → **Run workflow**, or push a Git tag locally:
   ```bash
   git tag v2.0.0
   git push origin v2.0.0
   ```
3. Make sure your GitHub repository visibility is **Public** (or configure a custom public release repository in **Super Admin → GitHub Release & Auto-Update Source**) so students' devices can download `releases` and `.apk` assets automatically without HTTP 404.
4. *(Optional for Firebase Auth in CI-built APKs)* If `app/google-services.json` is omitted when pushing to GitHub, copy its contents and save it as a GitHub Actions secret named `GOOGLE_SERVICES_JSON` (or base64-encoded as `GOOGLE_SERVICES_JSON_BASE64`) so Google Sign-In & Firestore are bundled into GitHub Release APKs.
5. *(Optional for Play Store signing)* Add `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` under **Settings → Secrets and variables → Actions** to build a release-signed `.apk` and `.aab` automatically. Without those secrets, the workflow publishes a ready-to-install APK cleanly signed with `debug.keystore.base64`.

---

## Security & Role-Based Access Control
- **Roles:** `STUDENT`, `INSTRUCTOR`, `ADMIN`, `SUPER_ADMIN` enforced server-side in `firestore.rules` via `/user_roles/{userId}`.
- **Payment Integrity:** Student clients can only submit `PENDING` receipt records for Moniepoint MFB (`8224910078`) and cannot self-verify payments or mint certificates without an Admin-verified payment record.
