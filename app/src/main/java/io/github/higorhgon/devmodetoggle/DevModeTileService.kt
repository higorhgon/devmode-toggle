package io.github.higorhgon.devmodetoggle

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class DevModeTileService : TileService() {

    private val toggle by lazy {
        val options = AutoOptionsStore(getSharedPreferences(PREFS, MODE_PRIVATE))
        DevModeToggle(GlobalSettingsStore(contentResolver), options::load)
    }

    override fun onStartListening() = updateTile()

    override fun onClick() {
        if (hasPermission()) {
            toggle.toggle()
            updateTile()
        } else {
            openSetup()
        }
    }

    /** Abre a tela de configuração, que já pede a permissão pelo Shizuku. */
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openSetup() {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_AUTO, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun hasPermission() =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun updateTile() {
        val tile = qsTile ?: return
        val enabled = toggle.isEnabled()
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                when {
                    !hasPermission() -> R.string.sem_permissao
                    enabled -> R.string.ligado
                    else -> R.string.desligado
                }
            )
        }
        tile.updateTile()
    }

    companion object {
        const val PREFS = "opcoes"
    }
}
