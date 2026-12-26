package eu.kanade.tachiyomi.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope

// Synthetic series that e2e/qa/fixtures.py writes and generate-profile.sh pushes.
private const val MANGA = "Blue Harbor"
private const val NOVEL = "The Lantern Road"
private val ADDED = listOf(MANGA, "Iron Garden", "Paper Kites", NOVEL)

private const val FIXTURES = "/data/local/tmp/tachi-fixtures"
private const val APP_DATA = "/data/data/$TARGET_PACKAGE"
private const val MAX_BACKS = 3
private const val ANY_CHAPTER = "(Chapter|Volume|Part) \\d+.*"
private const val READ_OR_CONTINUE = "Start reading|Continue.*|Read chapter.*|Read again"

private const val BROWSE = "Browse"
private const val RECENTS = "Recents"
private const val LOCAL_SOURCE = "Local source"
private const val LIBRARY = "Library"
private const val TRACKING = "Tracking"
private const val OVERFLOW = "More options"

private fun MacrobenchmarkScope.startReading() {
    // The floating button is not always in the accessibility tree; a chapter row opens the reader as well.
    if (!tapIfShown(matching(READ_OR_CONTINUE))) tap(matching(ANY_CHAPTER))
}

private fun MacrobenchmarkScope.openHome() {
    restart()

    // A restored screen, such as the download queue, has no bottom bar.
    repeat(MAX_BACKS) {
        if (!appears(desc(BROWSE))) back()
    }
}

private fun MacrobenchmarkScope.openLibrary() {
    openHome()
    // The app may start on Recents, and a second tap on Library opens its filters, so go through Browse.
    tap(desc(BROWSE))
    tap(desc(LIBRARY))
}

/** Copies the fixtures into the app's local folder and adds a few of them to the library, once. */
internal fun MacrobenchmarkScope.seedLibrary() {
    device.executeShellCommand("pm grant $TARGET_PACKAGE android.permission.POST_NOTIFICATIONS")
    // The system's own full screen hint would cover the first page a reader opens.
    device.executeShellCommand("settings put secure immersive_mode_confirmations confirmed")
    copyFixtures()
    openLibrary()

    if (showsTitle(MANGA)) return

    openHome()
    tap(desc(BROWSE))
    tap(text(LOCAL_SOURCE))
    ADDED.forEach { title ->
        tapTitle(title)
        tapIfShown(text("Add to library"))
        back()
    }
}

private fun MacrobenchmarkScope.copyFixtures() {
    check(device.executeShellCommand("id -u").trim() == "0") { "Seeding the library needs adb root" }
    // The internal folder needs no FUSE mount, and its owner and label exist from install.
    val owner = device.executeShellCommand("stat -c %u $APP_DATA").trim()
    val label = device.executeShellCommand("stat -c %C $APP_DATA").trim()

    device.executeShellCommand("mkdir -p $APP_DATA/files/local")
    device.executeShellCommand("cp -r $FIXTURES/. $APP_DATA/files/local")
    device.executeShellCommand("chown -R $owner:$owner $APP_DATA/files")
    device.executeShellCommand("chcon -R $label $APP_DATA/files")

    val seeded = device.executeShellCommand("ls -ln $APP_DATA/files/local")

    check(seeded.contains(MANGA)) { "The fixtures did not reach the app's folder: $seeded" }
}

internal fun MacrobenchmarkScope.switchTabs() {
    openHome()
    tap(desc(RECENTS))
    tapIfShown(text("History"))
    tapIfShown(text("Updates"))
    tap(desc(BROWSE))
    tap(desc(LIBRARY))
    // A second tap on the selected Recents tab opens the download queue.
    tap(desc(RECENTS))
    tap(desc(RECENTS))
    scrollDownAndUp(times = 1)
    back()
}

internal fun MacrobenchmarkScope.browseLibrary() {
    openLibrary()
    scrollDownAndUp()
    tap(desc("Filter"))
    scrollDownAndUp(times = 1)

    if (tapIfShown(text("Display options"))) {
        scrollDownAndUp(times = 1)
        back()
    }
}

internal fun MacrobenchmarkScope.readManga() {
    openLibrary()
    tapTitle(MANGA)
    scrollDownAndUp()
    startReading()
    turnPages()

    // Last, since closing what the button opens may leave the page as well.
    openLibrary()
    tapTitle(MANGA)
    tapIfShown(text(TRACKING))
}

internal fun MacrobenchmarkScope.readNovel() {
    openLibrary()
    tap(desc("Novels"))
    tapTitle(NOVEL)
    startReading()
    scrollDownAndUp(times = 3)
    turnPages(times = 1)
}

internal fun MacrobenchmarkScope.browseSources() {
    openHome()
    tap(desc(BROWSE))
    tap(text(LOCAL_SOURCE))
    scrollDownAndUp()
    back()

    if (tapIfShown(text("Search sources…"))) {
        device.executeShellCommand("input text harbor")
        device.pressEnter()
        device.waitForIdle()
        back()
    }

    openHome()
    tap(desc(BROWSE))
    tap(text("Extensions"))
    scrollDownAndUp(times = 1)
    tapIfShown(text("Repositories"))
    tapIfShown(text("Migration"))
}

private val SETTINGS_SECTIONS =
    listOf("Appearance", LIBRARY, "Reading", "Sources", "Downloads", TRACKING, "Backup", "Storage", "Advanced")

internal fun MacrobenchmarkScope.visitSettings() {
    listOf("Statistics", "About").forEach { entry ->
        openLibrary()
        tap(desc(OVERFLOW))
        tap(text(entry))
        scrollDownAndUp(times = 1)
    }

    SETTINGS_SECTIONS.forEach { section ->
        openLibrary()
        tap(desc(OVERFLOW))
        tap(text("Settings"))

        // The later sections sit below the first screen.
        if (!appears(text(section))) scrollDownAndUp(times = 1, andBack = false)
        tap(text(section))
        scrollDownAndUp()
    }
}
