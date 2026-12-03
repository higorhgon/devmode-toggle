package io.github.higorhgon.devmodetoggle

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import io.github.higorhgon.devmodetoggle.ShizukuPermission.State
import rikka.shizuku.Shizuku

/**
 * Tela de configuração: mostra se o app tem a permissão e ajuda a concedê-la (Shizuku ou ADB).
 * O tile abre esta tela com [EXTRA_AUTO] no primeiro toque sem permissão, e aí o pedido ao
 * Shizuku já começa sozinho.
 */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var permissionSection: View
    private lateinit var shizukuStatus: TextView
    private lateinit var shizukuButton: Button

    private val optionsStore by lazy {
        AutoOptionsStore(getSharedPreferences(DevModeTileService.PREFS, MODE_PRIVATE))
    }
    private val toggle by lazy { DevModeToggle(GlobalSettingsStore(contentResolver), optionsStore::load) }

    private var autoPending = false
    private var granting = false

    private val binderReceived = Shizuku.OnBinderReceivedListener {
        runOnUiThread {
            refresh()
            if (autoPending) {
                autoPending = false
                startGrant()
            }
        }
    }
    private val binderDead = Shizuku.OnBinderDeadListener { runOnUiThread { refresh() } }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { requestCode, result ->
        if (requestCode != REQUEST_SHIZUKU) return@OnRequestPermissionResultListener
        runOnUiThread {
            if (result == PackageManager.PERMISSION_GRANTED) {
                grantViaShizuku()
            } else {
                shizukuStatus.setText(R.string.shizuku_negado)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        permissionSection = findViewById(R.id.secao_permissao)
        shizukuStatus = findViewById(R.id.shizuku_status)
        shizukuButton = findViewById(R.id.botao_shizuku)

        val adbCommand = "adb shell pm grant $packageName ${Manifest.permission.WRITE_SECURE_SETTINGS}"
        findViewById<TextView>(R.id.comando_adb).text = adbCommand
        findViewById<Button>(R.id.botao_copiar).setOnClickListener {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("adb", adbCommand))
            Toast.makeText(this, R.string.copiado, Toast.LENGTH_SHORT).show()
        }

        setupOptions()

        autoPending = intent.getBooleanExtra(EXTRA_AUTO, false) && !hasPermission()
        Shizuku.addRequestPermissionResultListener(permissionResult)
        Shizuku.addBinderDeadListener(binderDead)
        // "Sticky": se o binder já chegou, o listener roda na hora.
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        super.onDestroy()
    }

    private fun setupOptions() {
        val usb = findViewById<CheckBox>(R.id.opcao_usb)
        val wifi = findViewById<CheckBox>(R.id.opcao_wifi)
        val childProcesses = findViewById<CheckBox>(R.id.opcao_processos_secundarios)
        val current = optionsStore.load()
        usb.isChecked = current.usbDebugging
        wifi.isChecked = current.wifiDebugging
        childProcesses.isChecked = current.disableChildProcessLimit

        for (box in listOf(usb, wifi, childProcesses)) {
            box.setOnCheckedChangeListener { _, _ ->
                optionsStore.save(
                    AutoOptions(
                        usbDebugging = usb.isChecked,
                        wifiDebugging = wifi.isChecked,
                        disableChildProcessLimit = childProcesses.isChecked,
                    )
                )
                // Com o modo dev já ligado, aplica na hora (ex.: processos secundários).
                if (hasPermission()) toggle.applyOptions()
            }
        }
    }

    private fun hasPermission() =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun isShizukuInstalled() =
        packageManager.getLaunchIntentForPackage(ShizukuPermission.SHIZUKU_PACKAGE) != null

    private fun refresh() {
        if (hasPermission()) {
            status.setText(R.string.status_ok)
            permissionSection.visibility = View.GONE
            return
        }
        status.setText(R.string.status_sem_permissao)
        permissionSection.visibility = View.VISIBLE
        if (granting) return

        val state = ShizukuPermission.state()
        shizukuStatus.setText(
            when (state) {
                State.NOT_RUNNING ->
                    if (isShizukuInstalled()) R.string.shizuku_parado else R.string.shizuku_nao_instalado
                State.OUTDATED -> R.string.shizuku_antigo
                State.NEEDS_PERMISSION, State.READY -> R.string.shizuku_pronto
            }
        )
        when {
            state == State.NEEDS_PERMISSION || state == State.READY -> {
                shizukuButton.setText(R.string.botao_conceder)
                shizukuButton.setOnClickListener { startGrant() }
            }
            isShizukuInstalled() -> {
                shizukuButton.setText(R.string.botao_abrir_shizuku)
                shizukuButton.setOnClickListener {
                    packageManager.getLaunchIntentForPackage(ShizukuPermission.SHIZUKU_PACKAGE)
                        ?.let(::startActivity)
                }
            }
            else -> {
                shizukuButton.setText(R.string.botao_instalar_shizuku)
                shizukuButton.setOnClickListener {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SHIZUKU_DOWNLOAD_URL)))
                }
            }
        }
        shizukuButton.isEnabled = true
    }

    private fun startGrant() {
        if (hasPermission()) return
        when (ShizukuPermission.state()) {
            State.READY -> grantViaShizuku()
            State.NEEDS_PERMISSION -> Shizuku.requestPermission(REQUEST_SHIZUKU)
            State.NOT_RUNNING, State.OUTDATED -> refresh()
        }
    }

    private fun grantViaShizuku() {
        granting = true
        shizukuButton.isEnabled = false
        shizukuStatus.setText(R.string.shizuku_concedendo)
        Thread {
            val error = ShizukuPermission.grantWriteSecureSettings(packageName)
            runOnUiThread {
                granting = false
                refresh()
                if (error != null) shizukuStatus.text = getString(R.string.shizuku_falhou, error)
            }
        }.start()
    }

    companion object {
        const val EXTRA_AUTO = "auto"
        private const val REQUEST_SHIZUKU = 1
        private const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download/"
    }
}
