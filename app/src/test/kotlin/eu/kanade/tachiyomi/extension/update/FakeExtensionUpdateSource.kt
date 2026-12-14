package eu.kanade.tachiyomi.extension.update

class FakeExtensionUpdateSource(
    private val input: ExtensionUpdateInput,
) : ExtensionUpdateSource {
    override suspend fun load(): ExtensionUpdateInput = input
}
