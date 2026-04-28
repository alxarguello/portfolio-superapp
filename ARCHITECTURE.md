# Architecture

This document is the technical companion to the [README](./README.md). The README answers *"what is this?"* in two minutes; this document answers *"how is it actually built?"* for someone evaluating the engineering rigor.

I've kept this lean on purpose — every section has a deeper version in [`docs/internal/ARCHITECTURE-DETAILED.md`](./docs/internal/ARCHITECTURE-DETAILED.md) if you want the full reference. What's here is the architecture's spine: the decisions that shape every module, the seams I drew, and the contracts I expect every contributor to hold.

> **Note on production readiness vs. demo scope**
>
> While my professional background is rooted in high-stakes mobile security (NDK hardening, anti-reverse-engineering, and zero-trust patterns), this repository is primarily an *architectural showcase* focused on modularity, hybrid state management, and developer productivity. Security is a topic on its own; the focus here is architecture.
>
> To keep the demo lean and runnable for evaluators, I've intentionally scoped out deep-security implementations such as Play Integrity attestation, biometric-bound Keystore operations, and root detection. In a production SuperApp environment, those would be integrated as cross-cutting middleware within `:lib:network-impl` and `:lib:auth-impl` — the architecture has the seams; what's missing is the implementation depth, on purpose.

---

## 1. Overview

The app has five product verticals — Send Money, Payment, Shop, Contacts, Trading — plus a Settings vertical for runtime configuration. The shell is single-Activity Compose. Each vertical owns its own private NavHost, its own ViewModels, and its own Hilt module. Cross-vertical communication goes through a typed `NavigationIntent`; cross-vertical screens are never named directly.

Two of the verticals (Send Money, Payment) are hybrid — Compose for forms and security-gated screens, React Native for the post-confirmation UI that benefits from OTA updates. One (Shop) is fully RN. Two (Contacts, Trading) are fully native Compose. That mix isn't accidental — each vertical's UI choice follows from how often the screen needs to change and whether security primitives are involved.

Every layer below the UI is offline-first. The user pressing "Send" produces a row in a local `pending_operations` table; the UI observes that row via `Flow`; a `WorkManager` worker syncs it to the network in the background. The network is just one path that updates Room — never the source of truth.

---

## 2. Tech stack

Versions are the canonical truth in [`gradle/libs.versions.toml`](./gradle/libs.versions.toml). This table explains *why* each pin.

### Platform

| Property | Value | Why |
|---|---|---|
| **Language** | Kotlin 2.0.0 (K2) | Standard for modern Android; K2 is stable and required for the latest KSP2. |
| **Min SDK** | 26 | Covers ~97% of active devices and is required for hardware-backed Keystore on every supported device. |
| **Compile / target SDK** | 35 | Latest stable — required for predictive back gesture support. |
| **Build** | Gradle 8.7 + AGP 8.5.0 + Kotlin DSL | Convention plugins eliminate per-module boilerplate; Kotlin DSL gives me autocomplete and type safety in build scripts. |

### UI & navigation

| Layer | Choice | Rejected | Why |
|---|---|---|---|
| Native UI | Jetpack Compose (BOM 2024.05) | XML Views | Composable-scoped testing, no `findViewById`, no `ViewBinding` ceremony. |
| OTA UI | React Native 0.74 + Hermes + New Architecture (Fabric + Turbo Modules) | Flutter, WebView | RN bundles update without a store release. Flutter is AOT-compiled (no OTA). WebView lacks native gesture fidelity and JSI-based zero-copy bridges. |
| Navigation | Navigation Compose 2.7.7 + custom `AppRoute` sealed class + `NavigationIntent` | String-based routes | Sealed-class routes catch destination typos at compile time. `NavigationIntent` decouples callers from internal screen names. |
| State | `StateFlow` + `SharedFlow` (coroutines 1.8) | `LiveData`, RxJava | Coroutine-native; composable-friendly via `collectAsStateWithLifecycle`; `SharedFlow` handles one-shot events without the "consume once" footgun. |

### Data, networking, background

