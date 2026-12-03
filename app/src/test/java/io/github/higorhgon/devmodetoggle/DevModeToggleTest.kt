package io.github.higorhgon.devmodetoggle

import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.ADB
import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.ADB_WIFI
import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.DEV
import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.MONITOR_PHANTOM_PROCS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevModeToggleTest {

    private open class MapStore(vararg initial: Pair<String, String>) : SettingsStore {
        val values = mutableMapOf(*initial)
        override fun get(name: String) = values[name]
        override fun put(name: String, value: String) {
            values[name] = value
        }
    }

    private fun toggle(system: SettingsStore, options: AutoOptions = AutoOptions()) =
        DevModeToggle(system) { options }

    @Test
    fun `desligar zera modo dev e depuracao e preserva o resto`() {
        val system = MapStore(DEV to "1", ADB to "1", ADB_WIFI to "1", MONITOR_PHANTOM_PROCS to "false")

        assertFalse(toggle(system).toggle())

        assertEquals(
            mapOf(DEV to "0", ADB to "0", ADB_WIFI to "0", MONITOR_PHANTOM_PROCS to "false"),
            system.values,
        )
    }

    @Test
    fun `ligar com o padrao ativa so a depuracao USB`() {
        val system = MapStore(DEV to "0", ADB to "0", ADB_WIFI to "0")

        assertTrue(toggle(system).toggle())

        assertEquals(mapOf(DEV to "1", ADB to "1", ADB_WIFI to "0"), system.values)
    }

    @Test
    fun `ligar aplica todas as opcoes marcadas`() {
        val system = MapStore(DEV to "0", ADB to "0", ADB_WIFI to "0")
        val options = AutoOptions(usbDebugging = true, wifiDebugging = true, disableChildProcessLimit = true)

        toggle(system, options).toggle()

        assertEquals(
            mapOf(DEV to "1", ADB to "1", ADB_WIFI to "1", MONITOR_PHANTOM_PROCS to "false"),
            system.values,
        )
    }

    @Test
    fun `opcao desmarcada nao e ligada`() {
        val system = MapStore(DEV to "0", ADB to "0")

        toggle(system, AutoOptions(usbDebugging = false)).toggle()

        assertEquals(mapOf(DEV to "1", ADB to "0"), system.values)
    }

    @Test
    fun `aplicar opcoes com modo dev desligado nao faz nada`() {
        val system = MapStore(DEV to "0")

        toggle(system, AutoOptions(disableChildProcessLimit = true)).applyOptions()

        assertEquals(mapOf(DEV to "0"), system.values)
    }

    @Test
    fun `falha em chave oculta nao impede o resto`() {
        val system = object : MapStore(DEV to "1", ADB to "1") {
            override fun put(name: String, value: String) =
                if (name == ADB_WIFI || name == MONITOR_PHANTOM_PROCS) throw SecurityException()
                else super.put(name, value)
        }
        val toggle = toggle(system, AutoOptions(wifiDebugging = true, disableChildProcessLimit = true))

        assertFalse(toggle.toggle())
        assertTrue(toggle.toggle())
        assertEquals(mapOf(DEV to "1", ADB to "1"), system.values)
    }
}
