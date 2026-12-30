// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

/** Uma barra das estatísticas, com os apps que ela conta. */
class Fatia(val rotulo: String, val apps: List<App>)

object Estatisticas {
    /** Quantas barras cabem antes de juntar as menores numa só. */
    const val BARRAS = 6

    /** Por versão do Android, da mais nova para a mais antiga; as mais antigas viram "13 ou menos". */
    fun porVersao(apps: List<App>, nivel: (App) -> Int, nome: (Int) -> String): List<Fatia> {
        val grupos = apps.groupBy(nivel).toSortedMap(reverseOrder())
        if (grupos.size <= BARRAS) return grupos.map { (n, l) -> Fatia(nome(n), l) }
        val inteiros = grupos.entries.take(BARRAS - 1)
        val resto = grupos.entries.drop(BARRAS - 1)
        return inteiros.map { (n, l) -> Fatia(nome(n), l) } + Fatia("${nome(resto.first().key)} ou menos", resto.flatMap { it.value })
    }

    /** Por um nome qualquer, do maior grupo para o menor; os que passam do limite viram "Outras". */
    fun porNome(apps: List<App>, nome: (App) -> String): List<Fatia> {
        val grupos = apps.groupBy(nome).entries.sortedWith(compareByDescending<Map.Entry<String, List<App>>> { it.value.size }.thenBy { it.key })
        if (grupos.size <= BARRAS) return grupos.map { Fatia(it.key, it.value) }
        return grupos.take(BARRAS - 1).map { Fatia(it.key, it.value) } + Fatia("Outras", grupos.drop(BARRAS - 1).flatMap { it.value })
    }
}
