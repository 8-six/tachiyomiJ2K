package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.feature.settings.SettingsSection
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Saves a section by name, because saved state writes a plain enum as its ordinal, which breaks when a section is
 * removed. The name of a removed section opens the main settings page.
 */
internal object SettingsSectionSerializer : KSerializer<SettingsSection> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor(serialName = "SettingsSection", kind = PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: SettingsSection,
    ) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): SettingsSection {
        val name = decoder.decodeString()

        return SettingsSection.entries.find { section -> section.name == name } ?: SettingsSection.MAIN
    }
}
