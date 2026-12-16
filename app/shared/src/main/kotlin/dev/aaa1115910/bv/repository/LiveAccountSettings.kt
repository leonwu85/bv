package dev.aaa1115910.bv.repository

import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import de.schnettler.datastore.manager.PreferenceRequest
import dev.aaa1115910.biliapi.repositories.FanMedal
import androidx.datastore.preferences.core.booleanPreferencesKey
import dev.aaa1115910.biliapi.repositories.LiveAccount
import dev.aaa1115910.bv.BVApp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

fun UserRepository.liveAccount(): LiveAccount? =
    if (isLogin && uid > 0 && sessData.isNotBlank()) LiveAccount(uid, sessData, biliJct) else null

fun UserRepository.matches(account: LiveAccount): Boolean =
    isLogin && account.uid == uid && account.session == sessData && account.csrf == biliJct

fun liveWatchPreference(uid: Long) =
    PreferenceRequest(booleanPreferencesKey("live_watch_duration_$uid"), false)

internal fun Flow<Preferences>.liveWatchEnabled(
    uid: Long,
    hidesHistory: (Preferences) -> Boolean
): Flow<Boolean> {
    val key = liveWatchPreference(uid).key
    return map { prefs -> prefs[key] == true && !hidesHistory(prefs) }
        .catch { emit(false) }
        .distinctUntilChanged()
}

class LiveAccountSettings(uid: Long) {
    private val store = BVApp.dataStoreManager
    private val autoWearKey = booleanPreferencesKey("live_auto_wear_$uid")
    val autoWear = store.preferenceFlow.map { it[autoWearKey] == true }.distinctUntilChanged()
    suspend fun setAutoWear(enabled: Boolean) = store.editPreference(autoWearKey, enabled)
}

internal suspend fun autoWearMedal(
    anchor: Long,
    allowed: suspend () -> Boolean,
    lookup: suspend () -> FanMedal?,
    wear: suspend (Long) -> Unit
) {
    if (anchor <= 0 || !allowed()) return
    val medal = lookup() ?: return
    if (medal.owner == anchor && medal.id > 0 && !medal.wearing && allowed()) wear(medal.id)
}
