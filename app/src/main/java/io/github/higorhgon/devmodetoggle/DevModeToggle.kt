package io.github.higorhgon.devmodetoggle

/**
 * Liga e desliga o modo desenvolvedor do jeito que apps como o gov.br checam:
 * `development_settings_enabled` e `adb_enabled` (mais a depuração por Wi-Fi).
 *
 * Ao desligar, zera o modo desenvolvedor e a depuração. Ao ligar, aplica o que estiver
 * marcado em [AutoOptions]. As demais opções de desenvolvedor não são tocadas.
 */
class DevModeToggle(
    private val system: SettingsStore,
    private val options: () -> AutoOptions,
) {
    fun isEnabled() = system.get(DEV) == "1"

    /** Inverte o estado e devolve o novo. */
    fun toggle(): Boolean {
        if (isEnabled()) disable() else enable()
        return isEnabled()
    }

    fun disable() {
        optional { system.put(ADB_WIFI, "0") }
        system.put(ADB, "0")
        system.put(DEV, "0")
    }

    fun enable() {
        system.put(DEV, "1")
        applyOptions()
    }

    /** Aplica as opções marcadas; só faz efeito com o modo desenvolvedor ligado. */
    fun applyOptions() {
        if (!isEnabled()) return
        val o = options()
        if (o.usbDebugging) system.put(ADB, "1")
        if (o.wifiDebugging) optional { system.put(ADB_WIFI, "1") }
        // Feature flag: o Android lê Settings.Global antes do override em persist.sys.fflag.override.*
        if (o.disableChildProcessLimit) optional { system.put(MONITOR_PHANTOM_PROCS, "false") }
    }

    // Chaves ocultas: algumas versões não deixam escrever; o resto continua.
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
        const val MONITOR_PHANTOM_PROCS = "settings_enable_monitor_phantom_procs"
    }
}
