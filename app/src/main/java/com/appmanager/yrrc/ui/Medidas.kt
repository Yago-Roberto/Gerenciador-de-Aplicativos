// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import android.app.usage.NetworkStats
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Memoria
import com.appmanager.yrrc.data.Semana
import com.appmanager.yrrc.data.Trafego
import com.appmanager.yrrc.data.Uso
import com.appmanager.yrrc.ui.common.Abas
import com.appmanager.yrrc.ui.common.Cartao
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Pilula
import com.appmanager.yrrc.ui.common.RotuloSecao
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ---------- memória ---------- */

@Composable
fun TelaMemoria(vm: AppsVM) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var aba by rememberSaveable { mutableIntStateOf(0) }
    val m = lido(vm, "memoria", vm.apps) { c -> if (vm.apps.isEmpty()) null else Memoria.ler(c, vm.apps.map { it.pacote }) }
    val liberado = m?.disco?.partes != null
    // Sem o acesso a uso só dá para saber o tamanho do APK
    val maiores = remember(m, vm.apps) { vm.apps.map { it to (m?.apps?.get(it.pacote)?.total ?: it.tamanho) }.sortedByDescending { it.second } }
    val caches = remember(m, vm.apps) { vm.apps.mapNotNull { a -> m?.apps?.get(a.pacote)?.cache?.takeIf { it >= 100_000 }?.let { a to it } }.sortedByDescending { it.second } }
    val parados = remember(m, vm.apps) { if (m == null) emptyList() else Memoria.parados(vm.apps.filter { !it.sistema }, m.ultimaVez, System.currentTimeMillis()) }
    TelaDupla(vm, "Memória", null, resumo = {
        if (m != null) {
            item {
                val c = coresGrafico()
                val d = m.disco
                Cartao(Modifier.padding(top = 4.dp)) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        NumeroGrande(tamanho(ctx, d.usado), "de ${tamanho(ctx, d.total)} em uso")
                        Spacer(Modifier.height(14.dp))
                        val p = d.partes
                        if (p == null) BarraPartes(listOf(d.usado to c.azul), d.total)
                        else {
                            BarraPartes(listOf(p.apps to c.azul, p.dados to c.laranja, p.cache to c.verde, p.midia to c.roxo, d.outros to c.cinza), d.total)
                            Spacer(Modifier.height(10.dp))
                            ItemLegenda(c.azul, "Aplicativos", tamanho(ctx, p.apps))
                            ItemLegenda(c.laranja, "Dados dos apps", tamanho(ctx, p.dados))
                            ItemLegenda(c.verde, "Cache", tamanho(ctx, p.cache))
                            ItemLegenda(c.roxo, "Fotos, vídeos e áudio", tamanho(ctx, p.midia))
                            ItemLegenda(c.cinza, "Sistema e outros", tamanho(ctx, d.outros))
                        }
                    }
                }
            }
            if (!liberado) item { Cartao(Modifier.padding(top = 12.dp)) { Column(Modifier.padding(vertical = 10.dp)) { PedirAcesso("Dados, cache e apps sem uso") } } }
            item {
                Cartao(Modifier.padding(top = 12.dp, bottom = 12.dp)) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        // Com a letra grande o valor desce para a linha de baixo
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Memória RAM", Modifier.padding(end = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
                            Text("${tamanho(ctx, m.ramUsada)} de ${tamanho(ctx, m.ramTotal)} em uso", fontSize = 13.5.sp, color = cs.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(11.dp))
                        BarraMedida(m.ramUsada.toFloat() / m.ramTotal.coerceAtLeast(1), 11.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("O Android só mostra o total da RAM. Quanto cada app usa ele não informa a outros apps.", fontSize = 12.5.sp, lineHeight = 17.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }, lista = {
        if (m == null) return@TelaDupla
        item {
            LazyRow(Modifier.padding(top = 4.dp, bottom = 12.dp), contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(listOf("Maiores", "Cache", "Sem uso")) { i, t -> Pilula(t, aba == i) { aba = i } }
            }
        }
        when {
            aba == 0 -> medidas(maiores.take(MOSTRA), { tamanho(ctx, it) }) { vm.ir(Tela.Detalhes(it.pacote)) }
            !liberado -> item { Vazio(G.Relogio, "Falta o acesso a uso", "Com ele aparecem o cache de cada app e os que você não abre há um mês.") }
            aba == 1 -> {
                if (caches.isEmpty()) item { Vazio(G.Memoria, "Nenhum cache para limpar", "") }
                // O cache só sai pela página do app no sistema: é ela que se abre
                medidas(caches.take(MOSTRA), { tamanho(ctx, it) }) { infoDoSistema(ctx, it.pacote) }
                if (caches.isNotEmpty()) item { Nota("Toque num app e, em Armazenamento, limpe o cache. O Android não deixa outro app fazer isso.") }
            }
            else -> {
                if (parados.isEmpty()) item { Vazio(G.Check, "Nenhum app parado", "Você abriu todos os seus apps nos últimos 30 dias.") }
                itensCartao(parados, { it.first.pacote }, 72.dp) { (a, u) ->
                    LinhaMedida(a.pacote, a.nome, tamanho(ctx, m.apps[a.pacote]?.total ?: a.tamanho), null, if (u == null) "Sem registro de uso no último ano" else "Aberto por último: ${dataCurta(u)}") { vm.ir(Tela.Detalhes(a.pacote)) }
                }
            }
        }
    })
}

/** Uma lista de comparação só ajuda até certo ponto; os menores não mudam nada. */
private const val MOSTRA = 60

private fun LazyListScope.medidas(lista: List<Pair<App, Long>>, valor: (Long) -> String, aoTocar: (App) -> Unit) {
    val maior = lista.firstOrNull()?.second?.coerceAtLeast(1) ?: return
    itensCartao(lista, { it.first.pacote }, 72.dp) { (a, v) -> LinhaMedida(a.pacote, a.nome, valor(v), v.toFloat() / maior) { aoTocar(a) } }
}

/* ---------- tempo de tela e internet ---------- */

@Composable
fun TelaUso(vm: AppsVM) {
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var dia by rememberSaveable { mutableIntStateOf(Uso.DIAS - 1) }
    val ctx = LocalContext.current
    // Pergunta de novo toda vez que a tela volta, junto com os dados
    val acesso = lido(vm, "acesso") { Uso.liberado(it) }
    val semana = lido(vm, "semana") { Uso.semana(it) }
    val rede = lido(vm, "internet") { Uso.internet(it) }
    TelaDupla(vm, "Uso dos apps", null, resumo = {
        if (acesso == false) { item { Cartao(Modifier.padding(top = 4.dp)) { Column(Modifier.padding(vertical = 14.dp)) { PedirAcesso("Tempo de tela e internet de cada app") } } }; return@TelaDupla }
        item { Abas(listOf("Tempo de tela", "Internet"), aba, Modifier.padding(horizontal = 12.dp).padding(top = 4.dp, bottom = 12.dp)) { aba = it } }
        if (aba == 0 && semana != null) item { GraficoDias(semana, dia) { dia = it } }
        if (aba == 1 && rede != null) item { ResumoRede(rede) }
    }, lista = {
        if (acesso == false) return@TelaDupla
        if (aba == 0 && semana != null) {
            val doDia = semana.apps.map { (p, t) -> p to t[dia] }.filter { it.second >= 60_000 }.sortedByDescending { it.second }
            item { RotuloSecao("Por app") }
            if (doDia.isEmpty()) item { Vazio(G.Relogio, "Nada neste dia", "O Android guarda o tempo de tela por poucos dias.") }
            val maior = doDia.firstOrNull()?.second ?: 1L
            itensCartao(doDia, { it.first }, 72.dp) { (p, t) ->
                val a = vm.app(p)
                LinhaMedida(p, a?.nome ?: p, duracao(t), t.toFloat() / maior) { if (a != null) vm.ir(Tela.Detalhes(p)) }
            }
            if (doDia.isNotEmpty()) item { Nota("Sem contar a tela inicial nem os apps com menos de um minuto.") }
        }
        if (aba == 1 && rede != null) {
            item { RotuloSecao("Por app") }
            if (rede.isEmpty()) item { Vazio(G.Ondas, "Nenhum uso de internet", "Nada passou pelo Wi-Fi nem pelos dados móveis nos últimos 7 dias.") }
            val maior = rede.firstOrNull()?.total ?: 1L
            itensCartao(rede.take(MOSTRA), { it.uid }, 72.dp) { r ->
                val dono = donoDe(vm, r.uid)
                LinhaMedida(dono.pacote, dono.nome, tamanho(ctx, r.total), r.total.toFloat() / maior) { dono.pacote?.let { vm.ir(Tela.Detalhes(it)) } }
            }
        }
    })
}

@Composable
private fun GraficoDias(s: Semana, dia: Int, aoTocar: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val lingua = Locale.getDefault()
    val colunas = remember(s, lingua) {
        val curto = SimpleDateFormat("EEE", lingua)
        s.dias.indices.map { i ->
            val hoje = i == s.dias.lastIndex
            val t = s.total(i)
            Coluna(t, if (hoje) "hoje" else curto.format(Date(s.dias[i])).removeSuffix("."), "${nomeDoDia(s.dias[i], i)}: ${duracao(t)}")
        }
    }
    Cartao {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp)) {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text(nomeDoDia(s.dias[dia], dia), fontSize = 14.sp, color = cs.onSurfaceVariant)
                Text(duracao(s.total(dia)), fontSize = 28.sp, lineHeight = 34.sp, color = cs.onBackground)
                Text("Média de ${duracao(s.media())} por dia", fontSize = 14.sp, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            Colunas(colunas, dia, aoTocar = aoTocar)
        }
    }
}

