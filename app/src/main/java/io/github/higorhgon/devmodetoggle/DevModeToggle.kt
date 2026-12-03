package io.github.higorhgon.devmodetoggle

/**
 * Liga e desliga o modo desenvolvedor do jeito que apps como o gov.br checam:
 * `development_settings_enabled` e `adb_enabled` (mais a depuração por Wi-Fi).
 *
 * Ao desligar, guarda o estado da depuração USB/Wi-Fi em [saved] para restaurar
 * exatamente como estava ao religar.
 */
class DevModeToggle(
    private val system: IntStore,
    private val saved: IntStore,
) {
    fun isEnabled() = system.getInt(DEV, 0) == 1

    /** Inverte o estado e devolve o novo. */
    fun toggle(): Boolean {
        if (isEnabled()) disable() else enable()
        return isEnabled()
    }

    fun disable() {
        saved.putInt(ADB, system.getInt(ADB, 0))
        optional { saved.putInt(ADB_WIFI, system.getInt(ADB_WIFI, 0)) }

        optional { system.putInt(ADB_WIFI, 0) }
        system.putInt(ADB, 0)
        system.putInt(DEV, 0)
    }

    fun enable() {
        system.putInt(DEV, 1)
        system.putInt(ADB, saved.getInt(ADB, 1))
        optional { system.putInt(ADB_WIFI, saved.getInt(ADB_WIFI, 0)) }
    }

    // adb_wifi_enabled é oculta (Android 11+); algumas versões não deixam ler ou escrever.
    private inline fun optional(block: () -> Unit) {
        try {
            block()
        } catch (_: SecurityException) {
        } catch (_: IllegalArgumentException) {
        }
    }

    companion object {
        const val DEV = "development_settings_enabled"
        const val ADB = "adb_enabled"
        const val ADB_WIFI = "adb_wifi_enabled"
    }
}
