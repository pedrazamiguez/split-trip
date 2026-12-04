# SplitTrip

[![Build & Test](https://github.com/pedrazamiguez/split-trip/actions/workflows/build-and-test.yml/badge.svg)](https://github.com/pedrazamiguez/split-trip/actions/workflows/build-and-test.yml)
[![Static Analysis](https://github.com/pedrazamiguez/split-trip/actions/workflows/static-analysis.yml/badge.svg)](https://github.com/pedrazamiguez/split-trip/actions/workflows/static-analysis.yml)
[![Coverage & Architecture](https://github.com/pedrazamiguez/split-trip/actions/workflows/coverage-and-architecture.yml/badge.svg)](https://github.com/pedrazamiguez/split-trip/actions/workflows/coverage-and-architecture.yml)

> [!NOTE]
> **Source-Available, Proprietary Repository:** SplitTrip is published on GitHub for architecture reference and portfolio visibility only. It is not open-source software and is not available for cloning, self-hosting, redistribution, or external contributions. See [LICENSE](LICENSE) for full terms.

## Overview

**SplitTrip** is a modular Android application built as a reliable shared-group companion for everyday life and multi-currency trips abroad. Whether you are a couple, flatmates, a household, a family, or a group of friends, it helps you organise shared expenses, track group pockets, calculate member positions, and synchronise data across devices.

Built with modern Android practices, including **Jetpack Compose**, **Clean Architecture**, and **Offline-First** principles, the app serves as a reference for scalable, multi-module Android development.

### ✨ Key Features

* **User Authentication**: Sign in with Email/Password, Google, or Guest mode via Firebase Authentication.
* **Shared Groups & Subunits**: Create and join groups with invite codes, organise couples or families into subunits, and finalise groups when done.
* **Group Pockets & Cash Tracking**: Manage virtual group pockets, member contributions, and FIFO cash withdrawals.
* **Smart Expense Tracking & AI Receipt Scanning**: Split expenses by equal amounts, exact amounts, percentages, or shares, attach add-ons, and scan receipts.
* **Multi-Currency Support**: Automatic exchange-rate sync handled server-side via Firebase Cloud Functions and Open Exchange Rates, backed by exact `BigDecimal` math.
* **Your Position & Settlement Consensus**: Clear member balances and collaborative payment agreements (propose payment, confirm receipt, or request review).
* **Spending Insights**: Visual breakdowns of group and member spending.
* **Offline-First Sync**: Full offline functionality powered by Room as the single source of truth, with automatic background Firestore synchronisation.
* **Push Notifications**: Instant updates when members record expenses or propose settlements.

## 🛠️ Tech Stack

* **Language**: [Kotlin](https://kotlinlang.org/) (100%)
* **UI**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Material 3, Horizon Narrative design system)
* **Architecture**: Clean Architecture + MVVM + MVI patterns
* **Dependency Injection**: [Koin](https://insert-koin.io/)
* **Asynchronous Programming**: Coroutines & Flow
* **Local Data**: [Room Database](https://developer.android.com/training/data-storage/room) (Single Source of Truth)
* **Backend (BaaS)**: Firebase (Auth, Firestore, Cloud Functions, Cloud Messaging, Remote Config, Crashlytics)
* **Navigation**: Jetpack Navigation Compose (Feature-based modular navigation)
* **Code Quality**: Detekt, Ktlint, CPD, JaCoCo, Konsist, CodeQL

## 📂 Project Structure

The app follows a strict **Multi-Module** architecture to ensure separation of concerns and faster build times:

* **`:app`**: Application entry point, Koin DI wiring, and `AppNavHost`.
* **`:core`**: Shared foundational modules:
  * **`:core:common`**: Utilities, constants, providers (`LocaleProvider`, `ResourceProvider`), and DataStore preferences.
  * **`:core:design-system`**: Horizon Narrative UI components, themes, routes, `NavigationProvider`, `TabGraphContributor`, and `ScreenUiProvider`.
  * **`:core:logging`**: Structured logging utilities.
  * **`:core:performance`**: Performance monitoring utilities.
* **`:data`**: Offline-first repository implementations and sync delegates:
  * **`:data:local`**: Room database entities, DAOs, and DataStore.
  * **`:data:firebase`**: Firestore, Auth, and Firebase cloud data sources.
* **`:domain`**: Pure Kotlin business logic (models, repository interfaces, use cases, domain services, calculators).
* **`:features`**: Standalone feature modules (`authentication`, `balances`, `contributions`, `expenses`, `groups`, `main-entry`, `onboarding`, `profile`, `settings`, `settlements`, `subunits`, `withdrawals`).
* **`:konsist-tests`**: Automated architecture tests enforcing module visibility, naming conventions, and the 600-line file limit.
* **`build-logic/`**: Gradle convention plugins shared across modules.
* **`functions/`**: Firebase Cloud Functions (including scheduled Open Exchange Rates synchronisation in `functions/src/triggers/scheduled/syncExchangeRates.ts`).

## 🧪 Testing & Quality Gates

SplitTrip enforces automated quality gates across unit tests, instrumentation tests, architectural rules, static analysis, and coverage in CI (see the workflow badges above):

* **Unit Tests**: JUnit 5 and MockK across Domain (use cases, calculators, domain services), Data (offline-first repositories and sync delegates), and Presentation (ViewModels and UI mappers).
* **UI & Instrumentation Tests**: Jetpack Compose UI tests and Android instrumentation tests covering stateless screens, navigation graphs, and end-to-end user flows.
* **Architecture Enforcement**: Automated [Konsist](https://docs.konsist.lemonappdev.com/) tests (`:konsist-tests`) verifying strict module visibility, naming conventions, zero fully qualified names, and the 600-line file size limit.
* **Static Analysis & Security**: Automated formatting and code-quality checks via Ktlint, Detekt, Android Lint, CPD (copy-paste detection), and CodeQL security scanning.
* **Code Coverage**: Per-module and merged JaCoCo line/branch coverage reports tracked against quality gate thresholds and SonarQube analysis.

## 📐 Architecture & Patterns

This project adheres to the **"Strict Visibility"** principle:

1. **Features** cannot see other **Features** (they communicate via `:domain`).
2. **Features** cannot see **Data** implementation details (only Domain interfaces).
3. **App** module is the only one that sees everything to wire up the Dependency Injection.

**Key Patterns:**

* **Navigation Discovery**: Features expose `NavigationProvider` interfaces so the App module can "plug them in" dynamically.
* **Repository Pattern**: Mediates between Local (Room) and Cloud (Firestore) data sources.
* **ScreenUiProvider**: Decouples the Main Activity's Scaffold (TopBar/FAB) from individual screens.

## Licence

SplitTrip is proprietary, source-available software published on GitHub solely for architecture reference and portfolio visibility.

* **Permitted**: Viewing and reading the source code directly on GitHub.
* **Not Permitted**: Cloning, copying, building, self-hosting, modifying, redistributing, commercialising, or deploying the software (in whole or in part) without prior written consent from the copyright holder.
* **Contributions**: This repository does not accept external pull requests or third-party contributions.

See the [LICENSE](LICENSE) file for the full legal terms.

© 2026 Andrés Pedraza Míguez. All Rights Reserved.