private fun nomeDoDia(ms: Long, i: Int): String =
    if (i == Uso.DIAS - 1) "Hoje" else SimpleDateFormat("EEEE, d 'de' MMMM", Locale.getDefault()).format(Date(ms)).replaceFirstChar { it.uppercase() }

@Composable
private fun ResumoRede(rede: List<Trafego>) {
    val ctx = LocalContext.current
    val c = coresGrafico()
    val wifi = rede.sumOf { it.wifi }
    val movel = rede.sumOf { it.movel }
    Cartao {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            NumeroGrande(tamanho(ctx, wifi + movel), "nos últimos 7 dias")
            Spacer(Modifier.height(14.dp))
            BarraPartes(listOf(wifi to c.azul, movel to c.laranja), wifi + movel)
            Spacer(Modifier.height(10.dp))
            ItemLegenda(c.azul, "Wi-Fi", tamanho(ctx, wifi))
            ItemLegenda(c.laranja, "Dados móveis", tamanho(ctx, movel))
        }
    }
}

private class Dono(val nome: String, val pacote: String?)

/** De quem é um número de usuário do Android. Apps do mesmo desenvolvedor podem dividir um só. */
private fun donoDe(vm: AppsVM, uid: Int): Dono = when {
    uid == NetworkStats.Bucket.UID_REMOVED -> Dono("Apps desinstalados", null)
    uid == NetworkStats.Bucket.UID_TETHERING -> Dono("Roteador Wi-Fi e USB", null)
    uid < 10_000 -> Dono("Sistema Android", null)
    else -> {
        val meus = vm.apps.filter { it.uid == uid }
        val a = meus.firstOrNull { !it.sistema } ?: meus.firstOrNull()
        when { a == null -> Dono("Outro usuário ou app removido", null); meus.size == 1 -> Dono(a.nome, a.pacote); else -> Dono("${a.nome} e mais ${meus.size - 1}", a.pacote) }
    }
}
