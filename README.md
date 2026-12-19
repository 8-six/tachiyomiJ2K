# Tachi

Tachi is a free and open source manga reader for Android 10 and later. It is a new build of the
Tachiyomi app with Jetpack Compose, Material 3 and a modular codebase.

This branch (`next`) is an early bootstrap. It has a start screen and the build, test and release
tooling. Features arrive module by module.

## Build

Requirements: JDK 21 and the Android SDK with platform 37.1.

```bash
./gradlew :app:assembleDebug     # debug APK
./gradlew quality unitTest       # static checks and JVM tests
```

Read [AGENTS.md](AGENTS.md) before you contribute. It has the gate commands, the module map and the
invariants, and points to the rules, specs and plans in [docs/](docs/README.md).

## License

Apache License 2.0. See [LICENSE](LICENSE).
