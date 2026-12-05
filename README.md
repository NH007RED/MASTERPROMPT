# NH Shop Bill Manager

A 100% offline Android Studio application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM + Repository**, and **Room Database (SQLite)** for small shops, retail stores, and wholesalers.

## Key Specifications
- **Compile / Target SDK**: 35 (`minSdk = 26`)
- **JDK**: 17
- **Gradle**: 8.7 | **AGP**: 8.5.2 | **Kotlin**: 2.0.21
- **Currency**: Indian Rupee (`₹`) with exact `BigDecimal` financial calculations (persisted as integer paise/milli-units)
- **Offline**: Zero internet permission, no Firebase, no cloud APIs

## Architecture & Packages
- `data.entity` — 8 Room entities (`CustomerEntity`, `CategoryEntity`, `ProductEntity`, `InvoiceEntity`, `InvoiceItemEntity`, `PaymentEntity`, `ShopSettingsEntity`, `StockMovementEntity`)
- `data.dao` — DAOs with aggregate queries for dashboard, reports, and customer ledgers
- `data.database` — `ShopDatabase` with foreign keys, indexes, non-destructive migration scaffold, and initial seed callback
- `data.repository` — Transactional repositories for billing, stock deduction/restoration, and payments
- `domain.model` & `domain.usecase` — `BillingCalculator` (`BigDecimal`) and `ValidateInvoiceUseCase`
- `pdf` — `InvoicePdfGenerator` (A4, 58mm, 80mm), `InvoicePrintAdapter`, `ReportPdfGenerator`
- `backup` — `BackupManager` (100% offline JSON export, validation, and transactional restore via Storage Access Framework)
- `ui.*` & `navigation` — Material 3 Light/Dark theme and all 24 screens

## Build
Open in Android Studio (JDK 17) or run on CI:
```bash
./gradlew assembleDebug testDebugUnitTest
```