| Layer | Choice | Rejected | Why |
|---|---|---|---|
| Storage | Room 2.6.1 + Paging 3 + DataStore (Proto) 1.1 | Realm, raw SQLite, `SharedPreferences` | Type-safe DAOs, native `Flow` queries, transactional preference writes. Room generates `PagingSource` directly from `@Query`. |
| Auth token | EncryptedSharedPreferences | Room, DataStore | One opaque string — Room is over-engineered. AES-256-GCM with hardware-backed Keystore, automatic. |
| Networking | Ktor 2.3 (CIO engine) + `MockEngine` for tests | OkHttp + Retrofit, Cronet + JNI | Ktor is multiplatform-ready (swap engines, not rewrite client code). `MockEngine` lets unit tests exercise the real serialization path on plain JVM — no socket, no Robolectric. |
| Background | WorkManager 2.9 + `CoroutineWorker` | `JobScheduler` directly, `AlarmManager`, foreground services | WorkManager respects Doze and battery constraints automatically; `CoroutineWorker` integrates with coroutines natively. |
| DI | Hilt 2.51 + KSP | Manual Dagger, Koin | Hilt eliminates the boilerplate Dagger 2 demands; Koin is runtime-resolution (no compile-time safety). KSP is ~2× faster than KAPT incrementally. |

### Security

| Concern | Choice | Why |
|---|---|---|
| Key storage | Android Keystore (hardware-backed on API 28+) | Keys are non-extractable; private keys never leave the secure element. |
| Token at rest | EncryptedSharedPreferences | Backed by Keystore; AES-256-GCM; automatic IV management. |
| Biometric gate | `BiometricPrompt` (1.2.0) | Single API for fingerprint + face + device credential. |
| Device attestation | Play Integrity | SafetyNet was deprecated June 2024. |
| OTA bundle signing | RSA + `Signature.getInstance("SHA256withRSA")` | Asymmetric — the private key stays on the build server; only the public key ships in the binary. The demo uses PKCS#1 v1.5 because that's what `openssl dgst -sha256 -sign` produces by default; RSA-PSS is a one-line upgrade in `scripts/sign-bundles.sh` and `SignatureVerifier`. |
| Cert pinning | `network_security_config.xml` | OS-level — applies to every HTTP client in the process and can't be bypassed by app code. |

### Testing

| Layer | Choice | Why |
|---|---|---|
| Unit | JUnit 5 + MockK + Turbine | Kotlin-first mocking, structured `Flow` assertions. |
| Compose UI | Robolectric + `createComposeRule` (no emulator) | Runs on plain JVM via the JUnit Vintage engine alongside JUnit 5. ~27 Compose UI tests today. |
| Integration | Room in-memory + Hilt Testing (`@HiltAndroidTest`, `@TestInstallIn`) | In-memory Room runs real SQL; mocked DAOs only test that methods were called. |
| E2E (RN) | Detox 20 | Synchronizes with the JS event loop before asserting; Appium treats RN as a black box and is flake-prone. |
| API surface | `kotlinx-binary-compatibility-validator` | Generates `.api` files; CI fails if a `:lib:*-api` module's public surface breaks without a version bump. |

---

## 3. Layered architecture

The vertical slice from a user gesture to the database:

```
Compose / RN screen
    │  collectAsStateWithLifecycle
    ▼
ViewModel (StateFlow<UiState>, SharedFlow<Event>)
    │  invokes
    ▼
Use case (one per user-intent verb)
    │  reads / writes
    ▼
Repository (single source of truth: Room)
    │  observes / mutates
    ▼
DAO ↔ Room database  ────►  WorkManager sync ────► Ktor HttpTransport
                                                       │
                                                       ▼
                                                    Backend
```

Three rules govern this stack:

1. **The UI never reads the network directly.** Every read goes through Room. Every write goes into Room first, with a `pending_operations` row that the sync worker drains.
2. **Use cases own one verb each.** `SendMoneyUseCase`, `InitiatePaymentUseCase`, `ExecuteTradeUseCase`. They don't accumulate methods; they don't share state. If a vertical needs three verbs, that's three use cases.
3. **The repository is the only thing that knows about Room.** ViewModels and use cases never touch DAOs directly. Repositories expose `Flow<DomainModel>` and `suspend fun queueX(...)` — nothing more.

---

## 4. Module structure

Fifteen modules, organized into three categories:

| Category | Pattern | Examples |
|---|---|---|
| Application | One module — the shell | `:app` |
| Verticals | One module per product vertical | `:vertical:sendmoney`, `:vertical:payment`, `:vertical:shop`, `:vertical:contacts`, `:vertical:trading`, `:vertical:settings` |
| Shared libraries | `-api` (pure Kotlin interfaces) + `-impl` (Android implementations) | `:lib:auth-api` / `:lib:auth-impl`, `:lib:network-api` / `:lib:network-impl`, `:lib:storage-api` / `:lib:storage-impl`, `:lib:navigation-api` / `:lib:navigation-impl` |
| Cross-cutting | Single-module shared infra | `:lib:rn-bridge`, `:lib:observability`, `:lib:feature-flags`, `:test-shared`, `:benchmark`, `:build-logic` |

### Why the `-api` / `-impl` split

