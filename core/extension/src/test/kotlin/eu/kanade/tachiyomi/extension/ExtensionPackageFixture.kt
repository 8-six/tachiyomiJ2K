package eu.kanade.tachiyomi.extension

// The package of the stand-in source classes: relative class names in the manifest resolve against it.
const val TEST_PACKAGE = "eu.kanade.tachiyomi.extension"

fun extensionPackage(
    pkgName: String = TEST_PACKAGE,
    versionName: String? = "1.6.1",
    versionCode: Long = 1,
    signers: List<String> = listOf("aa"),
    metadata: ExtensionMetadata = extensionMetadata(),
): ExtensionPackage =
    ExtensionPackage(
        pkgName = pkgName,
        name = "Test",
        versionName = versionName,
        versionCode = versionCode,
        sourceDir = "/data/app/test.apk",
        signers = signers,
        signerHistory = signers,
        metadata = metadata,
        isShared = true,
    )

fun extensionMetadata(
    sourceClasses: String? = ".TestExtensionSources\$Catalogue",
    isNsfw: Boolean = false,
): ExtensionMetadata =
    ExtensionMetadata(
        sourceClasses = sourceClasses,
        factoryClass = null,
        isNsfw = isNsfw,
        displayName = null,
        hasContentWarning = false,
        declaredLibVersion = null,
        migratorClass = null,
    )
