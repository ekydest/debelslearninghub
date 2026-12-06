# Changelog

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