This is the most important convention in the build. Every shared library has two modules: a pure-Kotlin `-api` module that declares the public surface (interfaces, sealed classes, data classes — no Android SDK on the classpath), and an `-impl` module that provides the Android-specific implementation. Verticals depend on `-api` modules only; the shell is the only thing that wires `-impl` modules into the Hilt graph.

I picked this pattern because it solves four problems at once:

1. **Compile-time isolation.** `:vertical:sendmoney` compiles against `AppDataStore` (an interface) and never sees `RoomAppDataStore` (the Room-backed implementation). A change to a Room schema, an Android dependency upgrade, or a Cronet binding refactor doesn't trigger a recompile of any vertical. Build cache hit rates stay high; incremental builds stay fast.
2. **Test feedback in milliseconds.** Verticals' unit tests run on plain JVM (`org.jetbrains.kotlin.jvm`), not on Robolectric or instrumented runners. Nothing in a vertical's dependency graph loads the Android framework. A vertical's full test suite runs in under a second; ~27 Compose UI tests across the project run in under two minutes total.
3. **Swappable implementations without architectural change.** `KtorHttpTransport` is one implementation of `HttpTransport`. Tomorrow `CronetHttpTransport` could be another; the verticals don't know or care, and the shell binds whichever is wired up. The same property gives me the multiplatform escape hatch — sharing `:lib:storage-api` with an iOS target via KMP doesn't require restructuring it; it's already pure Kotlin.
4. **Contract-first development.** Designing the `-api` first forces the consumer's perspective: the interface comes from "what the vertical needs to do" ("queue an operation", "observe state"), not from "what Room can do" ("here's a `@Dao` method"). That alignment is what keeps the surface honest as the implementation grows underneath.

The cost is doubling the module count for shared libraries. It's worth it.

**Convention plugins live in `build-logic/`.** A new feature module's `build.gradle.kts` is six lines:

```kotlin
plugins {
    id("superapp.android-feature")
}

android {
    namespace = "com.demo.vertical.<name>"
}
```

The `superapp.android-feature` convention plugin owns Compose, Hilt + KSP, the Compose UI test surface (Robolectric + JUnit 4 vintage engine + `compose-ui-test-junit4`), navigation-compose, lifecycle, and the `:test-shared` test dependency. New verticals don't repeat any of that.

---

## 5. Hybrid navigation

I split navigation into two layers because a 15-module monorepo can't afford a flat global route table.

### Shell layer

The shell knows exactly six destinations, one per `AppRoute` sealed class case:

```kotlin
sealed class AppRoute(val path: String) {
    data object SendMoney : AppRoute("sendmoney")
    data object Payment   : AppRoute("payment")
    data object Shop      : AppRoute("shop")
    data object Contacts  : AppRoute("contacts")
    data object Trading   : AppRoute("trading")
    data object Settings  : AppRoute("settings")
}
```

The shell can't reference, link to, or assert anything about a vertical's internal screens — they don't exist on its compile classpath. Adding a screen to a vertical doesn't change the shell. Removing a screen doesn't break the shell.

### Vertical layer

Each vertical owns its own private `NavHost` rooted at its `EntryPoint` Composable. Internal routes are private to the vertical's module. The vertical's entry point takes a `NavigationIntent` parameter — that's the only data the shell hands across the boundary.

### NavigationIntent

Cross-vertical communication is intent-based, not screen-name-based:

```kotlin
sealed interface NavigationIntent {
    data object None : NavigationIntent
    data class SendTo(val recipient: Recipient) : NavigationIntent
    data class OpenProduct(val productId: String) : NavigationIntent
    data class OpenCart : NavigationIntent
    data class ViewContact(val contactId: String) : NavigationIntent
    // ...
}
```

When Contacts wants to send money to a contact, it doesn't say *"navigate to `vertical/sendmoney/email-form`"*. It says *"open the SendMoney vertical with `NavigationIntent.SendTo(Recipient.ByEmail(...))`"*. SendMoney decides which screen that intent maps to — and can refactor that mapping without coordinating with Contacts.

The intent serializes via `kotlinx-serialization`, so it round-trips through `NavBackStackEntry` arguments and through deep links without losing type information.

