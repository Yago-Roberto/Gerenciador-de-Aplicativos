// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui.common

import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tema.yrrc.Desenho
import com.tema.yrrc.Icone
import com.tema.yrrc.Traco

/*
 * Ponte entre os ícones do app (o enum G, com os desenhos de Desenhos.kt) e o tema comum, que desenha qualquer
 * Desenho com o mesmo traço. Tema, componentes e vidro vêm do submódulo tema/.
 */

private val prontos = HashMap<G, Desenho>()

/** O ícone do app como Desenho do tema, com o nome que o leitor de tela fala. */
val G.desenho: Desenho
    get() = prontos.getOrPut(this) { Desenho(descricaoPadrao(this), Desenhos.tracos(this).map { Traco(it.d, it.espessura) }) }

/** Ícone do app, com os desenhos que estão em [Desenhos]. */
@Composable
fun Glyph(g: G, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) = Icone(g.desenho, modifier, tint, size)

/** Botão só de ícone, solto, com um ícone do app. Segurar mostra o nome. */
@Composable
fun BotaoIcone(g: G, aoTocar: () -> Unit, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onBackground,
               tamanho: Dp = 44.dp, descricao: String? = null) =
    com.tema.yrrc.BotaoIcone(g.desenho, aoTocar, modifier, tint, tamanho, nome = descricao ?: g.desenho.nome)

/** Nome falado pelo leitor de tela quando o botão não traz um próprio. */
fun descricaoPadrao(g: G): String = when (g) {
    G.Search -> "Pesquisar"; G.More -> "Mais opções"; G.Back -> "Voltar"
    G.Close -> "Fechar"; G.Check -> "Concluir"; G.Trash -> "Desinstalar"; G.Share -> "Compartilhar"
    G.Info -> "Informações"; G.ChevronDown -> "Recolher"; G.Ordenar -> "Opções da lista"; G.Copiar -> "Copiar"
    G.Salvar -> "Salvar"; G.Abrir -> "Abrir"; G.Extrair -> "Extrair"
    else -> g.name
}

fun Modifier.combinedClickableCompat(tocar: () -> Unit, segurar: () -> Unit): Modifier =
    this.combinedClickable(onClick = tocar, onLongClick = segurar)
