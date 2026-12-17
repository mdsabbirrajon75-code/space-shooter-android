# SpaceShooterAndroid — Architecture, Verification & Build Guide

## 1. Feature & Architecture Matrix

| Subsystem | Kotlin / Compose Implementation | Status | Verification |
|---|---|---|---|
| Touch Movement | `TouchControlController` + Compose `pointerInput` drag tracking | Complete | `GameSystemsUnitTest` |
| Automatic Firing | `AutoFireController` + `WeaponConfiguration` (4 tiers, spread, rail, seekers, drones) | Complete | `GameSystemsUnitTest` |
| Enemy System | `EnemyCombatController` (7 categories, 8 behavior states, asteroid hazards) | Complete | `GameSystemsUnitTest` |
| Boss Encounters | `BossEncounterController` (4 multi-phase bosses, 3 phases, defeat sequence) | Complete | `GameSystemsUnitTest` |
| Power-Up System | `PowerUpManager` + `PowerUpCatalog` (18 distinct modular power-ups) | Complete | `GameSystemsUnitTest` |
| Combat & Damage | `DamageResolver`, `HealthComponent`, `ShieldComponent`, `CombatEventManager` | Complete | `GameSystemsUnitTest` |
| Level Progression | `LevelCatalog` (6 crafted sectors + endless escalation) | Complete | `GameSystemsUnitTest` |
| Persistence | Room (`SpaceShooterDatabase`, `ProgressionRepository`) + DataStore (`SettingsRepository`) | Complete | `ExampleRobolectricTest` |
| Audio System | `GameAudioManager` (procedural `SoundPool` SFX + `AudioTrack` music loop) | Complete | Build & Lifecycle |
| Menus, HUD & Landscape | `SpaceShooterApp`, `SpaceGameplayCanvas`, `MainMenuScreen`, `GameplayHudOverlay`, `OverlayMenus`, `HangarAndProgressionScreens` | Complete | `ExampleRobolectricTest` |
| Vector Logo | `docs/logo_space_shooter.svg` & `app/src/main/assets/logo_space_shooter.svg` | Complete | SVG XML verified |

## 2. Build & Test Instructions

- **Run JVM & Robolectric Tests:** `./gradlew :app:testDebugUnitTest`
- **Build Debug APK:** `./gradlew :app:assembleDebug`
- **Build Release APK:** `./gradlew :app:assembleRelease`
- **CI Workflow:** `.github/workflows/android.yml` builds, tests, lints, and uploads the APK artifact automatically.

## 3. Known Limitations

- Physical device touch-feel and audio latency should be validated on target hardware because the cloud build container has no live ADB/emulator audio sink.
- Instrumented `androidTest` suites are intentionally replaced with local Robolectric + Compose UI tests (`ExampleRobolectricTest`) for deterministic CI execution.
