package io.github.higorhgon.devmodetoggle

import android.Manifest
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Concede WRITE_SECURE_SETTINGS ao próprio app rodando `pm grant` com o privilégio de shell do Shizuku. */
object ShizukuPermission {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    enum class State { NOT_RUNNING, OUTDATED, NEEDS_PERMISSION, READY }

    fun state(): State = when {
        !Shizuku.pingBinder() -> State.NOT_RUNNING
        Shizuku.isPreV11() -> State.OUTDATED
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> State.READY
        else -> State.NEEDS_PERMISSION
    }

    /**
     * Bloqueia até o `pm grant` terminar; chame fora da main thread.
     * Devolve null em caso de sucesso ou a mensagem de erro.
     */
    fun grantWriteSecureSettings(packageName: String): String? = try {
        // newProcess é privado desde a API 13 (a recomendação é UserService), mas para um comando
        // único é o caminho mais simples e funciona igual em todas as versões do Android.
        val newProcess = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java,
        ).apply { isAccessible = true }
        val command = arrayOf("pm", "grant", packageName, Manifest.permission.WRITE_SECURE_SETTINGS)
        val process = newProcess.invoke(null, command, null, null) as Process
        val error = process.errorStream.bufferedReader().readText().trim()
        if (process.waitFor() == 0) null else error.ifEmpty { "pm grant saiu com erro" }
    } catch (e: Exception) {
        (e.cause ?: e).toString()
    }
}
