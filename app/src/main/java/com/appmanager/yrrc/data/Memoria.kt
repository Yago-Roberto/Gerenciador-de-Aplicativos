// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Process
import android.os.storage.StorageManager

/** Espaço de um app: o próprio app, os dados dele (sem o cache) e o cache. */
data class Espaco(val app: Long, val dados: Long, val cache: Long) {
    val total get() = app + dados + cache
}

/** Armazenamento do aparelho. [partes] é nulo sem o acesso a uso, que é quem deixa ver a divisão. */
data class Armazenamento(val total: Long, val livre: Long, val partes: Partes?) {
    val usado get() = (total - livre).coerceAtLeast(0)

    data class Partes(val apps: Long, val dados: Long, val cache: Long, val midia: Long)

    /** O que sobra: o sistema, documentos e downloads. */
    val outros get() = partes?.let { (usado - it.apps - it.dados - it.cache - it.midia).coerceAtLeast(0) } ?: 0
}

/**
 * Memória do aparelho. Da RAM o Android só informa o total: quanto cada app usa ele mostra apenas ao próprio sistema.
 */
class Memoria(val disco: Armazenamento, val ramTotal: Long, val ramUsada: Long, val apps: Map<String, Espaco>, val ultimaVez: Map<String, Long>) {
    companion object {
        /** Um app conta como parado depois de trinta dias sem abrir. */
        const val PARADO = 30L * 24 * 3600 * 1000

        /** Lê o aparelho e cada app. Lento: chame fora da linha principal. */
        fun ler(ctx: Context, pacotes: List<String>): Memoria {
            val liberado = Uso.liberado(ctx)
            val m = ActivityManager.MemoryInfo().also { ctx.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
            return Memoria(
                disco(ctx, liberado), m.totalMem, m.totalMem - m.availMem,
                if (liberado) pacotes.mapNotNull { p -> espaco(ctx, p)?.let { p to it } }.toMap() else emptyMap(),
                Uso.ultimaVez(ctx),
            )
        }

        private fun disco(ctx: Context, liberado: Boolean): Armazenamento {
            val s = ctx.getSystemService(StorageStatsManager::class.java)
            val eu = Process.myUserHandle()
            val partes = if (liberado) runCatching {
                val a = s.queryStatsForUser(StorageManager.UUID_DEFAULT, eu)
                val e = s.queryExternalStatsForUser(StorageManager.UUID_DEFAULT, eu)
                Armazenamento.Partes(a.appBytes, a.dataBytes - a.cacheBytes, a.cacheBytes, e.audioBytes + e.videoBytes + e.imageBytes)
            }.getOrNull() else null
            return Armazenamento(s.getTotalBytes(StorageManager.UUID_DEFAULT), s.getFreeBytes(StorageManager.UUID_DEFAULT), partes)
        }

        /** Espaço de um app, ou nulo sem o acesso a uso. */
        fun espaco(ctx: Context, pacote: String): Espaco? = runCatching {
            val s = ctx.getSystemService(StorageStatsManager::class.java).queryStatsForPackage(StorageManager.UUID_DEFAULT, pacote, Process.myUserHandle())
            Espaco(s.appBytes, s.dataBytes - s.cacheBytes, s.cacheBytes)
        }.getOrNull()

        /** Apps que não abrem há trinta dias, do parado há mais tempo para o mais recente. Os recém-instalados ficam de fora. */
        fun parados(apps: List<App>, ultima: Map<String, Long>, agora: Long): List<Pair<App, Long?>> =
            apps.filter { agora - it.instalado > PARADO }.map { it to ultima[it.pacote] }
                .filter { (_, u) -> u == null || agora - u > PARADO }
                .sortedBy { (_, u) -> u ?: 0L }
    }
}
