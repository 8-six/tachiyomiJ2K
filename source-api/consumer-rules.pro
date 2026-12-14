# Extensions load the host API by name from their own class loader, so R8 must keep these classes
# and their member names.
-keep class eu.kanade.tachiyomi.AppInfo { public protected *; }
-keep class eu.kanade.tachiyomi.source.** { public protected *; }
-keep class eu.kanade.tachiyomi.network.** { public protected *; }
-keep class eu.kanade.tachiyomi.util.** { public protected *; }
-keep,allowoptimization class app.cash.quickjs.** { public protected *; }
