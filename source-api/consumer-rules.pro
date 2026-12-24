# Extensions load the host API by name from their own class loader, so R8 must keep these classes and their members.
# The private ones too: some extensions set the field behind HttpSource.headers by reflection, and J2K, which never
# renames anything, let them.
-keep class eu.kanade.tachiyomi.AppInfo { *; }
-keep class eu.kanade.tachiyomi.source.** { *; }
-keep class eu.kanade.tachiyomi.network.** { *; }
-keep class eu.kanade.tachiyomi.util.** { *; }
-keep,allowoptimization class app.cash.quickjs.** { public protected *; }
