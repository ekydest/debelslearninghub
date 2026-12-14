# Changelog

## v2.0.0 — Modular Course Studio, Firebase AI Video Lessons & Resilient Auto-Updater

### What's New
- **Modular 3-Level Course Architecture:** Courses now organize cleanly into Level 2 Modules (with drag-and-drop reordering, objectives, and completion gates) and Level 3 Submodules (notes, AI video lessons, synced transcripts, downloadable study files, practice exercises, and 5-type assessments).
- **Firebase AI Logic & Automated Lesson-to-Video Studio:** Uses `Firebase.ai` + App Check (zero client API keys) to extract uploaded notes (PDF, DOC/DOCX, PPT/PPTX, TXT, images), generate grounded teaching scripts, summaries, and worked concept explanations, synthesize instructor voice narration, render 16px-aligned `960x544` slides, and mux complete `.mp4` lesson videos with lossless job recovery (`Pending`, `Processing`, `Generating narration`, `Rendering video`, `Completed`, `Failed`).
- **Fixed GitHub Release Access & Automatic Startup Updater:** Dynamically binds to the repository's `owner/repo` at CI build time and via Super Admin / Cloud Firestore sync, falls back from GitHub REST API to public `releases.atom` and `/tags` feeds on HTTP 403/404, adds a live release manifest sync in Firestore, and fixes APK CDN download headers for one-tap automatic updates.

## v1.1.3 — Immutable Admin ID, Update-Safe Student Database & Student Release Issues Loader

### What's New
- **Immutable Super Admin ID (`usr_debelstutorials_gmail_com`):** Locked `debelstutorials@gmail.com` to one permanent canonical ID across Email/Password login, Google Sign-In, local storage, and Admin Portal displays while keeping Firebase Cloud Firestore rules parity.
- **Zero-Loss Student Persistence Across Updates:** Added secondary durable AES-256-GCM vault backups, atomic `.tmp` + `.bak` file rotation, automatic alias UID migration, and bidirectional Cloud/Local student directory merging so installing updates never deletes registered students, enrollments, payments, or certificates.
- **Startup Auto-Update Check & Student "Updates & Issues" Tab:** Runs automatic startup update and release-issue checks on every cold launch (including status on the splash screen) and adds a dedicated **Updates & Issues** section inside the Student Portal to load release fixes and install updates directly.

## v1.1.2 — Installable Package Reliability Fix & Clickable Official Website Link Above Footer

### What's New
- **Installable APK Packaging & Multi-Scheme Signature Fix:** Updated release packaging (`versionCode 8`, `versionName 1.1.2`), preserved unshrunk APK resource tables alongside R8 code hardening, and enforced 16KB page-aligned `zipalign` plus APK Signature Scheme **v1 + v2 + v3** signing verification in GitHub Releases to eliminate `"package is invalid"` errors across Android devices.
- **Clickable Website Statement Above Footer:** Added **"Visit our Website Here • debelsictsolutions.com.ng"** directly above the footer across Auth, Public Explore, and the main bottom bar/navigation shell, opening `https://debelsictsolutions.com.ng` safely in the browser.

## v1.1.1 — Transparent Brand Logo Overhaul, Single-Admin Lock, Auto-Updater, University Diploma & Security Hardening

### What's New
- **Unified Transparent Logo & Adaptive Launcher Icons:** Replaced splash screen artwork, top app bar emblems, certificate seals, and all home screen adaptive/round/legacy launcher icons with the clean transparent-background Debels ICT Solutions emblem.
- **Strict Single-Admin Role Isolation:** Locked Admin Backend access exclusively to `debelstutorials@gmail.com`. All other registrations and logins route directly to the Student Portal (`Explore` + `My LMS`) backed by shared curriculum content.
- **Admin Study Notes & Video Lesson Studio:** Added Admin creation, editing, and device video upload (`PickVisualMedia`) + video URL linking for course lessons synced directly to students, with embedded native video playback inside Student lessons.
- **Study-Material Exam Builder:** Enabled Admin exam configuration and manual question authoring (MCQ, True/False, Short Answer) directly alongside uploaded unit study materials instead of forced auto-generated questions.
- **Live Practical Labs (10 Activities Per Unit) & Lab Planner:** Every study unit now automatically delivers 10 progressive live practical activities with animated unit completion progress bars, plus a dedicated Admin Lab Planner to customize or plan unit steps live.
- **Automatic In-App GitHub Updater:** Automatically checks GitHub Releases on launch and foreground resume (plus a manual top-bar updater icon), downloads verified `.apk` packages directly with live progress, checks package ID & non-downgrade version codes, and launches installation via `FileProvider`.
- **University Degree Certificate & Fullscreen Diploma Viewer:** Redesigned exported PDFs and Student certificate cards into parchment university degree diplomas with layered navy-and-gold borders, corner rosettes, centered Debels crest, scalloped gold-and-crimson embossed academic wax seal, dual academic signatures, framed QR verification, and an interactive Diploma viewer.
- **Official Website Verification Portal (`debelsictsolutions.com.ng`):** Connected QR codes, diploma footers, guest/public certificate verification tabs, and student certificate actions directly to `https://debelsictsolutions.com.ng/?verify=...` as the official verification landing page.
- **Multi-Layer App Security Hardening:** Upgraded credential hashing to PBKDF2WithHmacSHA256 (100,000 rounds), sealed local auth & LMS vaults with Android Keystore AES-256-GCM + HMAC integrity verification, disabled cleartext HTTP (`usesCleartextTraffic="false"`), disabled backups (`allowBackup="false"`), enabled R8 code obfuscation & resource shrinking, and added an Admin Security & Anti-Tamper Shield card.

