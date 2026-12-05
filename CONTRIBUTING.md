# Contributing to Debels Tech Academy

Thank you for helping improve **Debels Tech Academy** (**DEBELS ICT SOLUTIONS**)!

## Development Setup
1. Install **Android Studio** (Ladybug or newer) with JDK 21.
2. Clone the repository and open the root folder in Android Studio.
3. Copy `.env.example` to `.env` if needed for local Gradle Secrets plugin builds:
   ```bash
   cp .env.example .env
   ```
4. Ensure a local `debug.keystore` exists (generated automatically by Android Studio or via `keytool` as configured in `.github/workflows/android-ci.yml`).
5. Build and test locally:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```

## Security & Policy Rules
- **Never commit** `.env`, `local.properties`, `*.jks`, `*.keystore`, or `debug.keystore`.
- Authentication must use **Google Sign-In via Jetpack Credential Manager** (`CredentialManager`).
- Payment verification (`VERIFIED` / `verifiedOnBackend = true`) is strictly restricted to Admin / Super Admin roles enforced in `firestore.rules`.
- Media selection for payment receipts must use Android's zero-permission **Photo Picker** (`PickVisualMedia`).

## Submitting Changes
1. Create a feature branch (`git checkout -b feat/your-feature`).
2. Keep commits focused and descriptive.
3. Open a Pull Request using the PR template and ensure **Android CI** passes.
