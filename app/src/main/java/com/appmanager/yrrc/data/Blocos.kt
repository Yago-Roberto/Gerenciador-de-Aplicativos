// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2027 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Um cartão da lista de apps. [nome] é o título de cima, sem a contagem (null no cartão único da ordem por tamanho);
 * [chave] não muda entre uma leitura e outra, para o grupo recolhido continuar recolhido.
 */
/** O app é todo em português: os nomes dos meses e dos dias também, mesmo com o aparelho em outra língua. */
val PORTUGUES: Locale = Locale.forLanguageTag("pt-BR")

class Bloco(val chave: String, val nome: String?, val apps: List<App>)

/** Período de uma data, do mais perto ao mais longe. [ano] só conta nos meses. */
sealed interface Periodo {
    data object Hoje : Periodo
    data object Ontem : Periodo
    data object EstaSemana : Periodo
    data class Mes(val ano: Int, val mes: Int) : Periodo
}

/** Em que período cai [ms], visto de [hoje]. Data no futuro, de relógio errado, conta como hoje. */
fun periodo(ms: Long, hoje: LocalDate, zona: ZoneId = ZoneId.systemDefault(), local: Locale = PORTUGUES): Periodo {
    val d = Instant.ofEpochMilli(ms).atZone(zona).toLocalDate()
    val inicioDaSemana = hoje.with(WeekFields.of(local).dayOfWeek(), 1)
    return when {
        !d.isBefore(hoje) -> Periodo.Hoje
        d == hoje.minusDays(1) -> Periodo.Ontem
        !d.isBefore(inicioDaSemana) -> Periodo.EstaSemana
        else -> Periodo.Mes(d.year, d.monthValue)
    }
}

/** "Hoje", "Ontem", "Esta semana", "Dezembro" ou, de outro ano, "Dezembro de 2025". */
fun nomeDoPeriodo(p: Periodo, hoje: LocalDate, local: Locale = PORTUGUES): String = when (p) {
    Periodo.Hoje -> "Hoje"
    Periodo.Ontem -> "Ontem"
    Periodo.EstaSemana -> "Esta semana"
    is Periodo.Mes -> {
        val mes = java.time.Month.of(p.mes).getDisplayName(TextStyle.FULL_STANDALONE, local).replaceFirstChar { it.titlecase(local) }
        if (p.ano == hoje.year) mes else "$mes de ${p.ano}"
    }
}

/** A letra do grupo na ordem por nome: sem acento, maiúscula; número e símbolo ficam em "#". */
fun letraDe(nome: String): String {
    val c = Normalizer.normalize(nome.trim().take(1), Normalizer.Form.NFD).firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/**
 * Separa a lista já filtrada e ordenada em cartões: por data na ordem de instalação ou de atualização, por letra na
 * ordem por nome e num cartão só na ordem por tamanho. Apps seguidos com a mesma chave vão juntos, então o sentido
 * da ordem é o da lista.
 */
fun agrupar(apps: List<App>, ordem: Ordem, hoje: LocalDate, zona: ZoneId = ZoneId.systemDefault(), local: Locale = PORTUGUES): List<Bloco> {
    if (apps.isEmpty()) return emptyList()
    if (ordem == Ordem.Tamanho) return listOf(Bloco("tamanho", null, apps))
    val chave: (App) -> String = when (ordem) {
        Ordem.Nome -> { a -> letraDe(a.nome) }
        Ordem.Instalacao -> { a -> periodo(a.instalado, hoje, zona, local).toString() }
        else -> { a -> periodo(a.atualizado, hoje, zona, local).toString() }
    }
    val nome: (App) -> String = when (ordem) {
        Ordem.Nome -> { a -> letraDe(a.nome) }
        Ordem.Instalacao -> { a -> nomeDoPeriodo(periodo(a.instalado, hoje, zona, local), hoje, local) }
        else -> { a -> nomeDoPeriodo(periodo(a.atualizado, hoje, zona, local), hoje, local) }
    }
    val grupos = mutableListOf<Bloco>()
    var atual = mutableListOf(apps[0])
    var k = chave(apps[0])
    for (a in apps.drop(1)) {
        val c = chave(a)
        if (c == k) atual.add(a) else {
            grupos.add(Bloco(k, nome(atual[0]), atual)); atual = mutableListOf(a); k = c
        }
    }
    grupos.add(Bloco(k, nome(atual[0]), atual))
    return grupos
}
