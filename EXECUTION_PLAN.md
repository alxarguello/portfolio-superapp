# Execution Plan

This is the build order I followed to take this repo from empty to working: twelve phases, each with a tight deliverable list and a definition of success that has to be true before the next phase starts. I wrote this up front and held myself to it.

Two principles run through the whole sequence:

1. **Vertical slices, not horizontal layers.** Build the foundation only as far as the next vertical needs it — never speculate two layers ahead. A vertical is "done" when it has data, UI, navigation, and tests that all hold together.
2. **Definition of success is a gate, not a checklist.** A phase doesn't end because the bullets are checked. It ends because the next phase can be built on top of it without revisiting decisions in this one.

The detailed phase notes — every deliverable, every gradle task, every test method — live in [`docs/internal/EXECUTION_PLAN-DETAILED.md`](./docs/internal/EXECUTION_PLAN-DETAILED.md). What's here is the spine.

---

## Phase 1 — Foundation

The repository, build system, and CI workflow exist before any production code lands.

**Deliverables**

- `settings.gradle.kts` declaring every module path, Kotlin DSL throughout.
- `gradle/libs.versions.toml` as the canonical version catalog. No version pins anywhere else.
- `build-logic/` with four convention plugins: `superapp.android-application`, `superapp.android-library`, `superapp.android-feature`, `superapp.kotlin-library`. Every module's `build.gradle.kts` uses one of these.
- `.gitignore` covering `.gradle/`, `build/`, `.idea/caches/`, `local.properties`, `.kotlin/`, `node_modules/`, build outputs at any depth.
- `.github/workflows/ci.yml` running `./gradlew test :app:assembleDebug` on every PR and push to main.
- `keystore/` with the demo keypair scaffolding (`generate-demo-key.sh`, public key checked in, private key gitignored).

**Definition of success**

- `./gradlew :app:assembleDebug` succeeds against an empty `:app` module.
- A new feature module's `build.gradle.kts` is six lines of plugin + namespace, no other configuration.
- CI runs and passes on a freshly cloned repo.

---

## Phase 2 — API libraries

The interfaces and data models that every other module depends on. These are pure Kotlin (`org.jetbrains.kotlin.jvm`) — no Android SDK on the classpath. They compile in seconds and unit-test on plain JVM.

**Deliverables**

- `:lib:navigation-api` — `AppRoute` sealed class, `NavigationIntent` sealed interface, `Navigator` interface, `NavigationIntentSerializer`.
- `:lib:auth-api` — `AuthManager` interface, `AuthState` sealed class.
- `:lib:network-api` — `HttpTransport` interface, `IdempotencyKeyProvider`, request/response DTOs.
- `:lib:storage-api` — `AppDataStore` interface, domain models (`Recipient`, `OperationState`, `ContactItem`, `Product`, `BottomNavConfig`, etc.), `OperationType` enum.
- `:lib:feature-flags` — `FeatureFlag` interface, `StubFeatureFlag` for tests.
- `:lib:observability` — `Crashlytics` and `MetricsTracker` interfaces.
- `kotlinx-binary-compatibility-validator` plugin applied; baseline `.api` files committed.

**Definition of success**

- Every `-api` module compiles standalone with `org.jetbrains.kotlin.jvm` only.
- `NavigationIntentSerializer.encode/decode` round-trips every `NavigationIntent` variant.
- `./gradlew :lib:navigation-api:apiCheck` passes; the baseline `.api` is committed.

---

## Phase 3 — Test infrastructure

The shared test fakes and harnesses every other module will pull in.

**Deliverables**

- `:test-shared` module with `FakeAppDataStore`, `FakeNetworkClient`, `FakeAuthManager`, `FakeFeatureFlag`, `TestDispatcherRule`.
- JUnit 5 + MockK + Turbine + `kotlinx-coroutines-test` wired into the convention plugin's test surface.
- `Fake<X>Dao` pattern documented for DAO-level integration tests (`FakeContactDao`, `FakePendingOperationDao`, `FakeProductDao`).

**Definition of success**

- `:test-shared` is on every feature module's `testImplementation` classpath via the convention plugin.
- `./gradlew :test-shared:test` runs and passes (the fakes have their own self-tests).
- A new `*ViewModelTest.kt` file can be written without manually wiring any test boilerplate.

---

## Phase 4 — Implementation libraries

The Android-specific implementations of the Phase 2 interfaces. These can run in parallel after Phase 3 closes.

**Deliverables**

