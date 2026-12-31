// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Filtro
import com.appmanager.yrrc.data.Ordem
import com.appmanager.yrrc.data.Uso
import com.appmanager.yrrc.ui.common.Acao
import com.appmanager.yrrc.ui.common.BarraAcoes
import com.appmanager.yrrc.ui.common.BarraPilula
import com.appmanager.yrrc.ui.common.BarraTopo
import com.appmanager.yrrc.ui.common.BotaoIcone
import com.appmanager.yrrc.ui.common.CabecalhoTitulo
import com.appmanager.yrrc.ui.common.Cartao
import com.appmanager.yrrc.ui.common.Dialogo
import com.appmanager.yrrc.ui.common.Divisoria
import com.appmanager.yrrc.ui.common.EspacoRolagem
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.appmanager.yrrc.ui.common.ItemBarra
import com.appmanager.yrrc.ui.common.ItemPilula
import com.appmanager.yrrc.ui.common.LinhaChave
import com.appmanager.yrrc.ui.common.LocalParte
import com.appmanager.yrrc.ui.common.LocalVidro
import com.appmanager.yrrc.ui.common.Marca
import com.appmanager.yrrc.ui.common.Menu
import com.appmanager.yrrc.ui.common.Pilula
import com.appmanager.yrrc.ui.common.Pontilhado
import com.appmanager.yrrc.ui.common.RotuloSecao
import com.appmanager.yrrc.ui.common.combinedClickableCompat
import com.appmanager.yrrc.ui.common.fonteVidro
import com.appmanager.yrrc.ui.common.margemLateral
import dev.chrisbanes.haze.rememberHazeState

/** Espaço no fim das listas para a barra de baixo. Com a coluna de ícones ao lado não há barra. */
@Composable
fun espacoPe(): Dp = if (LocalParte.current?.trilho == true) 40.dp else 130.dp

private val ICONE_LINHA = 46.dp
private val ICONE_GRADE = 54.dp

private val ABAS = listOf(ItemBarra(G.Pontos, "Apps"), ItemBarra(G.Ferramentas, "Ferramentas"))

/** Apps e Ferramentas numa coluna, para quando falta altura: celular deitado e dobrável na mesa. */
@Composable
fun Trilho(vm: AppsVM) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.width(TRILHO).fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        ABAS.forEachIndexed { i, x ->
            val sel = vm.aba == i
            ItemPilula(x.g, x.rotulo, sel, if (sel) cs.onBackground else cs.onSurfaceVariant, Modifier.fillMaxWidth(), Modifier.selectable(sel, role = Role.Tab) { vm.mudarAba(i) })
        }
    }
}

/** Tela inicial: Apps e Ferramentas na barra de vidro. */
@Composable
fun Inicio(vm: AppsVM) {
    val haze = rememberHazeState()
    CompositionLocalProvider(LocalVidro provides haze) {
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(vm.aba, transitionSpec = {
                val lado = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(280)) { lado * it / 8 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(220)) { -lado * it / 8 } + fadeOut(tween(140)))
            }, label = "abas") { aba ->
                if (aba == 0) AbaApps(vm) else AbaFerramentas(vm)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                val parte = LocalParte.current
                AnimatedVisibility(!vm.selecionando && parte?.trilho != true, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
                    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
                        BarraPilula(ABAS, vm.aba, vm::mudarAba, largItem = minOf(120.dp, ((parte?.largura ?: 400.dp) - 40.dp) / ABAS.size))
                    }
                }
                if (vm.selecionando) BarraSelecao(vm)
            }
        }
    }
}

