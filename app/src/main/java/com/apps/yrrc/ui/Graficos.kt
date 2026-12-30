// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.yrrc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.yrrc.ui.common.G

/**
 * Cores dos gráficos, conferidas para quem não distingue bem as cores e para o contraste com o bloco nos dois temas.
 * O texto nunca usa a cor da barra: quem liga um ao outro é a bolinha da legenda.
 */
class CoresGrafico(val azul: Color, val laranja: Color, val verde: Color, val roxo: Color, val cinza: Color, val trilha: Color, val apagado: Color)

private val CLARO = CoresGrafico(Color(0xFF257DE0), Color(0xFFF47230), Color(0xFF00B894), Color(0xFF6A4CE2), Color(0xFFB9B9BF), Color(0xFFE2E2E4), Color(0xFFA9CBF3))
private val ESCURO = CoresGrafico(Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888), Color(0xFF9887EF), Color(0xFF6C6C73), Color(0xFF3A3A3C), Color(0xFF33496B))

@Composable
fun coresGrafico() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) ESCURO else CLARO

/** Número grande com a unidade do lado, como "142 GB de 256 GB em uso". */
@Composable
fun NumeroGrande(numero: String, resto: String) {
    val cs = MaterialTheme.colorScheme
    Row {
        Text(numero, Modifier.alignByBaseline(), fontSize = 32.sp, color = cs.onBackground, maxLines = 1)
        Spacer(Modifier.width(9.dp))
        Text(resto, Modifier.alignByBaseline(), fontSize = 14.sp, color = cs.onSurfaceVariant, maxLines = 2)
    }
}

/** Barra dividida em partes, com um respiro entre elas. O que falta até o [total] fica na cor da trilha. */
@Composable
fun BarraPartes(partes: List<Pair<Long, Color>>, total: Long, modifier: Modifier = Modifier, altura: Dp = 11.dp) {
    val soma = partes.sumOf { it.first }
    val inteiro = maxOf(total, soma, 1).toFloat()
    Row(modifier.fillMaxWidth().height(altura).clip(RoundedCornerShape(altura / 2)).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        partes.filter { it.first > 0 }.forEach { (v, cor) -> Box(Modifier.weight((v / inteiro).coerceAtLeast(0.006f)).fillMaxHeight().background(cor)) }
        val resto = (inteiro - soma) / inteiro
        if (resto > 0.002f) Box(Modifier.weight(resto).fillMaxHeight().background(coresGrafico().trilha))
    }
}

@Composable
fun ItemLegenda(cor: Color, nome: String, valor: String) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(cor, CircleShape))
        Spacer(Modifier.width(11.dp))
        Text(nome, Modifier.weight(1f), fontSize = 15.sp, color = cs.onBackground)
        Text(valor, fontSize = 14.sp, color = cs.onSurfaceVariant)
    }
}

/** Barra fina de uma medida só, de 0 a 1. */
@Composable
fun BarraMedida(parte: Float, altura: Dp = 6.dp, trilha: Boolean = true, apagada: Boolean = false) {
    val c = coresGrafico()
    val f = RoundedCornerShape(altura / 2)
    Box(Modifier.fillMaxWidth().height(altura).then(if (trilha) Modifier.background(c.trilha, f) else Modifier).clearAndSetSemantics {}) {
        Box(Modifier.fillMaxWidth(parte.coerceIn(0.012f, 1f)).fillMaxHeight().background(if (apagada) c.apagado else c.azul, f))
    }
}

/** Um app com o valor dele e a barra que o compara com o maior da lista. Sem [parte], o valor é uma data e não há barra. */
@Composable
fun LinhaMedida(pacote: String?, nome: String, valor: String, parte: Float?, apoio: String? = null, aoTocar: (() -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().then(if (aoTocar != null) Modifier.clickable(onClick = aoTocar) else Modifier).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pacote != null) IconeApp(pacote, 42.dp) else BolaIcone(G.Ajustes, 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nome, Modifier.weight(1f), fontSize = 16.sp, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(10.dp))
                Text(valor, fontSize = 13.5.sp, color = cs.onSurfaceVariant, maxLines = 1)
            }
            if (apoio != null) Text(apoio, fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (parte != null) { Spacer(Modifier.height(6.dp)); BarraMedida(parte) }
        }
    }
}

/** Uma coluna do gráfico dos dias: o valor, o nome curto de baixo e o que o leitor de tela fala. */
class Coluna(val valor: Long, val rotulo: String, val texto: String, val fala: String)

/** Colunas dos dias, com a escolhida em destaque e o valor dela em cima. Tocar em qualquer altura da coluna escolhe o dia. */
@Composable
fun Colunas(colunas: List<Coluna>, escolhida: Int, modifier: Modifier = Modifier, aoTocar: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val c = coresGrafico()
    val maior = colunas.maxOf { it.valor }.coerceAtLeast(1)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(150.dp)) {
            colunas.forEachIndexed { i, x ->
                val sel = i == escolhida
                Column(
                    Modifier.weight(1f).fillMaxHeight().selectable(sel, interactionSource = null, indication = null, role = Role.Tab) { aoTocar(i) }.semantics { contentDescription = x.fala },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom,
                ) {
                    val parte = x.valor.toFloat() / maior
                    // O valor pode ser mais largo que a coluna: sai pelos lados em vez de quebrar
                    Box(Modifier.height(24.dp), contentAlignment = Alignment.BottomCenter) {
                        if (sel) Text(x.texto, Modifier.padding(bottom = 5.dp).larguraLivre(i, colunas.size).clearAndSetSemantics {}, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onBackground, maxLines = 1, softWrap = false)
                    }
                    if (x.valor > 0) Box(Modifier.width(22.dp).height((124.dp * parte).coerceAtLeast(3.dp)).background(if (sel) c.azul else c.apagado, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(cs.onBackground.copy(alpha = 0.14f)))
        Row(Modifier.fillMaxWidth().padding(top = 7.dp).clearAndSetSemantics {}) {
            colunas.forEachIndexed { i, x ->
                val sel = i == escolhida
                Text(x.rotulo, Modifier.weight(1f), fontSize = 12.5.sp, color = if (sel) cs.onBackground else cs.onSurfaceVariant, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

/** Deixa o texto passar da largura da coluna, puxado para dentro nas colunas das pontas. */
private fun Modifier.larguraLivre(i: Int, n: Int) = layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val larg = minOf(p.width, c.maxWidth)
    val sobra = p.width - larg
    layout(larg, p.height) { p.place(when (i) { 0 -> 0; n - 1 -> -sobra; else -> -sobra / 2 }, 0) }
}