- `:lib:storage-impl` — Room database, every `@Dao`, `RoomAppDataStore` implementing `AppDataStore`, AES-GCM `@TypeConverter` for encrypted payloads, the SQL CAS for `pending_operations`.
- `:lib:network-impl` — Ktor `HttpClient` provider, `KtorHttpTransport` implementing `HttpTransport`, JSON `ContentNegotiation` with `kotlinx.serialization`, `X-Idempotency-Key` interceptor.
- `:lib:auth-impl` — `KeystoreAuthManager` with `EncryptedSharedPreferences`, biometric prompt seam (interface only — implementation deferred to a real-device pass).
- `:lib:navigation-impl` — `Navigator` implementation that owns the `NavController` and the cross-vertical intent decode path.

**Definition of success**

- Each `-impl` module compiles, has unit tests, and is reachable from `:app` only (verticals depend on `-api` only).
- `RoomAppDataStore` queueOperation → observe → claimForSync round-trip is unit-tested.
- `KtorHttpTransport` round-trips every DTO via `MockEngine`.

---

## Phase 5 — Shell application

The `:app` module hosts the single Activity, the global Hilt graph, and the shell `NavHost` that knows the six top-level destinations.

**Deliverables**

- `MainActivity` (single Activity, Compose-only, `setContent { AppRoot() }`).
- `AppRoot` Composable wiring theme, system UI, the snackbar host, and the navigation Scaffold.
- `AppNavHost` with one `verticalDestination(AppRoute.X) { ... }` per vertical entry point.
- `BottomNavBar` driven by `BottomNavConfig` from DataStore; feature-flag gated tabs grayed out when disabled.
- `SyncWorker` (`CoroutineWorker`) that drains `pending_operations` with exponential backoff.
- `SuperApp` (`@HiltAndroidApp`) and the network/storage/auth Hilt modules.

**Definition of success**

- The shell launches on a fresh emulator, shows an empty home screen with the bottom nav, and navigates to the (placeholder) entry point of every vertical without crashing.
- `SyncWorker` claims work via the CAS — verified by a concurrent-claim unit test where exactly one of N parallel attempts wins.
- `BottomNavBar` reactively grays out a tab when its feature flag is disabled at runtime.

---

## Phase 6 — React Native bridge

The Compose-side host for RN bundles, plus the OTA bundle pipeline at runtime.

**Deliverables**

- `:lib:rn-bridge` containing:
  - `ReactNativeScreen` Composable (wraps `ReactRootView` in `AndroidView`, manages lifecycle).
  - `BundleLoader` — resolves the highest-priority bundle for a given `bundleId` (OTA-staged > APK asset).
  - `SignatureVerifier` with the public key embedded as a base64 constant.
  - `BundleUpdateService` — orchestrates download → verify → atomically swap.
  - `BundleVersionStore` — DataStore-backed mapping of `bundleId` → staged version.
  - `BundleDownloader` interface, with `LocalAssetsBundleDownloader` for demo / E2E.
  - `NetworkRequestBridge` Turbo Module (JS → native Ktor).
  - `TickBridge` Turbo Module (high-frequency stream batching).
- `scripts/sign-bundles.sh` signs every `.bundle` with the demo private key.
- `scripts/build-bundles.sh` produces release bundles from the TS sources.

**Definition of success**

- A signed bundle stages and becomes active at the next cold start of the JS context.
- A bundle whose `.sig` doesn't match the embedded public key is rejected; the APK-shipped bundle renders instead.
- The CI bundle-signature job re-verifies every committed `.bundle.sig` against `keystore/demo-public.pem` and fails if any signature has drifted.

---

## Phase 7 — Verticals

Each vertical follows the same template — entry point + intent-decoded NavHost + ViewModels + use cases + screens — but the data shape and UI runtime vary. They land in this order so the SendMoney pattern is settled before the others copy it.

### 7a. Settings

The control panel for runtime configuration. This vertical lands first because the others use its feature-flag toggles in their tests.

- `SettingsViewModel`, `BundleUpdatesViewModel`, `UpdateNavConfigUseCase`.
- Screens: `SettingsHomeScreen`, `FeatureFlagsScreen`, `NavConfigScreen`, `BundleUpdatesScreen`, `AboutScreen`.
- `BottomNavConfig` editable from `NavConfigScreen` — the bottom-nav layout is data, not code.

### 7b. SendMoney

The first full vertical — establishes the pattern for forms, confirmations, and the round-trip Flow contract.

