# SuperApp Demo — Android Architecture Reference

> A reference implementation showing how I'd structure a real production-grade Android super-app: hybrid Compose + React Native, offline-first, OTA-updatable, security-aware, and built phase by phase from spec to code.

[![CI](https://github.com/alxarguello/portfolio-superapp/actions/workflows/ci.yml/badge.svg)](https://github.com/alxarguello/portfolio-superapp/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin)
![AGP](https://img.shields.io/badge/AGP-8.5.0-3DDC84?logo=android)
![Compose](https://img.shields.io/badge/Compose-BOM%202024.05-4285F4)
![Min SDK](https://img.shields.io/badge/minSdk-26-success)
![License](https://img.shields.io/badge/license-MIT-blue)

---

## TL;DR

- **Five product verticals** — Send Money, Payment, Shop, Contacts, Trading — wired into a single shell with a Settings vertical for runtime configuration.
- **Hybrid UI**: Jetpack Compose for the shell + every security-gated screen; React Native bundles for the high-velocity product screens that need OTA updates.
- **Offline-first** with Room as the single source of truth, `Flow`-driven UI, and WorkManager for deferred sync.
- **OTA bundle pipeline** with RSA signature verification — the public key lives in the native binary, the bundles are signed and verified before they render.
- **Specification-first**: every line of code is traceable back to a numbered phase in `EXECUTION_PLAN.md` and an architectural decision in `ARCHITECTURE.md`.
- **Kotlin 2.0 / K2 + KSP2** end-to-end, with multi-module Gradle Kotlin DSL and convention plugins so feature modules carry zero build boilerplate.

---

## Why I built this

Most public Android demos solve the easy parts. They show navigation, they show a few screens, they show a Compose theme. They don't show the parts of mobile architecture that are actually hard: **how do you ship UI at the speed of marketing without a store release? how do you keep a 15-module codebase from collapsing into a single fragile blob? how do you stay offline-first when half your team thinks "offline-first" means a retry button? how do you sign and trust code that lands on the device after install?**

I built this to answer those questions in a single place — with running code, ADRs that explain the trade-offs, and a build plan that goes from empty repo to a working APK in measurable phases. It's the architecture I would set up on day one of a new mobile platform team.

---

## The architecture decisions worth zooming in on

Each of these has a longer write-up in [`ARCHITECTURE.md`](./ARCHITECTURE.md). Here I'm giving you the *why* in one paragraph each, in my own words.

### 1. I split the UI between Compose and React Native, on purpose

The shell, the settings, and every security-gated screen (auth, biometric prompts, payment confirmations) are native Compose. The high-velocity product screens — the ones marketing wants to A/B test next Thursday — are React Native bundles loaded from a signed `.bundle` file. I chose this split because it gets me both things at once: native gestures and security where they matter, and OTA-updatable UI where shipping speed matters. Flutter can't do OTA (it's AOT-compiled). Pure RN can't give me the native security primitives I need on the auth path. Hybrid is the only honest answer when you actually need both. See [OTA Bundle Pipeline](./ARCHITECTURE.md#7-ota-bundle-pipeline).

### 2. The shell knows six destinations. The verticals don't leak.

The shell's `NavHost` knows exactly six `AppRoute` sealed objects — five verticals and Settings. It can't see, link to, or assert anything about a vertical's internal screens. Each vertical owns its own private `NavHost`. Cross-vertical communication happens through a typed `NavigationIntent` (e.g. *"open the Send Money flow with this email pre-filled"*) — never through screen names. I drew this boundary because it's the only way a multi-team monorepo stays sane: every vertical can refactor its internal navigation without coordinating with anybody, and the shell stays small forever. See [Hybrid Navigation](./ARCHITECTURE.md#5-hybrid-navigation).

<p align="center">
  <img src="./docs/diagrams/nav-handoff.svg" alt="Hybrid navigation: shell knows 6 AppRoute objects, verticals own private NavHosts, cross-vertical via NavigationIntent" width="780">
  <br>
  <sub>Source: <a href="./docs/diagrams/nav-handoff.excalidraw">nav-handoff.excalidraw</a> — open in <a href="https://excalidraw.com">excalidraw.com</a> to edit</sub>
</p>

### 3. Offline-first means Room is the source of truth, not a cache

UI observes Room via `Flow`. Network writes land in Room. The user pressing "Send" produces a row in a local `pending_operations` table — that row is what the UI renders, with state transitions (Pending → Confirmed) driven by the sync worker. I picked this shape because the alternative — UI observes the network, with Room as a fallback cache — gives you broken-looking screens whenever a tunnel drops. With Room as the source of truth, dropping a tunnel just means the next state transition shows up later. The user can keep tapping. See [Data Layer](./ARCHITECTURE.md#8-data-layer--room--datastore).

### 4. The OTA bundle pipeline is small, signed, and trustworthy

Every RN bundle is signed with RSA at build time (`scripts/sign-bundles.sh`). The public key lives embedded in the native binary — not in a config file, not on the bundle server. At runtime the `BundleLoader` resolves the bundle for a vertical (asset-shipped first, OTA-staged if a newer signed version is available), runs `SignatureVerifier`, and only hands a verified bundle to React Native. A bundle that fails verification falls back to the APK-shipped one. I designed it this way because OTA is a trust boundary, not a convenience — anyone who can drop a file on the bundle server is one signature check away from running arbitrary code in the user's app. The signature check is non-negotiable. See [OTA Bundle Pipeline](./ARCHITECTURE.md#7-ota-bundle-pipeline) and [`keystore/README.md`](./keystore/README.md).

<p align="center">
  <img src="./docs/diagrams/ota-pipeline.svg" alt="OTA bundle pipeline: bundle.js + RSA private key → bundle.sig → BundleLoader → SignatureVerifier → ReactRootView, with fallback path on rejection" width="900">
  <br>
  <sub>Source: <a href="./docs/diagrams/ota-pipeline.excalidraw">ota-pipeline.excalidraw</a> — open in <a href="https://excalidraw.com">excalidraw.com</a> to edit</sub>
</p>

### 5. Hilt with explicit component scopes, not "just inject everything Singleton"

I use `@Singleton` only for genuinely process-wide infrastructure (the database, the network client, the bundle loader). Use cases are `@ViewModelScoped` so they're cleared when the vertical's `NavBackStackEntry` is popped — not when the Activity is. Repositories that hold per-flow state (like `CartRepository` for the in-flight shopping cart) live at `@ViewModelScoped`. I draw the line carefully because every `@Singleton` is a potential leak across users, across logins, across reconfigs — and most things people make singletons don't actually need to be. See [Dependency Injection](./ARCHITECTURE.md#11-dependency-injection--hilt).

### 6. Networking is Ktor with `MockEngine` for tests

Ktor with the CIO engine is the production HTTP client. The `HttpTransport` interface in `:lib:network-api` is the seam — swapping the engine (Cronet, OkHttp, native iOS via KMP) is one new implementation, not a refactor. Unit tests use Ktor's in-process `MockEngine` which means **no socket, no Robolectric, no `androidTest/`** — just a JVM unit test that exercises the real serialization path. A Cronet/JNI/HTTP-3 portability story is a tempting flex, but I moved it to a separate dedicated project because for this demo it would have meant maintaining a C++17 NDK module no one was asking for. The Ktor interface keeps the option open. See [Networking](./ARCHITECTURE.md#9-networking--ktor).

### 7. Compose performance is a discipline, not a vibe

`StateFlow<UiState>` for state, `SharedFlow<Event>` for one-shots. Always `collectAsStateWithLifecycle()` — never raw `collectAsState()` — so collection stops when the lifecycle drops below `STARTED`. Every UI state class is annotated `@Stable` so Compose's smart recomposition can actually do its job. `LazyColumn` items always have stable keys (`key = { it.id }`) so a list mutation doesn't shred the row identity Compose uses to skip work. The Trading vertical specifically demonstrates backpressure: native ticker `Flow` uses `conflate()` + `sample(5_000)` so a 60Hz price stream doesn't melt the UI; the RN bridge batches ticks before crossing into JS. See [UI Layer](./ARCHITECTURE.md#6-ui-layer).

### 8. The build is multi-module from day one — and every module could be a published library tomorrow

Fifteen modules, organized into `:app`, `:vertical:*`, and `:lib:*-api` / `:lib:*-impl` pairs. The `-api` modules are pure Kotlin — interfaces and data classes only, no Android SDK. The `-impl` modules carry the Android-specific implementations. Convention plugins in `build-logic/` mean a new feature module's `build.gradle.kts` is six lines, not sixty. I made the early investment in module boundaries because they're the cheapest discipline you can put in place: once the boundaries exist, no shortcut commit can quietly violate them; if you add them after the fact, every refactor is a political negotiation. See [Module Structure](./ARCHITECTURE.md#4-module-structure).

The seam I drew here is intentionally the same shape I'd use to publish each module externally. `:lib:storage-api` is pure Kotlin, has its own `.api` baseline (via `kotlinx-binary-compatibility-validator`), and depends only on the standard library — it could lift into its own repo and ship as `com.demo.platform:storage-api:1.0.0` on Maven Central tomorrow with zero architectural change. The same applies to every vertical: `:vertical:sendmoney` depends only on `-api` modules and the cross-vertical seams, never on another vertical's internals. A multi-team future where the auth team owns `:lib:auth-api`/`:lib:auth-impl`, the storage team owns its own pair, and the SendMoney team ships on its own release train — that's the *same* architecture as today; only the wiring changes (`project(":lib:storage-api")` becomes a Maven coordinate). I designed it that way because the worst time to discover your modules can't be externalized is when you already need them to be.

<p align="center">
  <img src="./docs/diagrams/module-graph.svg" alt="Module dependency pattern: :app → one representative :vertical:* and one :lib:*-impl, vertical fans out to four shared :lib:* modules, -impl depends on matching -api" width="980">
  <br>
  <sub>Source: <a href="./docs/diagrams/module-graph.excalidraw">module-graph.excalidraw</a> — open in <a href="https://excalidraw.com">excalidraw.com</a> to edit · simplified to show the architectural pattern, not every edge</sub>
</p>

---

## Trade-offs and non-goals

The maturity signal of any portfolio piece is the list of things you chose not to do. Here's mine.

- **No real backend.** All HTTP traffic uses Ktor's `MockEngine`. Backend correctness is not what this repo demonstrates; the seam is what it demonstrates. Swap to a real engine = one binding change.
- **No biometric prompt path implemented end-to-end.** The architecture documents where it goes (`Priority.CRITICAL` operations, native-Compose only, never inside RN). I left the implementation out because biometrics need real-device testing to be credible — emulator tests give false confidence. The `BiometricPrompt` integration is documented but unbuilt.
- **OTA signing ships as PKCS#1 v1.5, not RSA-PSS.** ARCHITECTURE.md names PSS as the target; `scripts/sign-bundles.sh` and `SignatureVerifier.kt` ship v1.5 because it's what `openssl dgst -sha256 -sign` produces by default. Upgrading is a one-line change in two places, called out in [`keystore/README.md`](./keystore/README.md). I'd take this further on a real product.
- **No play-store release pipeline.** No `:app:bundle`, no Play Console, no signing config beyond debug. This is a portfolio demo, not a release train.
- **No JNI / Cronet / HTTP-3 in this repo.** I considered demonstrating C++17 / NDK interop via a Cronet bridge — and it would have looked impressive — but it would have added 2,000+ lines of C++ for a single bullet point. I moved that demo to a separate project where it's the focus, not a sidebar.
- **Demo signing keys only.** The keystore directory ships a public key + base64 reference. The private key is gitignored and regenerated locally via `scripts/generate-demo-key.sh`. In production the private key lives in CI secrets / KMS — never on a developer machine.
- **Phase 14 (perf instrumentation) and Phase 15 (demo scenario verification) are spec'd but not yet executed.** See [`EXECUTION_PLAN.md`](./EXECUTION_PLAN.md) for the explicit gates.

---

## Tech stack

| Layer | Choice | Version | One-line *why-this-not-that* |
|---|---|---|---|
| Language | Kotlin | 2.0.0 (K2) | Standard for Android; K2 compiler is stable |
| Build | Gradle Kotlin DSL + AGP | 8.7 + 8.5.0 | Type-safe, IDE-aware; convention plugins eliminate per-module boilerplate |
| DI | Hilt + KSP | 2.51 + 2.0.0-1.0.21 | Compile-time-safe DI; KSP is 2× faster than KAPT on incremental builds |
| UI (native) | Jetpack Compose | BOM 2024.05.00 | Declarative, semantics-testable; no `findViewById` |
| UI (OTA) | React Native + Hermes | 0.74.0 | Bundles update without a store release; Hermes starts faster than JSC |
| Navigation | Navigation Compose + custom `AppRoute` / `NavigationIntent` | 2.7.7 | Sealed-class routes catch typos at compile time |
| State | `StateFlow` + `SharedFlow` | coroutines 1.8.0 | Coroutine-native; `LiveData` is lifecycle-aware but not Flow-composable |
| Networking | Ktor + `MockEngine` | 2.3.12 | Multiplatform-ready; `MockEngine` lets unit tests run on plain JVM |
| Storage | Room + Paging 3 + DataStore (Proto) | 2.6.1 / 3.3.0 / 1.1.1 | Type-safe DAOs, Flow-native, transactional preferences |
| Background | WorkManager (`CoroutineWorker`) | 2.9.0 | Respects Doze and battery constraints; coroutine-native |
| Security | Keystore + EncryptedSharedPreferences + RSA bundle signing | 1.1.0 | Hardware-backed keys; OS-level cert pinning via `network_security_config.xml` |
| Test | JUnit 5 + MockK + Turbine + Compose UI Test (Robolectric) | 5.10.2 / 1.13.10 / 1.1.0 | Fast JVM tests; Compose tests run without an emulator |

---

## Repo layout

```
superapp-demo/
├── app/                  # Compose shell, MainActivity, Hilt @HiltAndroidApp graph, AppNavHost
├── build-logic/          # Convention plugins (android-application, android-feature, android-library, kotlin-library)
├── benchmark/            # Macrobenchmark module — startup + scroll perf measurements
├── gradle/               # Version catalog (libs.versions.toml) + wrapper
├── keystore/             # Demo RSA keypair (private key gitignored); see keystore/README.md
├── lib/
│   ├── auth-api / -impl          # AuthManager interface + Keystore-backed implementation
│   ├── feature-flags             # FeatureFlag interface + StubFeatureFlag
│   ├── navigation-api / -impl    # AppRoute, NavigationIntent, Navigator
│   ├── network-api / -impl       # HttpTransport seam + Ktor implementation
│   ├── observability             # Crash + analytics surface
│   ├── rn-bridge                 # ReactNativeScreen, BundleLoader, SignatureVerifier, NetworkRequestBridge
│   └── storage-api / -impl       # Room database, DAOs, AppDataStore
├── rn-bundles/           # TypeScript sources for the OTA-shipped vertical screens (sendmoney, payment, shop, trading)
├── scripts/              # generate-demo-key.sh, sign-bundles.sh, build-bundles.sh, publish-to-portfolio.sh
├── test-shared/          # FakeAppDataStore, FakeNetworkClient, FakeAuthManager, TestDispatcherRule
├── vertical/             # The five product verticals + Settings — each is a feature module
│   ├── contacts/
│   ├── payment/
│   ├── sendmoney/
│   ├── settings/
│   ├── shop/
│   └── trading/
├── ARCHITECTURE.md       # Full technical spec (3,168 lines): tech stack, ADRs, security, demo scenarios
├── EXECUTION_PLAN.md     # 15-phase build playbook with completion gates per phase
└── CLAUDE.md             # Working-with-this-repo guide (also useful as a contributor primer)
```

---

## Build & run

You'll need:

- **JDK 17** (Android Gradle Plugin 8.5 requirement)
- **Android SDK 35** (compileSdk) and **NDK r26b** if you build natively
- **Node 20+** if you want to rebuild the RN bundles

```bash
# Build the debug APK
./gradlew :app:assembleDebug

# Run all unit tests (~27 Compose UI tests + ViewModel/UseCase suite, all on the JVM)
./gradlew test

# Single-module test
./gradlew :vertical:sendmoney:test

# Lint + static analysis
./gradlew lint detekt ktlintCheck

# Regenerate the demo signing keypair (gitignored private key + committed public key)
./scripts/generate-demo-key.sh

# Sign all RN bundles in app/src/main/assets/bundles/
./scripts/sign-bundles.sh

# Build RN bundles from TypeScript sources
npm install --workspaces
npm run bundle --workspace=rn-bundles/sendmoney
```

CI runs `./gradlew test :app:assembleDebug` on every PR plus a signature-verification job that asserts every committed `.bundle.sig` matches `keystore/demo-public.pem`. See [`.github/workflows/ci.yml`](./.github/workflows/ci.yml).

### Releases

Each tagged release attaches a sideload-installable APK to the GitHub Releases page on this repo. Grab the latest [`superapp-demo-vX.Y.Z-debug.apk`](https://github.com/alxarguello/portfolio-superapp/releases/latest) and:

```bash
adb install superapp-demo-vX.Y.Z-debug.apk
```

I sign these with the AGP debug keystore on purpose — the goal is *let people install and poke at it*, not *Play Store distribution*. The release pipeline itself runs in [`.github/workflows/release.yml`](./.github/workflows/release.yml): a tag push of the form `v*.*.*` triggers the workflow, which re-runs the unit-test suite as a gate, builds `:app:assembleDebug`, and attaches the APK to the auto-created Release. Build provenance is the workflow run linked from each release body — every APK can be traced back to the exact commit and the build log that produced it.

The matching tag also exists on the develop repo ([`alxarguello/superapp-demo`](https://github.com/alxarguello/superapp-demo)) so you can correlate "this public release" with "this dev-side commit". Both tags are pushed atomically by [`scripts/publish-to-portfolio.sh`](./scripts/publish-to-portfolio.sh).

---

## What I'm demonstrating

Each bullet links to the artifact that proves it:

- **Multi-module Gradle architecture with convention plugins** — `build-logic/` keeps every feature module's `build.gradle.kts` to single-digit lines.
- **Hybrid Compose + React Native runtime** with a real OTA bundle pipeline — see `lib/rn-bridge/` and `scripts/sign-bundles.sh`.
- **RSA-signed code distribution with the public key embedded in the native binary** — see `lib/rn-bridge/.../SignatureVerifier.kt` and `keystore/README.md`.
- **Two-layer navigation that keeps a 15-module codebase from coupling itself to death** — see `lib/navigation-api/.../AppRoute.kt` and the per-vertical `NavigationIntent` decoders.
- **Offline-first data flow** with Room as the single source of truth and `WorkManager` for deferred sync — see `lib/storage-impl/` and `app/.../SyncWorker.kt`.
- **Backpressure handling** for high-frequency event streams — see the Trading vertical's `TickSimulator` (`conflate()` + `sample(5_000)`) and the RN-side tick batching in `lib/rn-bridge/.../TickBridge.kt`.
- **Compose performance discipline** — `@Stable` UI states, `collectAsStateWithLifecycle`, `LazyColumn` stable keys, all enforced by the architecture rules in `CLAUDE.md`.
- **Robolectric-driven Compose UI tests** that run on plain JVM (no emulator) — see `vertical/sendmoney/src/test/.../EmailSendScreenTest.kt`, `vertical/contacts/src/test/.../ContactsListScreenTest.kt`, `vertical/shop/src/test/.../ShopFeatureFlagGateTest.kt`.
- **Feature-flag-gated verticals** — see `vertical/shop/.../ShopFeatureFlagGate.kt` and the runtime toggle in Settings.
- **Specification-first delivery** — every code path has a phase number in `EXECUTION_PLAN.md` and an ADR or section anchor in `ARCHITECTURE.md`.

---

## Where to read deeper

- [`ARCHITECTURE.md`](./ARCHITECTURE.md) — the full technical document. Tech stack with rejected alternatives per row, navigation model, data layer, security threat model, ADRs, demo scenarios. ~3,200 lines.
- [`EXECUTION_PLAN.md`](./EXECUTION_PLAN.md) — 15-phase build plan. Each phase has explicit deliverables and a completion gate. The phase-summary table at the bottom is the one-page version.
- [`CLAUDE.md`](./CLAUDE.md) — the conventions a contributor (or an AI pair) needs to know to work in this repo without violating the architecture rules.
- [`keystore/README.md`](./keystore/README.md) — how the demo signing keypair works and what changes for production.

---

## License & author

MIT. © 2026 Alex Ramirez.

If you want to talk about any of this — what I'd change, what I'd extend, why I made a particular call — open an issue or reach me through the contact link on my profile.
