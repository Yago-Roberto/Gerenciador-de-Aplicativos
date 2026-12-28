// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic.data

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.graphics.Bitmap
import android.os.Process
import android.os.storage.StorageManager
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import java.io.File

/** Um app instalado, com o que a lista e os detalhes mostram. */
data class App(
    val pacote: String,
    val nome: String,
    val versao: String,
    val codigo: Long,
    val sistema: Boolean,
    /** App do sistema que recebeu atualização: desinstalar tira só a atualização. */
    val sistemaAtualizado: Boolean,
    val ativado: Boolean,
    val instalado: Long,
    val atualizado: Long,
    /** Soma dos arquivos APK: o principal e as partes (splits). */
    val tamanho: Long,
    val splits: Int,
    val uid: Int,
    val alvo: Int,
    val minimo: Int,
    val categoria: Int,
    val local: Int,
    val instalador: String?,
    val apk: String,
    val partes: List<String>,
)

/** Permissão pedida pelo app, já separada como a tela mostra. */
data class Permissao(val nome: String, val rotulo: String?, val tipo: TipoPermissao, val concedida: Boolean)

enum class TipoPermissao {
    /** Pedida durante o uso, que a pessoa concede ou nega. */
    Perigosa,
    /** Liberada numa tela própria das configurações, como acesso a todos os arquivos. */
    Especial,
    /** Dada na instalação, sem pergunta. */
    Normal,
}

enum class TipoComponente(val rotulo: String) { Atividade("Atividades"), Servico("Serviços"), Receptor("Receptores"), Provedor("Provedores") }

data class Componente(val nome: String, val tipo: TipoComponente, val exportado: Boolean, val ativado: Boolean, val principal: Boolean, val extra: String?)

/** Uso e espaço que dependem do acesso a uso; nulos sem ele. */
data class Uso(val dados: Long, val cache: Long, val minutosSemana: Long)

object Pacotes {
    private val icones = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun flags(f: Long) = PackageManager.PackageInfoFlags.of(f)

    /** Todos os apps instalados. Lento (lê o nome de cada um): chame fora da linha principal. */
    fun todos(ctx: Context): List<App> {
        val pm = ctx.packageManager
        return pm.getInstalledPackages(flags(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()))
            .mapNotNull { runCatching { app(ctx, it) }.getOrNull() }
    }

    fun um(ctx: Context, pacote: String): App? = runCatching {
        app(ctx, ctx.packageManager.getPackageInfo(pacote, flags(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())))
    }.getOrNull()

    private fun app(ctx: Context, p: PackageInfo): App? {
        val ai = p.applicationInfo ?: return null
        val pm = ctx.packageManager
        val partes = ai.splitSourceDirs?.toList().orEmpty()
        val instalador = runCatching { pm.getInstallSourceInfo(p.packageName).installingPackageName }.getOrNull()
        return App(
            pacote = p.packageName,
            nome = ai.loadLabel(pm).toString().ifBlank { p.packageName },
            versao = p.versionName ?: p.longVersionCode.toString(),
            codigo = p.longVersionCode,
            sistema = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            sistemaAtualizado = ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0,
            ativado = ai.enabled,
            instalado = p.firstInstallTime,
            atualizado = p.lastUpdateTime,
            tamanho = (listOf(ai.sourceDir) + partes).sumOf { File(it).length() },
            splits = partes.size,
            uid = ai.uid,
            alvo = ai.targetSdkVersion,
            minimo = ai.minSdkVersion,
            categoria = ai.category,
            local = p.installLocation,
            instalador = instalador,
            apk = ai.sourceDir,
            partes = partes,
        )
    }

    /** Ícone do app, guardado na memória depois da primeira vez. */
    fun icone(ctx: Context, pacote: String, px: Int): Bitmap? {
        val chave = "$pacote@$px"
        icones.get(chave)?.let { return it }
        val b = runCatching { ctx.packageManager.getApplicationIcon(pacote).toBitmap(px, px) }.getOrNull() ?: return null
        icones.put(chave, b)
        return b
    }

    fun iconePronto(pacote: String, px: Int): Bitmap? = icones.get("$pacote@$px")

    /** Nome do app que instalou, como "Play Store", ou o pacote quando ele não existe mais. */
    fun nomeDe(ctx: Context, pacote: String?): String? {
        if (pacote == null) return null
        return runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pacote, 0)).toString() }
            .getOrDefault(pacote)
    }

    fun permissoes(ctx: Context, pacote: String): List<Permissao> {
        val pm = ctx.packageManager
        val p = runCatching { pm.getPackageInfo(pacote, flags(PackageManager.GET_PERMISSIONS.toLong())) }.getOrNull() ?: return emptyList()
        val nomes = p.requestedPermissions ?: return emptyList()
        val estados = p.requestedPermissionsFlags
        return nomes.mapIndexed { i, nome ->
            val info = runCatching { pm.getPermissionInfo(nome, 0) }.getOrNull()
            val base = info?.protection ?: PermissionInfo.PROTECTION_NORMAL
            val tipo = when {
                base == PermissionInfo.PROTECTION_DANGEROUS -> TipoPermissao.Perigosa
                info != null && info.protectionFlags and PermissionInfo.PROTECTION_FLAG_APPOP != 0 -> TipoPermissao.Especial
                else -> TipoPermissao.Normal
            }
            val concedida = estados != null && i < estados.size && estados[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            val rotulo = info?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() && it != nome }
                ?.replaceFirstChar { it.uppercase() }
            Permissao(nome, rotulo, tipo, concedida)
        }.distinctBy { it.nome }
    }

    fun componentes(ctx: Context, pacote: String): List<Componente> {
        val pm = ctx.packageManager
        val f = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS
        val p = runCatching { pm.getPackageInfo(pacote, flags(f.toLong())) }.getOrNull() ?: return emptyList()
        val principal = pm.getLaunchIntentForPackage(pacote)?.component?.className
        val lista = ArrayList<Componente>()
        p.activities?.forEach { lista += Componente(it.name, TipoComponente.Atividade, it.exported, it.enabled, it.name == principal, null) }
        p.services?.forEach { lista += Componente(it.name, TipoComponente.Servico, it.exported, it.enabled, false, it.permission) }
        p.receivers?.forEach { lista += Componente(it.name, TipoComponente.Receptor, it.exported, it.enabled, false, it.permission) }
        p.providers?.forEach { lista += Componente(it.name, TipoComponente.Provedor, it.exported, it.enabled, false, it.authority) }
        return lista
    }

    /** O app pode ler uso e espaço dos outros apps: a pessoa libera uma vez nas configurações. */
    fun temAcessoUso(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    }

    fun uso(ctx: Context, a: App): Uso? {
        if (!temAcessoUso(ctx)) return null
        return runCatching {
            val st = ctx.getSystemService(StorageStatsManager::class.java)
                .queryStatsForPackage(StorageManager.UUID_DEFAULT, a.pacote, Process.myUserHandle())
            val fim = System.currentTimeMillis()
            val us = ctx.getSystemService(UsageStatsManager::class.java)
                .queryAndAggregateUsageStats(fim - 7L * 24 * 3600 * 1000, fim)[a.pacote]
            Uso(dados = st.dataBytes - st.cacheBytes, cache = st.cacheBytes, minutosSemana = (us?.totalTimeInForeground ?: 0L) / 60_000)
        }.getOrNull()
    }
}