@Composable
private fun AbaApps(vm: AppsVM) {
    val estado = rememberLazyListState()
    val lateral = margemLateral()
    val sel = rememberSelecionar(vm)
    val ctx = LocalContext.current
    var opcoes by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val visiveis = remember(vm.apps, Ajustes.filtro, Ajustes.ordem, Ajustes.decrescente) { vm.visiveis() }
    val iconePx = with(LocalDensity.current) { (if (Ajustes.grade) ICONE_GRADE else ICONE_LINHA).roundToPx() }
    LaunchedEffect(visiveis, iconePx) { vm.adiantarIcones(visiveis, iconePx) }
    val total = remember(vm.apps) { vm.apps.sumOf { it.tamanho } }
    if (opcoes) FolhaOpcoes { opcoes = false }
    val colunas = LocalParte.current?.colunas ?: 1
    // Um ícone a cada 90 dp mais ou menos: quatro no celular, mais na tela larga
    val naGrade = (larguraDaTela() / 90.dp).toInt().coerceIn(4, 9)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().fonteVidro(), state = estado, contentPadding = PaddingValues(start = lateral, end = lateral, bottom = espacoPe())) {
            item { CabecalhoTitulo(estado) }
            item {
                LazyRow(Modifier.padding(top = 2.dp, bottom = 8.dp), contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Filtro.entries) { f -> Pilula(f.rotulo, f == Ajustes.filtro) { Ajustes.filtro(f); vm.selecao.clear() } }
                }
            }
            if (visiveis.isEmpty() && !vm.carregando) item {
                Vazio(G.Pontos, if (Ajustes.filtro == Filtro.Desativados) "Nenhum app desativado" else "Nenhum app aqui", "Troque o filtro para ver os outros apps.")
            }
            if (Ajustes.grade) {
                items(visiveis.chunked(naGrade), key = { "g_" + it.first().pacote }) { linha ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                        linha.forEach { a -> CelulaApp(vm, a, sel, Modifier.weight(1f)) }
                        repeat(naGrade - linha.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else if (colunas > 1) {
                items(visiveis.chunked(colunas), key = { "c_" + it.first().pacote }) { linha ->
                    Row(Modifier.fillMaxWidth()) {
                        linha.forEach { a -> LinhaApp(vm, a, sel, Modifier.weight(1f)) }
                        repeat(colunas - linha.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                items(visiveis, key = { it.pacote }) { a -> LinhaApp(vm, a, sel, Modifier.animateItem()) }
            }
            item { EspacoRolagem(estado) }
        }
        if (vm.selecionando) TopoSelecao(vm, visiveis, estado)
        else BarraTopo(
            "Apps",
            if (vm.carregando) "" else "${contagem(vm.apps.size, "app", "apps")} · ${tamanho(ctx, total)}",
            estado, aoBuscar = { vm.ir(Tela.Pesquisa) },
            acoes = {
                BotaoIcone(G.Ordenar, { opcoes = true }, descricao = "Opções da lista")
                Box {
                    BotaoIcone(G.More, { menu = true })
                    Menu(menu, { menu = false }) {
                        if (visiveis.isNotEmpty()) DropdownMenuItem({ Text("Selecionar") }, { menu = false; vm.selecao.add(visiveis.first().pacote) })
                        DropdownMenuItem({ Text("Atualizar a lista") }, { menu = false; vm.recarregar() })
                        Pontilhado()
                        ItemConfiguracoes(vm) { menu = false }
                    }
                }
            },
        )
    }
}

/** Linha da lista: ícone, nome, versão e tamanho, e a data à direita. */
@Composable
fun LinhaApp(vm: AppsVM, a: App, sel: Selecionar, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val data = when (Ajustes.ordem) { Ordem.Instalacao -> a.instalado; else -> a.atualizado }
    val aberto = LocalEscolhida.current == Tela.Detalhes(a.pacote) && !vm.selecionando
    Row(
        // O destaque do app aberto ao lado fica para dentro da borda; o conteúdo não sai do lugar
        modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(22.dp)).background(if (aberto) cs.primaryContainer else Color.Transparent)
            .combinedClickableCompat({ sel.tocar(a) { vm.abrir(Tela.Detalhes(a.pacote)) } }, { sel.segurar(a) })
            .semantics { if (aberto) selected = true }.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val apoio = if (aberto) cs.onPrimaryContainer.copy(alpha = 0.75f) else cs.onSurfaceVariant
        if (vm.selecionando) { Marca(a.pacote in vm.selecao); Spacer(Modifier.width(14.dp)) }
        IconeApp(a.pacote, ICONE_LINHA)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(a.nome, fontSize = 17.sp, color = when { aberto -> cs.onPrimaryContainer; a.ativado -> cs.onBackground; else -> cs.onSurfaceVariant }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (Ajustes.mostrarPacote) a.pacote else remember(a) { "${a.versao} · ${tamanho(ctx, a.tamanho)}" + if (!a.ativado) " · Desativado" else "" },
                fontSize = 13.sp, color = apoio, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(remember(data, java.time.LocalDate.now()) { dataCurta(data) }, fontSize = 13.sp, color = apoio)
    }
}

@Composable
private fun CelulaApp(vm: AppsVM, a: App, sel: Selecionar, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(if (LocalEscolhida.current == Tela.Detalhes(a.pacote) && !vm.selecionando) cs.primaryContainer else Color.Transparent)
            .combinedClickableCompat({ sel.tocar(a) { vm.abrir(Tela.Detalhes(a.pacote)) } }, { sel.segurar(a) })
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            IconeApp(a.pacote, ICONE_GRADE)
            if (vm.selecionando) Marca(a.pacote in vm.selecao, Modifier.align(Alignment.TopEnd).padding(0.dp), tamanho = 20.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(a.nome, fontSize = 13.sp, color = cs.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 16.sp)
    }
}

/** "Hoje", "Ontem" ou a data curta. */
fun dataCurta(ms: Long): String {
    val dia = 24L * 3600 * 1000
    val agora = java.util.Calendar.getInstance()
    val hoje = agora.apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
    return when {
        ms >= hoje -> "Hoje"
        ms >= hoje - dia -> "Ontem"
        else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(java.util.Date(ms))
    }
}

/** Opções da lista: grade ou lista, ordem e o que mostrar embaixo do nome. */
@Composable
private fun FolhaOpcoes(aoFechar: () -> Unit) {
    Folha(aoFechar, "Opções") {
        RotuloSecao("Visualização")
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to (G.Lista to "Lista"), true to (G.Grade to "Grade")).forEach { (grade, par) ->
                BlocoEscolha(par.first, par.second, Ajustes.grade == grade, Modifier.weight(1f)) { Ajustes.grade(grade) }
            }
        }
        RotuloSecao("Ordenar por")
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Ordem.Nome to G.Lista, Ordem.Instalacao to G.Instalar, Ordem.Atualizacao to G.Relogio, Ordem.Tamanho to G.Arquivo).forEach { (o, g) ->
                BlocoEscolha(g, o.rotulo, Ajustes.ordem == o, Modifier.weight(1f)) {
                    if (Ajustes.ordem == o) Ajustes.decrescente(!Ajustes.decrescente)
                    else { Ajustes.ordem(o); Ajustes.decrescente(o != Ordem.Nome) }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.padding(horizontal = 12.dp)) {
            LinhaChave("Ordem decrescente", when (Ajustes.ordem) {
                Ordem.Nome -> "De Z a A"; Ordem.Tamanho -> "Os maiores primeiro"; else -> "Os mais recentes primeiro"
            }, Ajustes.decrescente) { Ajustes.decrescente(it) }
        }
        Box(Modifier.padding(horizontal = 12.dp)) {
            LinhaChave("Mostrar nome do pacote", "No lugar da versão e do tamanho", Ajustes.mostrarPacote) { Ajustes.mostrarPacote(it) }
        }
        Text("Usuário, Sistema e Todos ficam nos filtros da lista.", Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BlocoEscolha(g: G, t: String, escolhido: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val fundo = if (escolhido) cs.primaryContainer else cs.surfaceContainerHigh
    val frente = if (escolhido) cs.onPrimaryContainer else cs.onBackground
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(fundo).clickable(onClick = aoTocar).padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Glyph(g, frente, size = 24.dp)
        Spacer(Modifier.height(6.dp))
        Text(t, fontSize = 13.sp, color = frente, fontWeight = if (escolhido) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

/** Barra de ações da seleção: Extrair, Compartilhar, Desinstalar. */
@Composable
fun BarraSelecao(vm: AppsVM) {
    val ctx = LocalContext.current
    val extrair = rememberExtrair { vm.selecao.clear() }
    val compartilhar = rememberCompartilhar()
    var confirmar by remember { mutableStateOf(false) }
    val apps = vm.selecionados()
    val removiveis = apps.filter { !it.sistema || it.sistemaAtualizado }
    if (confirmar) {
        Dialogo(
            onDismissRequest = { confirmar = false },
            title = { Text(if (removiveis.size == 1) "Desinstalar ${removiveis[0].nome}?" else "Desinstalar ${removiveis.size} apps?") },
            text = { Text("O Android pede a confirmação de cada app, um depois do outro.") },
            dismissButton = { TextButton({ confirmar = false }) { Text("Cancelar") } },
            confirmButton = {
                TextButton({ confirmar = false; removiveis.forEach { desinstalar(ctx, it) }; vm.selecao.clear() }) {
                    Text("Desinstalar", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
    BarraAcoes(
        listOf(
            Acao(G.Extrair, "Extrair") { extrair(apps) },
            Acao(G.Share, "Compartilhar") { compartilhar(apps) },
            Acao(G.Trash, "Desinstalar", ativa = removiveis.isNotEmpty()) { confirmar = true },
        ),
        Modifier.navigationBarsPadding().padding(bottom = 12.dp),
    )
}

/** Entrada das configurações, nos três pontos de Apps e de Ferramentas. */
@Composable
fun ItemConfiguracoes(vm: AppsVM, fechar: () -> Unit) = DropdownMenuItem({ Text("Configurações") }, { fechar(); vm.abrir(Tela.Ajustes) })

@Composable
fun TelaAjustes(vm: AppsVM) {
    val estado = rememberLazyListState()
    val ctx = LocalContext.current
    val escolherPasta = rememberEscolherPasta()
    val acesso = lido(vm, "acesso") { Uso.liberado(it) } == true
    LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = 40.dp)) {
        item { CabecalhoTitulo(estado) }
        item {
            Cartao {
                Column(Modifier.padding(vertical = 6.dp)) {
                    LinhaAjuste("Pasta dos APKs extraídos", nomePasta(Ajustes.pasta) ?: "Escolhida na primeira vez que você extrair") { escolherPasta() }
                    Divisoria(24.dp)
                    LinhaAjuste("Acesso a uso", if (acesso) "Liberado: mostra tempo de tela, internet, dados e cache" else "Libere para ver tempo de tela, internet, dados e cache de cada app") { abrirAcessoUso(ctx) }
                }
            }
        }
        item { RotuloSecao("Sobre") }
        item {
            Cartao {
                Column(Modifier.padding(vertical = 6.dp)) {
                    val versao = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
                    LinhaAjuste("Gerenciador de Aplicativos $versao", "Código aberto, GPL-3.0 ou posterior. Sem internet e sem root.") {}
                    Divisoria(24.dp)
                    LinhaAjuste("Licenças", "Do app e das bibliotecas que ele usa") { vm.ir(Tela.Licencas) }
                }
            }
        }
        item { EspacoRolagem(estado) }
    }
    BarraTopo("Configurações", null, estado, aoVoltar = { vm.voltar() })
}

@Composable
private fun LinhaAjuste(t: String, apoio: String, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(horizontal = 24.dp, vertical = 14.dp)) {
        Text(t, fontSize = 17.sp, color = cs.onBackground)
        Text(apoio, fontSize = 13.sp, color = cs.onSurfaceVariant)
    }
}
