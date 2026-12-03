package io.github.higorhgon.devmodetoggle

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

class DevModeTileService : TileService() {

    private val toggle by lazy {
        DevModeToggle(
            system = GlobalSettingsStore(contentResolver),
            saved = PreferencesStore(getSharedPreferences("estado", MODE_PRIVATE)),
        )
    }

    override fun onStartListening() = updateTile()

    override fun onClick() {
        if (hasPermission()) {
            toggle.toggle()
        } else {
            Toast.makeText(
                this,
                getString(R.string.instrucao_permissao, packageName),
                Toast.LENGTH_LONG,
            ).show()
        }
        updateTile()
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
}