- `SendMoneyUseCase`, `SendMoneyViewModel`, `SendMoneyDashboardViewModel`.
- Native Compose screens: Dashboard, Home, EmailSend, SmsSend, QrScan, Confirm, Success.
- RN bundle: `sendmoney/ConfirmationScreen.tsx` (post-confirmation receipt UI is OTA-updatable).
- Cross-vertical entry: `NavigationIntent.SendTo(Recipient.ByEmail | ByPhone | ByQrPayload)` opens the right form pre-filled.
- `BackHandler` discard-dialog contract on every form: dirty back surfaces a confirm dialog; clean back invokes `onBack` directly.

### 7c. Payment

Mirrors the SendMoney template against merchants instead of recipients.

- `InitiatePaymentUseCase`, `LoadUpcomingPaymentsUseCase`, `PaymentViewModel`, `UpcomingPaymentsViewModel`.
- Screens: `UpcomingPaymentsScreen` (entry), `PaymentHomeScreen`, `QrPayScreen`, `PaymentConfirmScreen`, `PaymentReceiptScreen`.
- RN bundle: `payment/ReceiptScreen.tsx`.

### 7d. Trading (backpressure demo)

The architectural showpiece for streaming data.

- `ExecuteTradeUseCase`, `LoadPortfolioUseCase`, `TickSimulator`.
- Native ticker stream: `Flow.conflate().sample(5_000)` delivers at most one update per 5 seconds to the UI.
- RN-side ticks: native batches via `TickBridge` before crossing the JS bridge.
- Screens: `TradingDashboardScreen`, `TradingScreen`, `TradingConfirmScreen`, `TradingSuccessScreen`.

### 7e. Contacts

Full native Compose with Paging 3 + sticky headers + search.

- `LoadContactsUseCase`, `LoadContactDetailUseCase`, `LoadContactHistoryUseCase`.
- `ContactsListScreen` with `LazyColumn` keyed by `ContactItem.id` — list mutations preserve row identity.
- Cross-vertical entry from "Send Money to this contact" — emits `NavigationIntent.SendTo(...)`.

### 7f. Shop

Fully RN-hosted. The architectural test for "RN-only vertical" — proves the pattern doesn't require a Compose surface per screen.

- `LoadCatalogueUseCase`, `CartRepository` (`@ViewModelScoped`).
- `ShopFeatureFlagGate` Composable wraps the RN NavHost — when `vertical.shop` is disabled, renders `ShopUnavailableScreen` (the only Compose surface in this vertical).
- RN bundle: `shop/FeedScreen.tsx`, `shop/ProductDetailScreen.tsx`, `shop/CartScreen.tsx`.

**Definition of success (for Phase 7 as a whole)**

- Every vertical has its own `EntryPoint` Composable that takes `(Navigator, NavigationIntent)`.
- Every vertical's ViewModels are unit-tested. Every architecturally-significant use case is unit-tested directly.
- Every cross-vertical `NavigationIntent` round-trips through serialization and resolves to the correct start destination.
- Every form's `BackHandler` discard-dialog contract is Compose-UI-tested.
- `ShopFeatureFlagGate` swaps content reactively when the `vertical.shop` flag toggles at runtime.

---

## Phase 8 — React Native bundles

The TypeScript sources for the OTA-shipped screens.

**Deliverables**

- `rn-bundles/` workspace with one TypeScript project per RN-served vertical: `sendmoney/`, `payment/`, `shop/`, `trading/`.
- Per-bundle `package.json` + `tsconfig.json`; shared types in `rn-bundles/types/bridges.ts`.
- Metro / RN bundler configuration that produces a deterministic `index.android.bundle` per vertical.
- Screen implementations consuming `NetworkRequestBridge` and `TickBridge` Turbo Modules.

**Definition of success**

- `npm run bundle --workspace=rn-bundles/sendmoney` produces a `.bundle` file that loads cleanly in `ReactRootView`.
- `npm run test --workspace=rn-bundles` passes (Jest unit tests for the JS-side logic).
- The `NetworkRequestBridge` round-trips a request from JS → native Ktor → backend (mocked) → JS without crossing the JS bridge for the actual socket.

---

## Phase 9 — OTA delivery

The end-to-end flow for shipping a bundle update without a store release.

**Deliverables**

- `BundleUpdateService.checkForUpdates(bundleId)` API, exercised from `BundleUpdatesScreen`.
- Atomic stage-and-swap: download to a temp file → verify signature → rename into `filesDir/bundles/`.
- `BundleVersionStore` records the staged version and the previous version (for rollback).
- A bundle whose verification fails is deleted; the previous version remains active.
- Documentation in [`keystore/README.md`](./keystore/README.md) for the production differences (KMS-backed signing, key rotation flow).

