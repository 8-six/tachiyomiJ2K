package eu.kanade.tachiyomi.extension.shizuku;

interface IShellInterface {
    void install(in AssetFileDescriptor apk, in IntentSender intentSender, String installerPackageName) = 1;

    void destroy() = 16777114;
}