Diagram: [The shell knows six destinations](./README.md#2-the-shell-knows-six-destinations-the-verticals-dont-leak), in the README.

---

## 6. UI layer

### Compose contracts

Every Composable that observes state follows three rules:

1. **`StateFlow<UiState>` for state, `SharedFlow<Event>` for one-shots.** State is rendered every time it changes. Events (snackbars, navigations, toasts) fire once and disappear — `SharedFlow` is the right shape because re-collecting won't re-fire old events.
2. **Always `collectAsStateWithLifecycle()`** — never raw `collectAsState()` or `LaunchedEffect { flow.collect { ... } }`. Lifecycle-aware collection cancels when the screen drops below `STARTED` so background screens don't burn CPU.
3. **`UiState` data classes are `@Stable`.** Compose's smart recomposition skips composables whose inputs haven't changed only if the inputs are stable. A non-stable `UiState` invalidates that optimization across the whole subtree.

For lists: `LazyColumn` items always have stable keys (`items(list, key = { it.id })`). Without keys, a list mutation shreds row identity and triggers needless recomposition; with keys, Compose keeps the same node bound to the same logical item even after the list reorders.

### React Native integration

RN bundles run inside a `ReactRootView` hosted in Compose via `AndroidView`. The wrapper Composable (`ReactNativeScreen`) owns the lifecycle: it inflates `ReactRootView` in the factory lambda, registers a `NativeCallbackBridge` listener for JS→Native events, and unregisters everything in `DisposableEffect.onDispose`.

Two bridges between native and JS:
- **`NetworkRequestBridge`** — Turbo Module that hands network requests from JS to the native Ktor client. JS doesn't open its own sockets; this means cert pinning + the OS network security config apply uniformly.
- **`TickBridge`** — Turbo Module for high-frequency streams (price ticks). Native batches ticks before crossing the bridge so the JS event loop doesn't get hammered.

---

## 7. OTA bundle pipeline

OTA is a trust boundary, not a convenience. Anyone who can drop a file on the bundle server is one signature check away from running arbitrary code in the user's app. The signature check is non-negotiable.

### Signing (build time)

`scripts/sign-bundles.sh` signs every `.bundle` in `app/src/main/assets/bundles/` with the demo private key (`keystore/demo.pem`, gitignored), producing a sibling `.bundle.sig`. The signature algorithm is `SHA256withRSA` (PKCS#1 v1.5).

Production differences:
- The private key lives in CI/CD secrets (KMS, GitHub Actions secret) — never on a developer machine.
- The public key is rotated through new app releases (it's embedded in the native binary, not the bundle).
- Bundle signing runs in CI, not locally.

### Verification (runtime)

`BundleLoader.resolveBundle(bundleId)` returns the path to the highest-priority bundle for a vertical:

1. **Staged OTA bundle** at `filesDir/bundles/<id>.bundle` if it exists and a sibling `.sig` file is present.
2. **APK-shipped bundle** at `assets/bundles/<id>.bundle`.

`SignatureVerifier` checks the `.sig` against the public key embedded as a base64 string in `lib/rn-bridge/.../SignatureVerifier.kt`. APK-shipped bundles don't get checked at runtime — the APK signature already covers them. Only OTA-staged bundles need verification.

A bundle that fails verification falls back to the APK-shipped one. The user sees the previous version of the screen; they don't see broken UI.

### Update flow

`BundleUpdateService` orchestrates: download → verify → atomically swap. The `BundleVersionStore` (DataStore-backed) tracks which version is staged for each `bundleId`. A staged bundle becomes active at the next cold start of the JS context.

Architectural seam: `BundleDownloader` is an interface. The demo ships `LocalAssetsBundleDownloader` (reads from APK assets — useful for end-to-end testing the verify+stage path without a real backend). A `HttpBundleDownloader` is the obvious production-shape implementation; it's not in this repo because the demo doesn't need it.

Diagram: [The OTA bundle pipeline](./README.md#4-the-ota-bundle-pipeline-is-small-signed-and-trustworthy), in the README. Detailed flow in [`keystore/README.md`](./keystore/README.md).

---

## 8. Data layer — Room + DataStore

### Room as source of truth

The UI observes `Flow` queries from Room. The user pressing "Send" produces three transactions:

1. Insert a row in `pending_operations` (state = `Idle` → `Pending`).
2. The repository emits the new state from its `Flow<OperationState>`.
3. The UI updates immediately — long before any network call returns.

The sync worker drains `pending_operations`:
1. Reads rows where `state = Pending` and `nextRetryAt <= now`.
2. Posts to the network via Ktor.
3. On success: mutates the row to `Confirmed`. The repository's `Flow` re-emits; the UI updates.
4. On failure: mutates to `Error`, increments `retryCount`, computes `nextRetryAt` with exponential backoff.

This shape gives offline-first for free. A user pressing "Send" with no network sees their transfer move to "Pending"; when the network comes back, the worker drains the queue and the UI updates without any code in the screen knowing the network ever dropped.

### Encryption

Every payload that lands in Room is AES-GCM encrypted via a `@TypeConverter` that wraps `Cipher`. The encryption key is derived from a Keystore-backed master key. Even with root access to the device, the database file is opaque without the Keystore.

### CAS for dual-execution prevention

The sync worker uses a SQL CAS (compare-and-swap) on the `pending_operations` row's `state` column to claim work:

```sql
UPDATE pending_operations
SET state = 'InFlight', claimedBy = :workerId
WHERE id = :id AND state = 'Pending'
```

Returns 1 if the worker wins the race, 0 if another worker already claimed it. This is the only thing that prevents a duplicate network call when WorkManager schedules two workers concurrently (which it can, especially on retry).

### DataStore for preferences

User preferences (theme, locale, bottom-nav config, feature-flag overrides) live in a Proto-backed DataStore. I picked Proto over the legacy `SharedPreferences`-flavored DataStore because the schema is typed, versioned, and migration-friendly. Reads are non-blocking suspend functions; writes are transactional.

---

## 9. Networking — Ktor

The HTTP client is Ktor with the CIO engine. The `HttpTransport` interface in `:lib:network-api` is the seam — swapping the engine (Cronet, OkHttp, native iOS via KMP) is one new implementation, not a refactor.

```kotlin
interface HttpTransport {
    suspend fun <T> get(path: String, deserializer: KSerializer<T>): T
    suspend fun <T> post(path: String, body: Any, deserializer: KSerializer<T>): T
}
```

Three guarantees the transport upholds:
- **`X-Idempotency-Key` on every mutation.** UUIDv4 generated client-side, included in the header. Backends that follow the convention dedup retried writes.
- **Cert pinning via `network_security_config.xml`.** The transport doesn't manage certs; the OS does.
- **`MockEngine` for tests.** Unit tests substitute `HttpTransport` with a Ktor `MockEngine`-backed implementation that returns canned responses. No socket, no Robolectric, no `androidTest/`.

A Cronet (HTTP/3, QUIC) implementation via JNI/C++ would be a one-class swap-in. I considered building it for this repo and decided against — it would have added 2,000+ lines of C++ for a single bullet. That demo lives in a separate dedicated project where it's the focus, not a sidebar.

---

## 10. Concurrency & state

### Coroutines, Flow, structured concurrency

Every async operation uses `suspend` functions and structured concurrency. No `AsyncTask`, no raw threads, no `RxJava`. ViewModel scopes use `viewModelScope`; WorkManager workers extend `CoroutineWorker`; Hilt's `@WorkerThread`-flavored injectables are wrapped in `withContext(Dispatchers.IO)` at the call site.

### Backpressure for streaming data

The Trading vertical demonstrates the project's backpressure strategy. Stock ticks arrive at 60Hz from the simulator. Without backpressure, a 60Hz update stream into a Compose `LazyColumn` would melt the UI thread. Two layers of damping:

1. **Native `Flow.conflate().sample(5_000)`.** `conflate()` drops intermediate values when the collector is slower than the emitter. `sample(5_000)` emits at most one value per 5-second window. The combination guarantees the UI sees at most one update every 5 seconds, regardless of the source rate.
2. **TickBridge batching for the RN side.** Native batches ticks into a `TickBatch` payload before crossing the JS bridge. JS receives one message per batch instead of one per tick. The JS event loop never sees the raw 60Hz stream.

The 5-second window is the architectural backpressure demo. It would be wrong for a real trading product (5-second-stale prices are unusable for execution) — it's tuned for the demo's narrative, not for accuracy.

### Thread-safety contracts

- `@Singleton`-scoped infrastructure (database, Ktor client, BundleLoader) must be thread-safe internally.
- `@ViewModelScoped` use cases and repositories don't need to be thread-safe — they're scoped to a single ViewModel and the ViewModel only touches them from the main thread or a `viewModelScope`-launched coroutine.
- DAOs are thread-safe by Room's contract.

---

## 11. Dependency injection — Hilt

I use Hilt with explicit component scoping, not "just inject everything `@Singleton`":

| Scope | Use for | Examples |
|---|---|---|
| `@Singleton` | Process-wide infrastructure | `AppDatabase`, `HttpClient`, `BundleLoader`, `FeatureFlag`, `Navigator` |
| `@ActivityRetainedScoped` | State that survives configuration changes but is per-Activity | (rare in this app — single-Activity) |
| `@ViewModelScoped` | Use cases and per-flow state | All `*UseCase` classes, `CartRepository` (in-flight cart for one Shop session) |
| Unscoped | Stateless utilities | DTO mappers, validators |

Every `@Singleton` is a potential leak across users, across logins, across reconfigs. The line I draw: if the dependency holds state that should reset when the user logs out, it's not `@Singleton`. If it's a connection pool or a database handle, it is.

Hilt + KSP handles all of this at compile time. KSP is ~2× faster than KAPT for incremental builds, which matters when convention-plugin changes invalidate the whole graph.

---

## 12. Security

### What's protected

| Surface | Mechanism |
|---|---|
| Auth token at rest | EncryptedSharedPreferences (AES-256-GCM, Keystore-backed master key) |
| Domain payloads at rest | AES-GCM `@TypeConverter` on Room columns; key derived from Keystore master key |
| Network in transit | TLS via Ktor; cert pinning via `network_security_config.xml` |
| OTA code distribution | RSA-signed bundles; public key embedded in the native binary |
| `Priority.CRITICAL` operations (planned) | `BiometricPrompt` gate; native-Compose only, never inside RN |
| Device integrity (planned) | Play Integrity API for high-value endpoints |

### What's intentionally not protected

- **Bundle signing in this repo uses PKCS#1 v1.5, not RSA-PSS.** That's a one-line upgrade documented in [`keystore/README.md`](./keystore/README.md). Demo signing keys, demo signing algorithm.
- **No biometric prompt path is implemented end-to-end.** The architecture documents where it goes (native Compose, `Priority.CRITICAL` only). I left it out because biometrics need real-device testing to be credible — emulator tests give false confidence.
- **No rooted-device detection.** Play Integrity provides this at the platform level; integrating it on every API call is a separate concern.

### Trust boundary the OTA pipeline enforces

The public key lives in the native binary (not in a config file, not on the bundle server). To compromise the OTA channel, an attacker would need to either:
- Sign a malicious bundle with the legitimate private key (which lives in CI secrets), or
- Replace the public key in the binary (which means shipping a malicious app version — not an OTA-only attack).

The asymmetric signing means the bundle server is in the *delivery* path but not in the *trust* path.

---

## 13. Testing strategy

### Unit tests (JVM, no emulator)

- **JUnit 5** for the runner, **MockK** for Kotlin-first mocking, **Turbine** for `Flow` assertions.
- Every ViewModel has a test class. Every architecturally-significant use case has a test class.
- `MockEngine` (Ktor) for network. `Fake<X>Dao` classes in `:test-shared` for Room. `FakeAppDataStore` for the storage abstraction.

### Compose UI tests (Robolectric, no emulator)

- **`createComposeRule()` + Robolectric 4.14**. Runs on plain JVM via the JUnit 4 → JUnit Platform Vintage engine bridge, alongside the JUnit 5 ViewModel suite.
- Convention plugin wires `compose-ui-test-junit4` + `ui-test-manifest` into every feature module.
- ~27 Compose UI tests today: form validation (`EmailSendScreenTest`, `SmsSendScreenTest`), `BackHandler` discard-dialog contract, `LazyColumn` key-stability under list mutation, feature-flag gate (`ShopFeatureFlagGateTest`).

### Integration tests

- **Room in-memory** for DAO tests where SQL semantics matter.
- **Hilt Testing** (`@HiltAndroidTest`, `@TestInstallIn`) for component-graph integration.
- The convention is `Fake<X>Dao` over in-memory Room when the SQL semantics are simple enough — pure JVM is faster than Robolectric.

### E2E tests

- **Detox 20** for RN screens. Detox synchronizes with the JS event loop before asserting; Appium treats RN as a black box and is flake-prone.

### CI gate

`./gradlew test :app:assembleDebug` runs on every PR. A second job verifies every committed `.bundle.sig` matches `keystore/demo-public.pem` — catches hand-edited bundles or stale public keys after a rotation.

---

## 14. Architectural decisions (compact)

These are the decisions I'd defend in a design review. Each one trades one thing off against another; I'm naming the trade-off because it's the maturity signal.

| # | Decision | Trade-off |
|---|---|---|
| 1 | **The shell knows six destinations.** Verticals own their internal navigation. | Verticals can't peer at each other's screens — including for testing. The discipline is worth more than the convenience. |
| 2 | **Cross-vertical communication is intent-based.** Never screen names. | Adding an intent variant is one place; calling it is another. More type ceremony, much less coupling. |
| 3 | **Room is the single source of truth.** The network writes into Room. | Two state-update paths converging on Room (user action + network sync) need careful CAS. The DAO-level CAS does this. |
| 4 | **Hybrid Compose + RN.** Native for security-gated, RN for high-velocity product UI. | Two UI runtimes, two test stacks, two state shapes. The OTA capability for product screens is worth the duplication. |
| 5 | **OTA bundles are RSA-signed; public key in the native binary.** | Key rotation requires an app release. That's the right shape — OTA is a trust boundary, not a convenience. |
| 6 | **Hilt with explicit component scopes.** `@Singleton` for infra, `@ViewModelScoped` for use cases. | More annotations to learn; many fewer cross-user/cross-login leaks. |
| 7 | **`StateFlow` + `SharedFlow`, never `LiveData`.** | LiveData is lifecycle-aware but not coroutine-native or composable-friendly. The project standardizes on Flow throughout. |
| 8 | **Backpressure via `conflate()` + `sample(5_000)` on streaming Flows.** | A 5-second window is wrong for real trading — it's the demo's pedagogical backpressure illustration. Production tunes the window per stream. |
| 9 | **Ktor + `MockEngine` for tests.** Cronet/JNI is a one-class swap-in but lives in a separate project. | The repo doesn't demonstrate HTTP/3. The seam to add it is in place. |
| 10 | **Single-Activity Compose.** No Fragments. | Fragment-aware libraries (older nav, some Maps integrations) need wrappers. Worth it. |
| 11 | **Convention plugins in `build-logic/`.** | Six-line module build files; one place that owns Compose + Hilt + Robolectric configuration for every feature module. |
| 12 | **`-api` (pure Kotlin) / `-impl` (Android) module split.** | Twice as many modules, but verticals can compile + unit-test without loading Android. Test feedback in milliseconds. |

The detailed ADRs (with the decision history and the alternatives I considered) live in [`docs/internal/ARCHITECTURE-DETAILED.md`](./docs/internal/ARCHITECTURE-DETAILED.md#20-key-architectural-decisions-adrs).

---

## 15. Scaling strategy

The architecture is designed to scale along two axes: **organizationally** (more teams owning more code without coordination overhead) and **physically** (delivering more features without bloating the install size). Both directions are addressed by the same module-structure discipline; they're just two ways of using the same seams.

### Internal modules today, published artifacts tomorrow

Every shared module is shaped from day one to lift cleanly out of this repo and ship as a published artifact. That's not aspirational — it's a property the architecture maintains on purpose, because the realistic scaling path for any mobile platform team is: today one team owns everything; in eighteen months the auth team owns `:lib:auth-api` / `:lib:auth-impl`, the storage team owns its own pair, and each ships on its own release train. I designed the seams to support that hand-off without architectural rework.

Three properties make this work:

1. **`-api` modules are pure Kotlin.** They depend only on the standard library and `kotlinx-coroutines-core`. No Android SDK. No Hilt. No project-internal imports. That means `:lib:storage-api` is shaped exactly like a published library would be — there's no Android-only type leaking into the public surface that would block external consumers.
2. **The public surface is governed by `kotlinx-binary-compatibility-validator`.** Every `-api` module has a committed `.api` file describing its public surface. CI fails if a breaking change lands without a version bump. That's the same governance you'd apply to a published library — except the consumers are in-tree today instead of on Maven Central.
3. **Verticals depend only on `-api` modules and the cross-vertical seams** (`:lib:rn-bridge`, `:lib:observability`, `:lib:feature-flags`, `:lib:navigation-api`). A vertical never imports another vertical's internals. `NavigationIntent` is the only data structure that crosses between verticals, and it's owned by `:lib:navigation-api` — the publish-ready API module.

To turn `:lib:storage-api` into `com.demo.platform:storage-api:1.0.0` on Maven Central tomorrow, the steps are mechanical: apply the `maven-publish` plugin, set group + version, run `./gradlew :lib:storage-api:publish`. Consumer modules swap `project(":lib:storage-api")` for `com.demo.platform:storage-api:1.0.0`. Nothing in the consumer code changes — the wiring is type-safe, the `.api` file already documents the contract, the dependency direction is already top-down.

The same property applies to verticals. A team that owns SendMoney could fork `:vertical:sendmoney` to its own repo, publish it as `com.demo.product:sendmoney:1.0.0`, and the shell consumes it identically: the `verticalDestination(AppRoute.SendMoney) { SendMoneyEntryPoint(...) }` wiring is the same regardless of whether SendMoney resolves via `project(...)` or via Maven coordinates. The cross-vertical contract — `NavigationIntent` in, callbacks out — never changes.

Two non-trivial things this makes possible:

- **Independent release cadences.** A storage-team patch ships as `:lib:storage-impl:1.2.3` next Tuesday without coordinating with the SendMoney release. The shell pulls the patch on its next build.
- **Consumer-driven contract testing across team boundaries.** Each `-api` module's `.api` file is a contract. A consumer can pin to a specific minor version, run their tests against it, and only adopt the next minor when their tests still pass against the new `.api`. That's how mobile platform teams actually decouple in practice.

The convention plugins in `build-logic/` reinforce all of this. Adding `apply(plugin = "maven-publish")` plus `group` + `version` to `superapp.android-library` and `superapp.kotlin-library` would publish every shared module to Maven coordinates consistently — without touching a single feature module's build script. The seam was already there.

### Dynamic Feature Modules — on-demand delivery

The same module structure that supports multi-team scaling also supports Android Dynamic Feature Modules (DFMs) — split delivery via Play Asset Delivery, where the base APK ships with the shell and commonly-used verticals, and other verticals download on first use. The architectural property the project demonstrates is that **converting a vertical to a DFM is a build-system change, not an architectural one**.

Three properties make this work without rework:

1. **The shell only knows `AppRoute` sealed objects.** It doesn't import a vertical's classes at compile time. Each vertical's `EntryPoint` Composable is reached through `verticalDestination(AppRoute.X) { ... }`, and the lookup can be deferred until the DFM is installed. The pattern: register a `Provider<EntryPoint>` for each route; the provider is null until the DFM is installed; the shell shows a "downloading…" state for unresolved routes and triggers `SplitInstallManager.startInstall(...)` lazily.
2. **Cross-vertical communication is intent-based.** A `NavigationIntent.OpenProduct(productId)` doesn't require the calling vertical to know how Shop renders it. If Shop is a DFM and isn't installed, the shell intercepts the intent, triggers the install, and re-fires the intent once the DFM is ready. Caller code doesn't change.
3. **`-api` modules belong in the base; `-impl` modules can live in DFMs.** Pure-Kotlin `-api` modules are tiny and have no native code, so shipping them in the base APK is cheap. The Android-specific `-impl` modules (Room schemas, Cronet bindings, etc.) can ship inside the DFM that needs them. Verticals depend on `-api` only — they're the same shape whether `-impl` is in the base or in a DFM.

Concretely, to convert `:vertical:shop` to a DFM: change its plugin from `com.android.library` to `com.android.dynamic-feature`, declare the base-module dependency, register the route lazily in the shell, and gate resolution on `SplitInstallManager.getInstalledModules()`. The vertical's source code doesn't change. The cross-vertical contract doesn't change.

What DFMs are *not* a substitute for:

- **DFMs reduce install size; they don't hide code.** Deferring a vertical to a DFM doesn't remove it from the codebase or from the trust boundary. It just delays the bytes hitting the device until the user actually needs them.
- **DFMs aren't free for every vertical.** A vertical that's used immediately after install hurts more than it helps as a DFM (the user pays a download wait the first time they tap). The candidates are verticals with low first-week usage — regional features, premium-tier features, AR scanning, large RN bundle screens that can ship as the DFM's payload.

The architecture supports DFMs because the seams already model "code that may not exist at this point in time" — the same property that makes modules externalizable to other repos. Multi-team scaling and on-demand delivery turn out to need the same architectural discipline.

---

## 16. Definition of success

This architecture works when:

- **A new vertical can be added without touching the shell.** Drop a `:vertical:foo` module that depends on `:lib:navigation-api`, register `AppRoute.Foo` and a `NavigationIntent.OpenFoo`, register `verticalDestination(AppRoute.Foo) { ... }` in `AppNavHost`. The shell's existing logic handles it.
- **A vertical can refactor its internal navigation without coordinating with anyone.** Internal screens are private to the vertical's module. The shell can't see them. Other verticals can't see them.
- **Offline use is indistinguishable from online use except for the visible state of `pending_operations`.** Send Money, Payment, Trading, Contacts all work offline. The user sees rows transition Pending → Confirmed when the network comes back.
- **The OTA channel can ship a screen update without an app release.** A signed `.bundle` lands in `filesDir/bundles/`, the verifier accepts it, the next cold start of the RN context renders the new code. A bundle signed with the wrong key never renders.
- **Test feedback is fast.** `./gradlew test` returns in under two minutes on a warm cache. ~27 Compose UI tests run on plain JVM (no emulator, no Robolectric chrome). Every architecturally-significant ViewModel and use case is unit-tested.
- **CI is non-negotiable.** Every PR runs `./gradlew test :app:assembleDebug` plus the bundle-signature verification job. A failing test blocks merge. A signed bundle that doesn't match the committed public key blocks merge.
- **Cold start hits the target.** Baseline Profile + App Startup deferred initialization keeps cold start under 600ms on a Pixel 6 emulator running API 34.

If any of these stop being true, that's a signal the architecture has drifted — not a signal to add a workaround.
