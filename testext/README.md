# Test extensions (debug builds only)

APKs placed in `testext/assets/testext/` are bundled into **debug** builds when Gradle is run with
`-PbundleTestExtensions`. On first launch the debug-only `TestExtensionProvider` installs them as private
extensions, trusts them, and adds the Keiyoushi repo to the extension stores.

```bash
mkdir -p testext/assets/testext
curl -L -o testext/assets/testext/mangadex.apk \
  https://github.com/keiyoushi/extensions/releases/download/755aba3-0/tachiyomi-all.mangadex-v1.6.7.apk
./gradlew :app:assembleDevDebug -PbundleTestExtensions --build-cache
```

The APKs are git-ignored; do not commit them.
