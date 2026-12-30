// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Process
import java.util.Calendar

/** Uma tela que apareceu ou saiu da frente. */
class Evento(val pacote: String, val tela: String, val hora: Long, val tipo: Tipo) {
    enum class Tipo { Abriu, Saiu, Desligou }
}

/** Tempo de tela em milissegundos, por app, em cada um dos sete dias. O último é hoje. */
class Semana(val dias: LongArray, val apps: Map<String, LongArray>) {
    fun total(dia: Int) = apps.values.sumOf { it[dia] }
    fun doApp(pacote: String) = apps[pacote]?.sum() ?: 0L
    /** Média dos dias que têm registro: o Android guarda poucos dias de histórico num aparelho recém-configurado. */
    fun media(): Long = dias.indices.map(::total).filter { it > 0 }.let { if (it.isEmpty()) 0 else it.sum() / it.size }
}

/** Bytes recebidos e enviados por um app, ou por vários que dividem o mesmo número de usuário. */
data class Trafego(val uid: Int, val wifi: Long, val movel: Long) {
    val total get() = wifi + movel
}

object Uso {
    const val DIAS = 7

    /** O app pode ler uso e espaço dos outros apps: a pessoa libera uma vez nas configurações. */
    fun liberado(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    }

    /** O começo de cada um dos últimos sete dias, contado no calendário: o dia da mudança de horário não tem 24 horas. */
    fun comecos(agora: Long, dias: Int = DIAS): LongArray {
        val c = Calendar.getInstance()
        return LongArray(dias) { i ->
            c.timeInMillis = agora
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
            c.add(Calendar.DAY_OF_YEAR, i - dias + 1)
            c.timeInMillis
        }
    }

    /**
     * Soma o tempo que cada app passou na frente. Uma tela que abre outra do mesmo app só sai depois da nova entrar,
     * então o tempo conta enquanto o app tem ao menos uma tela aberta, sem somar as duas.
     */
    fun somar(eventos: Iterable<Evento>, dias: LongArray, agora: Long): Semana {
        val telas = HashMap<String, HashSet<String>>()
        val desde = HashMap<String, Long>()
        val apps = HashMap<String, LongArray>()
        fun fechar(pacote: String, fim: Long) {
            val ini = desde.remove(pacote) ?: return
            val soma = apps.getOrPut(pacote) { LongArray(dias.size) }
            for (d in dias.indices) {
                val fimDia = if (d == dias.lastIndex) Long.MAX_VALUE else dias[d + 1]
                soma[d] += (minOf(fim, fimDia) - maxOf(ini, dias[d])).coerceAtLeast(0)
            }
        }
        for (e in eventos) when (e.tipo) {
            Evento.Tipo.Abriu -> {
                val abertas = telas.getOrPut(e.pacote) { HashSet() }
                if (abertas.isEmpty()) desde[e.pacote] = e.hora
                abertas += e.tela
            }
            Evento.Tipo.Saiu -> telas[e.pacote]?.let { if (it.remove(e.tela) && it.isEmpty()) fechar(e.pacote, e.hora) }
            Evento.Tipo.Desligou -> { desde.keys.toList().forEach { fechar(it, e.hora) }; telas.clear() }
        }
        desde.keys.toList().forEach { fechar(it, agora) }
        return Semana(dias, apps.filterValues { s -> s.any { it > 0 } })
    }

    /** Tempo de tela dos últimos sete dias, sem a tela inicial do celular. Nulo sem o acesso a uso. */
    fun semana(ctx: Context): Semana? {
        if (!liberado(ctx)) return null
        val agora = System.currentTimeMillis()
        val dias = comecos(agora)
        val eventos = ArrayList<Evento>()
        val lidos = ctx.getSystemService(UsageStatsManager::class.java).queryEvents(dias[0], agora) ?: return Semana(dias, emptyMap())
        val e = UsageEvents.Event()
        while (lidos.getNextEvent(e)) {
            val tipo = when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> Evento.Tipo.Abriu
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> Evento.Tipo.Saiu
                UsageEvents.Event.DEVICE_SHUTDOWN -> Evento.Tipo.Desligou
                else -> continue
            }
            eventos += Evento(e.packageName ?: "", e.className ?: "", e.timeStamp, tipo)
        }
        val inicial = ctx.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        return somar(eventos.filter { it.pacote != inicial || it.tipo == Evento.Tipo.Desligou }, dias, agora)
    }

    /** Última vez que cada app esteve na frente, até um ano atrás. Vazio sem o acesso a uso. */
    fun ultimaVez(ctx: Context): Map<String, Long> {
        if (!liberado(ctx)) return emptyMap()
        val agora = System.currentTimeMillis()
        return ctx.getSystemService(UsageStatsManager::class.java)
            .queryUsageStats(UsageStatsManager.INTERVAL_YEARLY, agora - 365L * 24 * 3600 * 1000, agora).orEmpty()
            .groupBy { it.packageName }.mapValues { (_, l) -> l.maxOf { maxOf(it.lastTimeUsed, it.lastTimeVisible) } }
            .filterValues { it > 0 }
    }

    /** Dados usados por app nos últimos sete dias, do maior para o menor. Nulo sem o acesso a uso. */
    fun internet(ctx: Context): List<Trafego>? {
        if (!liberado(ctx)) return null
        val agora = System.currentTimeMillis()
        val desde = comecos(agora)[0]
        val m = ctx.getSystemService(NetworkStatsManager::class.java)
        @Suppress("DEPRECATION")
        val wifi = porUid(m, ConnectivityManager.TYPE_WIFI, desde, agora)
        @Suppress("DEPRECATION")
        val movel = porUid(m, ConnectivityManager.TYPE_MOBILE, desde, agora)
        return (wifi.keys + movel.keys).map { Trafego(it, wifi[it] ?: 0, movel[it] ?: 0) }.filter { it.total > 0 }.sortedByDescending { it.total }
    }

    private fun porUid(m: NetworkStatsManager, rede: Int, de: Long, ate: Long): Map<Int, Long> = runCatching {
        val soma = HashMap<Int, Long>()
        // Um aparelho sem chip ou sem Wi-Fi não tem histórico dessa rede
        (m.querySummary(rede, null, de, ate) ?: return emptyMap()).use { s ->
            val b = NetworkStats.Bucket()
            while (s.hasNextBucket()) { s.getNextBucket(b); soma[b.uid] = (soma[b.uid] ?: 0) + b.rxBytes + b.txBytes }
        }
        soma
    }.getOrDefault(emptyMap())
}
