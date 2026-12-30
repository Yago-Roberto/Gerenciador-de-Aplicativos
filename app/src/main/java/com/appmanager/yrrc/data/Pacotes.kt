// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.util.stream.Collectors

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
) {
    /** Os dados lidos antes ainda valem para um pacote com esta data, versão e arquivos. */
    fun serve(atualizado: Long, codigo: Long, apk: String?, partes: List<String>) =
        this.atualizado == atualizado && this.codigo == codigo && this.apk == apk && this.partes == partes
}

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

object Pacotes {
    private val icones = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /**
     * Lê um pacote. O [alvo] é o nome de um app instalado ou, quando começa com barra, o caminho de um arquivo APK:
     * assim as mesmas telas servem para os dois.
     */
    fun info(ctx: Context, alvo: String, flags: Int): PackageInfo? = runCatching {
        val pm = ctx.packageManager
        if (!ehArquivo(alvo)) pm.getPackageInfo(alvo, flags)
        else pm.getPackageArchiveInfo(alvo, flags)?.also { it.applicationInfo?.apply { sourceDir = alvo; publicSourceDir = alvo } }
    }.getOrNull()

    fun ehArquivo(alvo: String) = alvo.startsWith("/")

    /**
     * Todos os apps instalados. Lento, porque lê o nome de cada um: chame fora da linha principal. Os que estão em
     * [antes] e não mudaram são reaproveitados, e os outros são lidos vários ao mesmo tempo.
     */
    fun todos(ctx: Context, antes: Map<String, App> = emptyMap()): List<App> =
        ctx.packageManager.getInstalledPackages(PackageManager.MATCH_DISABLED_COMPONENTS).parallelStream().map { p ->
            val velho = antes[p.packageName]
            val ai = p.applicationInfo
            if (velho != null && ai != null && velho.serve(p.lastUpdateTime, p.longVersionCode, ai.sourceDir, ai.splitSourceDirs?.toList().orEmpty()))
                velho.copy(ativado = ai.enabled, instalado = p.firstInstallTime, uid = ai.uid)
            else {
                if (velho != null) esquecerIcone(p.packageName)
                runCatching { app(ctx, p) }.getOrNull()
            }
        }.collect(Collectors.toList()).filterNotNull()

    fun um(ctx: Context, alvo: String): App? =
        info(ctx, alvo, PackageManager.MATCH_DISABLED_COMPONENTS)?.let { p -> runCatching { app(ctx, p, !ehArquivo(alvo)) }.getOrNull() }

    private fun app(ctx: Context, p: PackageInfo, instalado: Boolean = true): App? {
        val ai = p.applicationInfo ?: return null
        val pm = ctx.packageManager
        val partes = ai.splitSourceDirs?.toList().orEmpty()
        val instalador = if (instalado) runCatching { pm.getInstallSourceInfo(p.packageName).installingPackageName }.getOrNull() else null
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
    fun icone(ctx: Context, alvo: String, px: Int): Bitmap? {
        val chave = "$alvo@$px"
        icones.get(chave)?.let { return it }
        val pm = ctx.packageManager
        val b = runCatching {
            (if (ehArquivo(alvo)) info(ctx, alvo, 0)!!.applicationInfo!!.loadIcon(pm) else pm.getApplicationIcon(alvo)).toBitmap(px, px)
        }.getOrNull() ?: return null
        b.prepareToDraw()
        icones.put(chave, b)
        return b
    }

    private fun esquecerIcone(pacote: String) = icones.snapshot().keys.filter { it.startsWith("$pacote@") }.forEach { icones.remove(it) }

    fun iconePronto(pacote: String, px: Int): Bitmap? = icones.get("$pacote@$px")

    /** Nome do app que instalou, como "Play Store", ou o pacote quando ele não existe mais. */
    fun nomeDe(ctx: Context, pacote: String?): String? {
        if (pacote == null) return null
        return runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pacote, 0)).toString() }
            .getOrDefault(pacote)
    }

    fun permissoes(ctx: Context, alvo: String): List<Permissao> {
        val pm = ctx.packageManager
        val p = info(ctx, alvo, PackageManager.GET_PERMISSIONS) ?: return emptyList()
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

    fun componentes(ctx: Context, alvo: String): List<Componente> {
        val pm = ctx.packageManager
        val f = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS
        val p = info(ctx, alvo, f) ?: return emptyList()
        val principal = if (ehArquivo(alvo)) null else pm.getLaunchIntentForPackage(alvo)?.component?.className
        val lista = ArrayList<Componente>()
        p.activities?.forEach { lista += Componente(it.name, TipoComponente.Atividade, it.exported, it.enabled, it.name == principal, null) }
        p.services?.forEach { lista += Componente(it.name, TipoComponente.Servico, it.exported, it.enabled, false, it.permission) }
        p.receivers?.forEach { lista += Componente(it.name, TipoComponente.Receptor, it.exported, it.enabled, false, it.permission) }
        p.providers?.forEach { lista += Componente(it.name, TipoComponente.Provedor, it.exported, it.enabled, false, it.authority) }
        return lista
    }
}
