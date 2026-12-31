# StoreOps

StoreOps is an offline-first Android app for managing a small shop's inventory and sales. It is built with Kotlin and Jetpack Compose, uses an Arabic RTL interface, and works without an internet connection.

## Features

- **Products and categories:** browse, search, filter, add, edit, and archive products; low-stock warnings; category management without deleting linked products.
- **Point of sale and invoices:** shopping cart, discounts, cash/card/credit payments, stock validation, invoice history and details, and invoice cancellation that restores stock.
- **Purchases and suppliers:** record supplier purchases, update stock automatically, track amounts owed to suppliers, and cancel purchases safely.
- **Customers and credit:** select or create a customer during checkout, prevent credit sales without a customer, record partial payments, reject overpayments, and prevent archiving customers with an outstanding balance.
- **Dashboard and reports:** today's sales, approximate profit, outstanding customer balances, low-stock alerts, best sellers, inventory value, and reports by period.
- **CSV export:** export products and invoices through Android's Storage Access Framework, with Excel-friendly decimal money values and proper CSV escaping.
- **Barcode scanning:** scan a product barcode to search in Products or add it directly to the POS cart, with a clear message for unregistered barcodes.
- **Backup and restore:** save the complete shop database to a user-selected file and restore it after validating that the selected file is a supported StoreOps database.
- **Unit tests:** repository tests for customer/credit rules and CSV export using JUnit, MockK, and Kotlin Coroutines Test.

## Engineering decisions

- **Money is stored as `Long` piasters**, not `Double` pounds, to avoid floating-point rounding errors in invoices and reports.
- **Invoice prices are snapshotted at sale time**, so editing a product later does not change historical invoices or profit calculations.
- **Checkout is one Room transaction:** the invoice, invoice items, stock deduction, and stock movements are saved together or not at all.
- **Every stock change is documented** with a stock movement for sales, purchases, cancellations, and manual adjustments.
- **Archiving is used instead of hard deletion** for products and customers that are referenced by historical records.
- **Room migrations are implemented explicitly** as the database evolved from version 1 to 4 without losing existing data.
- **Customer and supplier balances are calculated** from completed transactions and payments instead of being stored as separate values that could drift out of sync.

## Tech stack

- Kotlin
- Jetpack Compose and Material 3
- MVVM with StateFlow
- Room with explicit migrations
- Hilt dependency injection
- CameraX and ML Kit barcode scanning
- Storage Access Framework for CSV export and database backup
- JUnit, MockK, and Kotlin Coroutines Test

## Architecture

```text
UI (Compose screens + ViewModels)
        ↓
Data (Room + repositories)
```

Screens collect and display state, ViewModels validate input and coordinate actions, repositories own the business rules and persistence, and Room exposes updates through `Flow`.

## Getting started

Open the project in Android Studio and run it on an Android emulator or device.

The app does not require internet access or API keys. Barcode scanning requires a camera, but the rest of the app works without one.

Run the unit tests with:

```bash
./gradlew testDebugUnitTest
```

---

*StoreOps is a learning and portfolio project. Its first planned version is complete.*
