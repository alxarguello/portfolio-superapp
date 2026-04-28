# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a **specification-first Android SuperApp demo** — a reference implementation showcasing Mobile Architect patterns. The repo currently contains architecture documentation only (`ARCHITECTURE.md` and `EXECUTION_PLAN.md`); source code is to be scaffolded from these specs.

The app has 5 verticals: **SendMoney** (P2P transfer), **Payment** (merchant checkout), **Shop** (in-app commerce), **Contacts** (address book + payment history), **Trading** (stock ticker + order execution — backpressure demo).

## Key Architecture Documents

- **ARCHITECTURE.md** — Complete technical architecture (tech stack, module structure, navigation, data layer, security, testing, ADRs, demo scenarios). This is the source of truth for all technical decisions.
- **EXECUTION_PLAN.md** — 15-phase build order with dependency graph and completion gates. Phases must be built in order; each phase produces a working, testable state.

## Build System (When Scaffolded)

```bash
# Build
./gradlew build
./gradlew :app:assemble

# Test
./gradlew test                          # All unit tests
./gradlew :vertical:sendmoney:test      # Single module tests
./gradlew connectedAndroidTest          # Instrumented tests

# Lint & Quality
./gradlew lint
./gradlew detekt
./gradlew ktlint

# React Native bundles
npm run bundle --workspace=rn-bundles
npm run test --workspace=rn-bundles
npm run detox --workspace=rn-bundles
```

Gradle uses Kotlin DSL throughout with a version catalog at `gradle/libs.versions.toml`. Convention plugins live in `build-logic/` to eliminate per-module boilerplate.

## Architecture At A Glance

- **Pattern:** MVVM + Clean Architecture, Gradle multi-module (15+ modules)
- **Languages:** Kotlin 2.0.0 (K2), C++17 (Cronet bridge), TypeScript (RN bundles)
- **DI:** Hilt 2.51 with KSP. `@Singleton` for infra, `@ViewModelScoped` for use cases.
- **UI:** Jetpack Compose for shell/security-gated screens, React Native for high-velocity product screens (OTA-updatable)
- **Navigation:** Two-layer — shell NavHost has 6 `AppRoute` sealed objects (5 verticals + Settings); each vertical has its own private NavHost. Cross-vertical communication uses `NavigationIntent` (intent-based, not screen-name-based).
- **Data:** Offline-first. Room is single source of truth; UI observes Room via Flow; network writes into Room. DataStore (Proto) for preferences. All payloads AES-GCM encrypted.
- **Networking:** Cronet (embedded) for HTTP/3/QUIC via C++ JNI bridge. `X-Idempotency-Key` on all requests.
- **Background:** WorkManager with `CoroutineWorker` for deferred sync.
- **State:** `StateFlow<UiState>` for state, `SharedFlow<Event>` for one-shots. Always use `collectAsStateWithLifecycle()` (never raw `collectAsState()` or `collect {}`).

## Module Conventions

- `-api` modules: Interfaces and data classes only, pure Kotlin, no Android SDK
- `-impl` modules: Implementations with `@Inject` constructors, Android-specific
- `:vertical:*` modules: Feature modules (sendmoney, payment, shop, contacts, trading)
- `:lib:*` modules: Shared infrastructure (network, storage, auth, navigation, rn-bridge, observability, feature-flags)
- `:test-shared`: Fakes and test utilities (FakeAppDataStore, FakeNetworkClient, FakeAuthManager, FakeFeatureFlag, TestDispatcherRule)

## Testing

- **Unit:** JUnit 5 + MockK + Turbine (Flow testing)
- **Integration:** Room in-memory + Hilt Testing (`@HiltAndroidTest`, `@TestInstallIn`)
- **UI:** Compose UI Test (semantics-based, not Espresso)
- **E2E:** Detox for React Native screens
- **API surface:** kotlinx-binary-compatibility-validator

## Critical Constraints

- Shell knows only 6 `AppRoute` entry points (5 verticals + Settings) — never reference vertical-internal screens from outside the vertical
- Trading vertical demonstrates backpressure: `conflate()` + `sample()` on native Flows, TickBridge batching for RN
- Biometric gates are native Compose only, never in RN
- OTA bundles must be RSA-PSS signed; public key lives in the native binary
- Certificate pinning via `network_security_config.xml`
- Cold start target: <600ms on Pixel 4a equivalent
- Two independent release tracks: Store (shell + native) and OTA (RN bundles)

## Build Phase Order

Phases 0-2 are sequential (repo setup, API modules, test infra). Phases 3a-3d can parallelize (auth, network, storage, navigation impls). Phases 4-6 are sequential (shell, RN bridge, vertical scaffolds). Phases 7-10 + 8b can parallelize (individual verticals; 8b=Trading is the backpressure demo). Phases 11-15 are sequential (RN bundles, OTA, tests, perf, demo verification). See `EXECUTION_PLAN.md` for full details and completion gates.
