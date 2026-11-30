# IKIMINA Cooperative Management System

> **Tuzamurane mu Iterambere • United for Financial Growth**

IKIMINA is a digitized multi-cooperative savings, credit, and governance platform designed for Rwandan community savings cooperatives (*Ikimina*). It combines an **offline-first Android application (Java)** with a **PHP REST API and MySQL/MariaDB backend**, supporting three role-based portals (**System Administrator**, **Cooperative President**, and **Cooperative Member**) aligned with Rwanda Cooperative Agency (RCA) and National Bank of Rwanda (BNR) operational bylaws.

---

## Table of Contents

- [Key Features](#key-features)
- [User Roles & Portals](#user-roles--portals)
- [Business Rules & Financial Policies](#business-rules--financial-policies)
- [Architecture & Tech Stack](#architecture--tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Additional Documentation](#additional-documentation)

---

## Key Features

- **Offline-First Synchronization:** Local persistence via **Room** (`ikimina_local.db`) paired with **WorkManager** periodic sync (`SyncWorker`) and reactive connectivity detection (`SyncManager`) so actions queue safely offline and sync with conflict resolution (`SyncConflictsActivity`) when connected.
- **Zero-Config Network Discovery:** `ApiClient` and `NetworkAutoDetector` support automatic failover across loopback (`adb reverse`), Android Emulator (`10.0.2.2`), local LAN, custom URLs, and production cloud endpoints.
- **Bilingual Support (English & Kinyarwanda):** Dynamic runtime locale switching between `en` and `rw` via `LocaleHelper` with dedicated `values` and `values-rw` string resources.
- **Rwandan KYC & Location Hierarchy:** Enforces 16-digit Rwandan National ID (`Indangamuntu`) and MTN/Airtel phone validation (`RwandanValidationHelper`), backed by cascading Rwanda administrative units (`Province → District → Sector → Cell → Village`).
- **Cryptographic Integrity & Security:**
  - Keystore-backed `EncryptedSharedPreferences` (`SecureSessionManager`) with SHA-256 session tamper detection, biometric authentication, and inactivity timeout (`SessionTimeoutManager`).
  - Hash-chain transaction verification (`CryptoLedgerHelper`) and digital receipts with SHA-256 verification badges.
- **Regulatory PDF & CSV Exports:** Generates printable A4 cooperative financial reports and statements (`DocumentExportHelper`) shared safely through `FileProvider`.
- **Mobile Money Integration Prompts:** Supports MTN Mobile Money (`*182*8*1*`) and Airtel Money (`*500*4*`) payment workflows alongside Bank Transfer tracking.

---

## User Roles & Portals

The application routes authenticated users automatically from `SplashActivity` / `LoginActivity` to their authorized workspace:

| Role | Portal Entry | Key Capabilities |
|---|---|---|
| **System Administrator (`ADMIN`)** | `AdminDashboardActivity` | Manage and review cooperatives, create/assign cooperative presidents, manage users, inspect audit logs, monitor system health/security settings, and manage the recycle bin. |
| **Cooperative President (`PRESIDENT`)** | `PresidentDashboardActivity` | Onboard members, manage contribution periods and track period progress, review and approve/reject loans and withdrawals, inspect the loan portfolio, configure policies, and export cooperative reports. |
| **Cooperative Member (`MEMBER`)** | `MemberDashboardActivity` | View confirmed savings and share capital, make contributions, apply for loans, submit repayments, request withdrawals, view passbook/QR card/digital receipts, and track notifications and transaction history. |

---

## Business Rules & Financial Policies

Core rules are enforced both client-side and in the REST API (see [BUSINESS_POLICY_CONFIGURATION.md](BUSINESS_POLICY_CONFIGURATION.md) for full details):

- **Minimum Contribution:** `10,000 RWF` per monthly contribution (`10,000 RWF` per equity share).
- **Loan Interest & Amortization:** Fixed **9.00% annual simple interest**, prorated across terms (3, 6, 9, or 12 months):
  $$\text{Interest} = \text{Principal} \times 0.09 \times \left(\frac{\text{Term in Months}}{12}\right)$$
- **Borrowing Limit:** Maximum eligible loan principal is **1.0× confirmed contributions** (`Loan ≤ Confirmed Savings`).
- **Two-Stage Withdrawals:** Requests enter `UNDER_REVIEW` without immediate balance deduction; funds are deducted only upon President approval (`AWAITING_PAYMENT` / `COMPLETED`).
- **Annual Surplus Allocation:** **70%** Member Dividends and **30%** Statutory & Reserve Funds (10% Statutory Reserve, 10% Education & Training, 10% General Cooperative Development).

---

## Architecture & Tech Stack

### Android Application (`app/`)
- **Language & Build:** Java 11, Android Gradle Plugin `9.4.1`, Gradle `9.6.0`
- **SDK Targets:** `minSdk 26`, `targetSdk 35`, `compileSdk 35`
- **UI:** Material Components (`1.12.0`), ViewBinding, `ConstraintLayout`, `RecyclerView`, `SwipeRefreshLayout`, Navigation Component (`2.8.7`), Light/Dark theme support (`ThemeHelper`)
- **Local Data & Concurrency:** Room (`2.6.1`), Lifecycle ViewModel & LiveData (`2.8.7`), WorkManager (`2.9.1`)
- **Networking:** Retrofit (`2.11.0`), OkHttp, Gson (`2.11.0`)
- **Security:** AndroidX Security Crypto (`1.1.0-alpha06`), Android Biometric/Fingerprint permissions

### Backend & Database (`deploy_to_awardspace/`)
- **API:** PHP REST API router (`deploy_to_awardspace/public/index.php`, `routes_extended.php`) with `X-Idempotency-Key` replay protection
- **Database:** MySQL 8.0 / MariaDB 10.4 (InnoDB, `utf8mb4_unicode_ci`, `ikimina_cooperative_db`)

---

## Project Structure

```text
IKIMINA/
├── app/
│   ├── build.gradle                         # Module Gradle config & dependencies
│   └── src/main/
│       ├── AndroidManifest.xml              # Permissions, FileProvider, Activities
│       ├── java/com/example/ikimina/
│       │   ├── IkiminaApplication.java      # Theme, keystore, locale, sync & network init
│       │   ├── MainActivity.java
│       │   ├── data/
│       │   │   ├── api/                     # ApiClient, ApiService, NetworkAutoDetector
│       │   │   ├── local/                   # IkiminaDatabase, DAOs, Room entities
│       │   │   ├── model/                   # API & DTO models
│       │   │   ├── repository/              # IkiminaRepository
│       │   │   ├── session/                 # SecureSessionManager, SessionTimeoutManager
│       │   │   └── sync/                    # SyncManager, SyncWorker, SyncBannerHelper
│       │   ├── ui/
│       │   │   ├── adapter/                 # RecyclerView adapters
│       │   │   ├── admin/                   # Admin activities & fragments
│       │   │   ├── auth/                    # Splash, Login, ForgotPassword
│       │   │   ├── common/                  # Shared activities & financial dialogs
│       │   │   ├── member/                  # Member dashboard, loans, savings, withdrawals
│       │   │   └── president/               # President dashboard, approvals, reports
│       │   └── util/                        # Bylaws, crypto ledger, PDF/CSV export, KYC, locale
│       └── res/                             # Layouts, themes, values, values-rw (Kinyarwanda)
├── deploy_to_awardspace/
│   ├── config/                              # database.php, helpers.php
│   └── public/                              # index.php, routes_extended.php
├── gradle/libs.versions.toml                # Version catalog
├── BUSINESS_POLICY_CONFIGURATION.md         # Financial rules, bylaws & color palette
└── DATABASE_DOCUMENTATION.md                # MySQL ERD & table specifications
```

---

## Getting Started

### Prerequisites
- **Android Studio** (supporting AGP `9.4.1` and JDK 11+)
- **Android SDK 35** (min API 26)
- **PHP 8+ & MySQL 8.0 / MariaDB 10.4** (if running a local backend instance)

### 1. Android App Setup
1. Clone or open the `IKIMINA` folder in Android Studio.
2. Allow Gradle to sync dependencies defined in `gradle/libs.versions.toml`.
3. Configure the API endpoint if targeting a local server instead of the default cloud endpoint in `Constants.java` (or via the app's custom base URL setting):
   - **Emulator:** `http://10.0.2.2/ikimina_api/public/index.php/`
   - **USB Device via ADB Reverse:** run `adb reverse tcp:8080 tcp:80` to use `http://127.0.0.1:8080/ikimina_api/public/index.php/`
4. Build and run from Android Studio, or via command line:
   ```bash
   ./gradlew assembleDebug
   ```
   *(On Windows PowerShell: `.\gradlew.bat assembleDebug`)*

### 2. Backend Setup (Optional Local Hosting)
1. Provision a MySQL/MariaDB database matching the schema documented in [DATABASE_DOCUMENTATION.md](DATABASE_DOCUMENTATION.md).
2. Update `deploy_to_awardspace/config/database.php` with your own database host, username, password, and database name (do not commit production credentials to version control).
3. Serve `deploy_to_awardspace/public/` over Apache/Nginx (for example under `/ikimina_api/public/`).

---

## Additional Documentation

- [BUSINESS_POLICY_CONFIGURATION.md](BUSINESS_POLICY_CONFIGURATION.md) — Contribution rules, loan amortization formulas, withdrawal protocol, surplus distribution, and official 17-color palette.
- [DATABASE_DOCUMENTATION.md](DATABASE_DOCUMENTATION.md) — MySQL entity-relationship diagram and detailed column specifications.
