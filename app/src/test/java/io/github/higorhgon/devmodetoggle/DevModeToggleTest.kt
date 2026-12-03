package io.github.higorhgon.devmodetoggle

import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.ADB
import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.ADB_WIFI
import io.github.higorhgon.devmodetoggle.DevModeToggle.Companion.DEV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevModeToggleTest {

    private open class MapStore(vararg initial: Pair<String, Int>) : IntStore {
        val values = mutableMapOf(*initial)
        override fun getInt(name: String, default: Int) = values[name] ?: default
        override fun putInt(name: String, value: Int) {
            values[name] = value
        }
    }

    @Test
    fun `desligar zera tudo e guarda o estado do adb`() {
        val system = MapStore(DEV to 1, ADB to 1, ADB_WIFI to 1)
        val saved = MapStore()

        assertFalse(DevModeToggle(system, saved).toggle())

        assertEquals(mapOf(DEV to 0, ADB to 0, ADB_WIFI to 0), system.values)
        assertEquals(mapOf(ADB to 1, ADB_WIFI to 1), saved.values)
    }

    @Test
    fun `religar restaura o adb como estava`() {
        val system = MapStore(DEV to 1, ADB to 0, ADB_WIFI to 1)
        val toggle = DevModeToggle(system, MapStore())

        toggle.toggle()
        assertTrue(toggle.toggle())

        assertEquals(mapOf(DEV to 1, ADB to 0, ADB_WIFI to 1), system.values)
    }

    @Test
    fun `religar sem estado salvo liga so a depuracao USB`() {
        val system = MapStore(DEV to 0)

        assertTrue(DevModeToggle(system, MapStore()).toggle())

        assertEquals(mapOf(DEV to 1, ADB to 1, ADB_WIFI to 0), system.values)
    }

    @Test
    fun `falha na depuracao por Wi-Fi nao impede o resto`() {
        val system = object : MapStore(DEV to 1, ADB to 1) {
            override fun getInt(name: String, default: Int) =
                if (name == ADB_WIFI) throw SecurityException() else super.getInt(name, default)

            override fun putInt(name: String, value: Int) =
                if (name == ADB_WIFI) throw SecurityException() else super.putInt(name, value)
        }
        val toggle = DevModeToggle(system, MapStore())

        assertFalse(toggle.toggle())
        assertTrue(toggle.toggle())
        assertEquals(mapOf(DEV to 1, ADB to 1), system.values)
    }
}