**Definition of success**

- A user staging a bundle from `BundleUpdatesScreen` sees the new version active after the next cold start.
- A bundle signed with the wrong key never renders. The user sees the previous version.
- The full pipeline — sign → stage → verify → render — is unit-tested with `BundleUpdateServiceTest` exercising the real `LocalAssetsBundleDownloader` + real `SignatureVerifier` + real filesystem moves.

---

## Phase 10 — Test suite

The full test surface, formalized.

**Deliverables**

- ViewModel unit tests for every architecturally-significant ViewModel (SendMoney, Payment, Trading, Contacts, Settings, BundleUpdates).
- Use case tests for every direct user-intent verb (SendMoney, InitiatePayment, ExecuteTrade, UpdateNavConfig, LoadCatalogue).
- DAO integration tests via the `Fake<X>Dao` pattern.
- Compose UI tests via Robolectric + JUnit 4 vintage engine: form validation (email + phone + amount), `BackHandler` discard-dialog contract, `LazyColumn` key stability, feature-flag gate.
- `NavigationIntentSerializer` round-trip tests for every variant.
- CAS dual-execution-prevention tests under both sequential and concurrent claims.
- CI workflow runs the full test suite + APK build + bundle-signature verification on every PR.
- API surface tests via `kotlinx-binary-compatibility-validator` on every `:lib:*-api` module.

**Definition of success**

- `./gradlew test` returns in under two minutes on a warm cache and runs ~27 Compose UI tests on plain JVM.
- A failing test blocks merge.
- A signed bundle whose signature doesn't match the committed public key blocks merge.
- Every `.api` file is committed; a breaking change to a `:lib:*-api` module fails CI without a version bump.

---

## Phase 11 — Performance

The measurable performance targets the demo commits to.

**Deliverables**

- `:benchmark` module applying `com.android.test` with macrobenchmark.
- `StartupBenchmark` measures cold start with and without a Baseline Profile.
- `StartupProfile` (`BaselineProfileRule`) capturing all four vertical navigations from cold.
- Generated `baseline-prof.txt` checked into `app/src/main/`; `profileinstaller` dependency in `:app` applies it at install time.
- App Startup providers for eager-loaded singletons: Cronet engine, Room database, WorkManager. LeakCanary, analytics, and RN bundle loading are explicitly deferred (not in the manifest initializer list).
- `reportFullyDrawn()` called from `MainActivity` after the first vertical lands.
- LeakCanary runs in `debugImplementation` only; the eight demo scenarios show zero leaks.
- Layout Inspector recomposition audit: Shop Feed scroll generates zero full-screen recompositions; SendMoney `EmailForm` typing recomposes only the email field.

**Definition of success**

- Cold start with the Baseline Profile is under 600ms on a Pixel 6 emulator running API 34.
- The Baseline Profile generates without error; `baseline-prof.txt` is non-empty.
- LeakCanary shows zero leaks across the eight demo scenarios.
- Every `UiState` is annotated `@Stable` (verified by visual recomposition audit).

---

## Phase 12 — Demo verification

The full demo runs end to end, on a fresh install, without manual intervention.

**Deliverables**

- A documented set of demo scenarios that exercise every architectural seam:
  1. Send money offline, then come back online and watch it confirm.
  2. Pay a merchant via QR, see the receipt render from the OTA bundle.
  3. Browse Shop, add to cart, check out — entirely RN.
  4. Watch the trading ticker — UI updates at most once per 5 seconds despite 60Hz native source.
  5. View a contact, send them money — cross-vertical `NavigationIntent.SendTo`.
  6. Toggle a feature flag in Settings; the corresponding vertical's tab grays out and the gate Composable swaps in.
  7. Stage a new RN bundle from `BundleUpdatesScreen`; cold-start and watch it activate.
  8. Reconfigure the bottom nav from Settings; the change is reactive.
- A short script (`demo-verify.sh`) that drives an emulator through scenarios 1–4 with `adb` + `idb` and asserts the expected UI text appears.

**Definition of success**

- All eight scenarios pass on a fresh emulator install.
- `./gradlew connectedAndroidTest` runs the demo-verify scenarios on Firebase Test Lab on every push to main.
- A reviewer can clone the repo, run `./gradlew :app:assembleDebug && adb install`, and reach scenario 1 in under five minutes from `git clone`.
