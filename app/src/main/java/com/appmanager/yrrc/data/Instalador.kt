// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat

sealed interface Instalacao {
    data object Parada : Instalacao
    /** Entregando os arquivos ao instalador do Android; de 0 a 1. */
    data class Copiando(val parte: Float) : Instalacao
    /** O Android está com a janela de confirmação aberta. */
    data object Confirmando : Instalacao
    data class Feita(val pacote: String) : Instalacao
    data class Falhou(val motivo: String) : Instalacao
}

/** Instala pelo instalador do próprio Android, que sempre pede a confirmação da pessoa. */
object Instalador {
    var estado by mutableStateOf<Instalacao>(Instalacao.Parada)

    suspend fun instalar(ctx: Context, a: ArquivoApk) {
        val pi = ctx.packageManager.packageInstaller
        estado = Instalacao.Copiando(0f)
        // Uma instalação que ficou sem resposta não atrapalha a próxima
        runCatching { pi.mySessions.forEach { pi.abandonSession(it.sessionId) } }
        val total = a.arquivos.sumOf { it.length() }.coerceAtLeast(1)
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(a.app.pacote)
            setSize(total)
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            if (Build.VERSION.SDK_INT >= 33) setPackageSource(PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE)
        }
        val id = pi.createSession(p)
        pi.openSession(id).use { s ->
            try {
                var feito = 0L
                a.arquivos.forEach { f ->
                    s.openWrite(f.name, 0, f.length()).use { saida ->
                        f.inputStream().use { e -> Analise.copiar(e, saida) { n -> feito += n; estado = Instalacao.Copiando(feito.toFloat() / total) } }
                        s.fsync(saida)
                    }
                }
                // O instalador escreve a resposta dentro deste aviso, então ele precisa ser mutável
                val aviso = PendingIntent.getBroadcast(ctx, id, Intent(ctx, RespostaInstalador::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                estado = Instalacao.Confirmando
                s.commit(aviso.intentSender)
            } catch (e: Throwable) {
                runCatching { s.abandon() }
                throw e
            }
        }
    }

    /** A resposta do Android em palavras. Nulo quando a própria pessoa cancelou. */
    fun motivo(codigo: Int, mensagem: String?): String? {
        val m = mensagem.orEmpty()
        return when {
            codigo == PackageInstaller.STATUS_FAILURE_ABORTED -> null
            "VERSION_DOWNGRADE" in m -> "O app instalado é mais novo que este arquivo. Para voltar à versão antiga, desinstale o app antes; os dados dele se perdem."
            "MISSING_SPLIT" in m -> "Faltam partes deste app. Procure o arquivo .apks, .apkm ou .xapk dele."
            "DEPRECATED_SDK" in m -> "Este app foi feito para um Android antigo demais, e o sistema não deixa instalar."
            "NO_MATCHING_ABIS" in m -> "Este app não tem versão para o processador deste aparelho."
            codigo == PackageInstaller.STATUS_FAILURE_CONFLICT || "UPDATE_INCOMPATIBLE" in m ->
                "O app instalado tem outra assinatura. Para trocar, desinstale-o antes; os dados dele se perdem."
            codigo == PackageInstaller.STATUS_FAILURE_STORAGE -> "Falta espaço no aparelho."
            codigo == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "Este app não serve neste aparelho."
            codigo == PackageInstaller.STATUS_FAILURE_INVALID -> "O Android achou o arquivo com defeito ou incompleto."
            codigo == PackageInstaller.STATUS_FAILURE_BLOCKED -> "O aparelho bloqueou a instalação."
            else -> "O Android não instalou o app" + if (m.isEmpty()) "." else ": $m"
        }
    }
}

/** Recebe a resposta do instalador do Android. */
class RespostaInstalador : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val codigo = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (codigo == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val janela = IntentCompat.getParcelableExtra(i, Intent.EXTRA_INTENT, Intent::class.java) ?: return
            runCatching { ctx.startActivity(janela.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { Instalador.estado = Instalacao.Falhou("O Android não abriu a janela de confirmação.") }
            return
        }
        Instalador.estado = if (codigo == PackageInstaller.STATUS_SUCCESS) Instalacao.Feita(i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME).orEmpty())
        else Instalador.motivo(codigo, i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))?.let { Instalacao.Falhou(it) } ?: Instalacao.Parada
    }
}
