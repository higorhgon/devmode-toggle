package io.github.higorhgon.devmodetoggle

import android.content.ContentResolver
import android.content.SharedPreferences
import android.provider.Settings

/** Armazenamento chave → inteiro; existe para o [DevModeToggle] ser testável sem Android. */
interface IntStore {
    fun getInt(name: String, default: Int): Int
    fun putInt(name: String, value: Int)
}

/** Settings.Global do sistema. Escrever exige WRITE_SECURE_SETTINGS. */
class GlobalSettingsStore(private val resolver: ContentResolver) : IntStore {
    override fun getInt(name: String, default: Int) = Settings.Global.getInt(resolver, name, default)

    override fun putInt(name: String, value: Int) {
        Settings.Global.putInt(resolver, name, value)
    }
}

class PreferencesStore(private val prefs: SharedPreferences) : IntStore {
    override fun getInt(name: String, default: Int) = prefs.getInt(name, default)

    override fun putInt(name: String, value: Int) {
        prefs.edit().putInt(name, value).commit()
    }
}
