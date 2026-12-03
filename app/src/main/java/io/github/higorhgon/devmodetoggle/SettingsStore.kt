package io.github.higorhgon.devmodetoggle

import android.content.ContentResolver
import android.content.SharedPreferences
import android.provider.Settings

/** Chave → texto; existe para o [DevModeToggle] ser testável sem Android. */
interface SettingsStore {
    fun get(name: String): String?
    fun put(name: String, value: String)
}

/** Settings.Global do sistema. Escrever exige WRITE_SECURE_SETTINGS. */
class GlobalSettingsStore(private val resolver: ContentResolver) : SettingsStore {
    override fun get(name: String): String? = Settings.Global.getString(resolver, name)

    override fun put(name: String, value: String) {
        Settings.Global.putString(resolver, name, value)
    }
}

/** O que ligar junto com o modo desenvolvedor. */
data class AutoOptions(
    val usbDebugging: Boolean = true,
    val wifiDebugging: Boolean = false,
    val disableChildProcessLimit: Boolean = false,
)

class AutoOptionsStore(private val prefs: SharedPreferences) {
    fun load() = AutoOptions(
        usbDebugging = prefs.getBoolean(USB, true),
        wifiDebugging = prefs.getBoolean(WIFI, false),
        disableChildProcessLimit = prefs.getBoolean(CHILD_PROCESSES, false),
    )

    fun save(options: AutoOptions) {
        prefs.edit()
            .putBoolean(USB, options.usbDebugging)
            .putBoolean(WIFI, options.wifiDebugging)
            .putBoolean(CHILD_PROCESSES, options.disableChildProcessLimit)
            .apply()
    }

    private companion object {
        const val USB = "usb"
        const val WIFI = "wifi"
        const val CHILD_PROCESSES = "child_processes"
    }
}
