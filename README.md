# Space Shooter

<div align="center">
  <img src="docs/logo_space_shooter.svg" alt="Space Shooter logo" width="180" />
  <h3>A portrait-mode sci-fi arcade shooter with 3D enemies for Android</h3>
  <p>Built with Kotlin and Jetpack Compose. Open source, community-driven, and actively evolving.</p>
  <p>
    <a href="https://github.com/mdsabbirrajon75-code/space-shooter-android/actions/workflows/android.yml"><img src="https://github.com/mdsabbirrajon75-code/space-shooter-android/actions/workflows/android.yml/badge.svg" alt="Android CI" /></a>
    <img src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" alt="Android" />
    <img src="https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" />
  </p>
</div>

---

## Overview

Space Shooter is a portrait-mode sci-fi arcade game for Android, combining a 2D gameplay world with hardware-accelerated 3D enemy spacecraft. Pilot your ship with touch controls, fight enemy waves, collect upgrades, and take on multi-phase bosses. The project is written in Kotlin and uses Jetpack Compose for its interface and game rendering.

> This project is a work in progress. Features, balance, and compatibility may change as development continues.

## Features

- Touch-based ship movement with automatic firing.
- Multiple enemy categories and combat behaviours.
- 3D enemy spacecraft rendered with OpenGL ES and bundled GLB models.
- Procedural wave generation and adaptive difficulty.
- Multi-phase boss encounters.
- Modular power-ups, weapons, shields, and progression.
- Sector-based missions with escalating difficulty.
- Persistent player progression and settings using Room and DataStore.
- Procedural sound effects and game audio.
- Portrait, immersive gameplay interface.

See [Testing & Architecture](docs/TESTING_AND_ARCHITECTURE.md) for the current subsystem overview and verification notes.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Platform:** Android (minimum SDK 24; target SDK 36)
- **Local data:** Room and DataStore
- **Asynchronous work:** Kotlin Coroutines
- **Tests:** JUnit, Robolectric, Compose UI testing
- **Automation:** GitHub Actions + Gradle

## Get the Source

```bash
git clone https://github.com/mdsabbirrajon75-code/space-shooter-android.git
cd space-shooter-android
```

Open the folder in Android Studio. Use JDK 17 and the Android SDK platform required by the project.

## Build in the Cloud (recommended)

You do **not** need to compile this project on your own computer. GitHub Actions builds and tests it on a hosted cloud runner.

1. Open the [Actions tab](https://github.com/mdsabbirrajon75-code/space-shooter-android/actions).
2. Select the latest successful **Android CI** run.
3. Scroll to **Artifacts**.
4. Download `SpaceShooterAndroid-debug-apk`.
5. Install the APK on a compatible Android device for testing.

The workflow runs on pushes to `main` or `master`, pull requests targeting those branches, and manual dispatches. Build artifacts are retained for 14 days.

### Build Locally (optional)

Local Android builds require a configured JDK and Android SDK and can use substantial memory. If your computer has limited RAM, use the cloud workflow above instead.

On macOS/Linux:

```bash
chmod +x gradlew
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

On Windows, run the equivalent Gradle tasks from Android Studio or a configured terminal.

## Configuration & Secrets

- Never commit API keys, signing keys, passwords, or private configuration files.
- The real `.env` file is ignored by Git. `.env.example` is a safe template only.
- If you add a service that requires credentials, configure them as GitHub Actions repository secrets and document the required secret names without publishing their values.
- Release APKs are signed in GitHub Actions using the repository's encrypted signing secrets. Never commit or share the upload keystore or its passwords.

## Contributing

Contributions, bug reports, and suggestions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. For bugs, use the GitHub issue tracker and include device/Android version details when relevant.

## Project Notes

- [Testing & Architecture](docs/TESTING_AND_ARCHITECTURE.md)
- [Issue Tracker](https://github.com/mdsabbirrajon75-code/space-shooter-android/issues)
- [Discussions](https://github.com/mdsabbirrajon75-code/space-shooter-android/discussions)

## License

This project is licensed under the [MIT License](LICENSE).

---

<div align="center">
  <sub>Built as an ongoing learning and game-development project. Contributions and constructive feedback are welcome.</sub>
</div>

