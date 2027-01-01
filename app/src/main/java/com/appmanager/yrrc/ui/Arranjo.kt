// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.tema.yrrc.valores.Regras
import kotlinx.coroutines.flow.map

/**
 * Dobra da tela, medida na janela. [vertical]: desce pelo meio, como a lombada de um livro.
 * [meioAberta]: o aparelho está meio aberto e a dobra separa a tela em duas partes.
 */
data class Dobra(val vertical: Boolean, val meioAberta: Boolean, val inicio: Dp, val fim: Dp)

enum class Arranjo(val dividido: Boolean) {
    /** Uma tela por vez, com a barra em pílula embaixo. Também no celular deitado, como na Galeria. */
    CELULAR(false),
    /** Tipo flip meio aberto: uma tela por vez, e os detalhes se dividem na dobra. */
    FLIP(false),
    /** Dobrável aberto: abas na coluna da esquerda, uma página para cada tela, e as de dentro empurram as de fora para a esquerda. */
    LIVRO(true),
    /** Tablet deitado ou em pé: abas na coluna da esquerda e a lista sempre ao lado dela. */
    TABLET(true),
    /** Dobrável grande meio aberto na mesa: os detalhes na parte de pé e a lista na de baixo. */
    MESA(true),
}

/** Largura da coluna de abas na lateral, usada em tela média ou maior e no dobrável na mesa. */
val TRILHO = 92.dp

fun arranjo(largura: Dp, altura: Dp, dobra: Dobra?): Arranjo {
    if (dobra != null && dobra.meioAberta && !dobra.vertical && dobra.inicio >= 240.dp && altura - dobra.fim >= 300.dp)
        return if (largura >= 600.dp) Arranjo.MESA else Arranjo.FLIP
    val emPe = altura >= largura * 1.3f
    return when {
        // Celular deitado: uma tela por vez e a barra em pílula embaixo, centrada, como na Galeria
        altura < 600.dp -> Arranjo.CELULAR
        largura >= 1000.dp || emPe && largura >= 700.dp -> Arranjo.TABLET
        !emPe && largura >= 600.dp -> Arranjo.LIVRO
        else -> Arranjo.CELULAR
    }
}

/**
 * Largura da parte da esquerda e do vão até a da direita, descontada a coluna de abas ([TRILHO]) que fica à esquerda
 * de tudo. No tablet, 42% da largura de 600 a 959 dp e 38% a partir de 960 dp; no dobrável, metade, seguindo a dobra
 * se ela desce perto do meio (https://developer.samsung.com/one-ui/largescreen-and-foldable/intro.html).
 */
fun esquerda(arranjo: Arranjo, largura: Dp, dobra: Dobra?): Pair<Dp, Dp> {
    val resto = largura - TRILHO
    return when (arranjo) {
        Arranjo.TABLET -> resto * Regras.primeiroPainel(resto.value, dobravel = false) to 0.dp
        else -> if (dobra != null && dobra.vertical && dobra.inicio >= largura * 0.35f && dobra.fim <= largura * 0.65f)
            (dobra.inicio - TRILHO) to dobra.fim - dobra.inicio
        else resto / 2 to 0.dp
    }
}

/** O que cada parte mostra: o nível na pilha e a tela. [desliza]: a lista saiu para dar lugar à tela anterior. */
data class Partes(val esquerda: Pair<Int, Tela>, val direita: Pair<Int, Tela>?, val desliza: Boolean)

/**
 * Divide a [pilha] em duas partes. A da esquerda é a lista, ou a pesquisa; a da direita, a tela de cima. Sem nenhuma
 * aberta, a direita mostra a [sozinha], que é a primeira da lista. No dobrável aberto, uma tela dentro de outra
 * empurra a lista para fora: ficam as duas lado a lado.
 */
fun partes(arranjo: Arranjo, pilha: List<Tela>, sozinha: Tela?): Partes {
    val i = pilha.indexOfLast { it.naLista }.coerceAtLeast(0)
    val dentro = pilha.size - 1 - i
    if (dentro == 0) return Partes(i + 1 to pilha[i], sozinha?.let { i + 2 to it }, false)
    val desliza = arranjo == Arranjo.LIVRO && dentro >= 2
    val esquerda = if (desliza) pilha.size - 1 to pilha[pilha.size - 2] else i + 1 to pilha[i]
    return Partes(esquerda, pilha.size to pilha.last(), desliza)
}

/** A dobra do aparelho tipo flip que está meio aberto; nulo em todos os outros casos. */
val LocalMeiaDobra = staticCompositionLocalOf<Dobra?> { null }

/** A tela aberta a partir da lista, para a lista destacar de onde ela veio. Nula com uma tela por vez. */
val LocalEscolhida = staticCompositionLocalOf<Tela?> { null }

/** A dobra da janela, ou nulo nos aparelhos sem dobra. */
@Composable
fun dobraAtual(): Dobra? {
    val tela = LocalActivity.current ?: return null
    val achada by remember(tela) {
        WindowInfoTracker.getOrCreate(tela).windowLayoutInfo(tela)
            .map { info -> info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() }
    }.collectAsState(null)
    val d = achada ?: return null
    val vertical = d.orientation == FoldingFeature.Orientation.VERTICAL
    return with(LocalDensity.current) {
        if (vertical) Dobra(true, d.isSeparating, d.bounds.left.toDp(), d.bounds.right.toDp())
        else Dobra(false, d.isSeparating, d.bounds.top.toDp(), d.bounds.bottom.toDp())
    }
}
