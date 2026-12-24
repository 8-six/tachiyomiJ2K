# Tachi

Tachi is a free and open source manga reader for Android 10 and later. It is a new build of the
Tachiyomi app with Jetpack Compose, Material 3 and a modular codebase.

The `next` branch holds the app; every push to it publishes the `tachi-nightly` prerelease. `master`
holds TachiyomiJ2K, the app it follows.

## Build

Requirements: JDK 21 and the Android SDK with platform 37.1.

```bash
./gradlew :app:assembleDebug     # debug APK
./gradlew quality unitTest       # static checks and JVM tests
```

Read [AGENTS.md](AGENTS.md) before you contribute. It has the checks, the modules, the rules and the
decisions. [HANDOFF.md](HANDOFF.md) says what is left to do.

## License

Apache License 2.0. See [LICENSE](LICENSE).
