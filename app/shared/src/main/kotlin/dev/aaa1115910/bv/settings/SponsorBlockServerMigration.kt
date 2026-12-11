package dev.aaa1115910.bv.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey

internal object SponsorBlockServerMigration : DataMigration<Preferences> {
    private val serverKeys = listOf(
        stringPreferencesKey("sponsor_block_api_server"),
        stringPreferencesKey("mobile_sponsor_block_api_server")
    )
    private val retiredServer = Regex("""(?:https?://)?(?:www\.)?bsbsb\.top/*""", RegexOption.IGNORE_CASE)

    private fun usesOldDefault(value: String?): Boolean =
        value != null && (value.isBlank() || retiredServer.matches(value.trim()))

    override suspend fun shouldMigrate(currentData: Preferences) =
        serverKeys.any { usesOldDefault(currentData[it]) }

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply {
            for (key in serverKeys) {
                if (usesOldDefault(this[key])) remove(key)
            }
        }

    override suspend fun cleanUp() = Unit
}