## v1.1.0 — Complete Auth Reliability, Super Admin Controls, Interactive LMS & Receipt Upload

### What's New
- **Super Admin Role & Security Controls:** Assigned `SUPER_ADMIN` role to `debelstutorials@gmail.com` with automatic post-login routing straight into the Admin Control Center and secure salted password management (current + new + confirmation validation) inside the Super Admin portal.
- **Reliable Google Sign-In & Email/Password Auth:** Fixed Google Sign-In (`CredentialManager` fallback + internet checks), added Sign-In & Student Registration modes with loading indicators and salted local credential backup when Firebase Email/Password provider is disabled, and persisted active sessions across app restarts.
- **Complete Student LMS, Video Lessons, Labs & Exams:** Expanded all 7 courses (Academies A–G) with comprehensive multi-section study materials, an interactive video lesson player (play/pause, timeline scrubber, speed control, synchronized chapters), lab requirement checklists, and complete 5-question timed exams with post-submission answer review breakdowns.
- **Dedicated Payment Receipt Upload Space:** Added a prominent, always-accessible Moniepoint MFB payment receipt upload zone inside both the Student Payments tab and the payment dialog with course/tier selection and Photo Picker + file chooser support.

## v1.0.2 — Full-Screen Splash, Refined Typography & Responsive Layouts

### What's New
- **True Full-Screen Edge-to-Edge Splash Screen:** Removed the background from the Debels ICT Solutions emblem and centered the clean transparent logo over a full-width, full-height dark circuit backdrop (`#0B1723` gradient + scalable PCB circuit canvas) extending behind system bars.
- **Refined Modern Typography:** Upgraded app fonts to **Outfit** (headings & titles), **Manrope** (body & controls), and **JetBrains Mono** (codes & portal references).
- **Responsive Multi-Device Adaptation:** Updated Auth, Public Portal, Student Dashboard, Instructor Grading, Learning Workspace, and Admin portals using adaptive breakpoints (`BoxWithConstraints`), multi-column tablet grids, 2x2 narrow-phone stat layouts, two-pane desktop/tablet Auth layout, scrollable mobile tabs, and `FlowRow` action wrapping.

## v1.0.1 — Startup Crash Fix, Branded Splash & Visual Academy Overhaul

### What's New
- **Startup Crash Fix:** Safely guarded Firebase initialization (`FirebaseSafety`) so APKs launch reliably even when `google-services.json` is not bundled, with seamless Guest Explore access to all 7 Academies and courses.
- **Debels ICT Solutions Brand & Splash Screen:** Added an animated splash screen (`#0B1723`) and updated all app branding, adaptive/round launcher icons, top bar emblem, and PDF certificate seals with the official Debels ICT Solutions logo.
- **Visual Home & Auth Redesign:** Upgraded the Home and landing screens with custom photography of tech students in active coding, hardware, AI, and ICT labs plus unique visual covers for all 7 academy courses.

## v1.0.0 — Initial Public Release

### Highlights
- **7 Specialized Academies (A–G):** ICT Fundamentals, Programming & Software Development, Cybersecurity (isolated training sandboxes), Computer Engineering, Networking, Artificial Intelligence, and Database & Cloud Engineering.
- **Role-Based Portals:** Dedicated dashboards for Students, Instructors, Admins, and Super Admins backed by Firebase Authentication (Google Sign-In via Credential Manager) and Cloud Firestore security rules.
- **Moniepoint MFB Bank Transfer & Direct Deposit Payments:** Students pay certification fees to **Debels ICT Solutions (`8224910078`, Moniepoint MFB)**, upload payment receipts via the Android Photo Picker, and receive Admin verification in the Finance portal.
- **QR-Verifiable Digital Certificates:** Generate, share, and publicly verify PDF certificates with embedded QR codes.
