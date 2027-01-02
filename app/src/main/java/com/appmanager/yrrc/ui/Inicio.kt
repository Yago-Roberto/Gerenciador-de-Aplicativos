// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import com.tema.yrrc.tamanhoJanela
import com.tema.yrrc.valores.Regras
import android.net.Uri
import android.content.Intent
import com.tema.yrrc.TelaSobre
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
import com.appmanager.yrrc.data.Periodo
import com.appmanager.yrrc.data.agrupar
import com.appmanager.yrrc.data.periodo
import com.tema.yrrc.BotaoVoltarAoTopo
import com.tema.yrrc.LocalCorDoTitulo
import com.tema.yrrc.TituloGrupo
import com.tema.yrrc.acimaDaBarra
import com.tema.yrrc.escuro
import com.tema.yrrc.pedacoDeCartao
import com.tema.yrrc.somePeloPe
import com.tema.yrrc.valores.Medidas
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.takeOrElse
import java.time.LocalDate
import com.tema.yrrc.Acao
import com.tema.yrrc.AcaoTopo
import com.tema.yrrc.Icones
import com.tema.yrrc.ItemDeMenu
import com.tema.yrrc.LinhaRadio
import com.tema.yrrc.espacoDaBarra
import com.tema.yrrc.noPe
import com.tema.yrrc.rememberListaComCabecalho
import com.tema.yrrc.valores.Cores
import com.appmanager.yrrc.ui.common.desenho
import com.tema.yrrc.BarraAcoes
import com.tema.yrrc.BarraPilula
import com.tema.yrrc.BarraTopo
import com.appmanager.yrrc.ui.common.BotaoIcone
import com.tema.yrrc.CabecalhoTitulo
import com.tema.yrrc.Cartao
import com.tema.yrrc.Dialogo
import com.tema.yrrc.Divisoria
import com.tema.yrrc.EspacoRolagem
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.tema.yrrc.ItemBarra
import com.tema.yrrc.TrilhoDeAbas
import com.tema.yrrc.LinhaChave
import com.tema.yrrc.LocalParte
import com.tema.yrrc.LocalVidro
import com.tema.yrrc.Marca
import com.tema.yrrc.Menu
import com.tema.yrrc.Pilula
import com.tema.yrrc.Pontilhado
import com.tema.yrrc.RotuloSecao
import com.appmanager.yrrc.ui.common.combinedClickableCompat
import com.tema.yrrc.fonteVidro
import com.tema.yrrc.margemLateral
import dev.chrisbanes.haze.rememberHazeState

/** Espaço no fim das listas para a barra de baixo. Com a coluna de ícones ao lado não há barra. */
@Composable
fun espacoPe(): Dp = if (LocalParte.current?.trilho == true) 40.dp else espacoDaBarra()

private val ICONE_LINHA = 42.dp
private val ICONE_GRADE = 54.dp

// Abas só com texto (https://developer.samsung.com/one-ui/comp/bottom-navigation.html)
// Apps fica com a grade, que antes era de Ferramentas; Ferramentas ganha a maleta
private val ABAS = listOf(ItemBarra(G.Ferramentas.desenho, "Apps"), ItemBarra(G.Maleta.desenho, "Ferramentas"))

/** Apps e Ferramentas numa coluna, em tela média ou maior e no dobrável na mesa. O celular fica com a barra embaixo. */
@Composable
fun Trilho(vm: AppsVM) {
    TrilhoDeAbas(ABAS, vm.aba, vm::mudarAba, Modifier.width(TRILHO).fillMaxHeight().statusBarsPadding().navigationBarsPadding())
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
                    Box(Modifier.fillMaxWidth().noPe(), contentAlignment = Alignment.Center) {
                        BarraPilula(ABAS, vm.aba, vm::mudarAba)
                    }
                }
                if (vm.selecionando) BarraSelecao(vm)
            }
        }
    }
}

@Composable
private fun AbaApps(vm: AppsVM) {
    val estado = rememberListaComCabecalho("apps")
    val lateral = margemLateral()
    val sel = rememberSelecionar(vm)
    val ctx = LocalContext.current
    var opcoes by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val visiveis = remember(vm.apps, Ajustes.filtro, Ajustes.ordem, Ajustes.decrescente) { vm.visiveis() }
    val iconePx = with(LocalDensity.current) { (if (Ajustes.grade) ICONE_GRADE else ICONE_LINHA).roundToPx() }
    LaunchedEffect(visiveis, iconePx) { vm.adiantarIcones(visiveis, iconePx) }
    // O número do topo acompanha o filtro
    val total = remember(visiveis) { visiveis.sumOf { it.tamanho } }
    if (opcoes) FolhaOpcoes { opcoes = false }
    val colunas = LocalParte.current?.colunas ?: 1
    // Um ícone a cada 90 dp mais ou menos: quatro no celular, mais na tela larga
    val naGrade = (larguraDaTela() / 90.dp).toInt().coerceIn(4, 9)

    val blocos = remember(visiveis, Ajustes.ordem) { agrupar(visiveis, Ajustes.ordem, LocalDate.now()) }
    val recolhidos = remember { mutableStateListOf<String>() }
    // Celular deitado: o topo fica só com os botões, e os filtros sobem para a mesma linha, à esquerda
    val janela = tamanhoJanela()
    val deitado = LocalParte.current == null && with(LocalDensity.current) {
        Regras.soBotoesNoTopo(janela.width.toDp().value, janela.height.toDp().value, false)
    }
    // Ao começar a seleção, o título já aparece recolhido, como no concept
    LaunchedEffect(vm.selecionando) {
        if (vm.selecionando && estado.firstVisibleItemIndex == 0) estado.animateScrollToItem(1)
    }
    val filtros: @Composable (Modifier) -> Unit = { m ->
        // Filtros lado a lado, sem espaço: a folga de cada um deixa os textos a 28 dp, como na Galeria
        LazyRow(m, contentPadding = PaddingValues(horizontal = Medidas.CARTAO_BORDA.dp)) {
            items(Filtro.entries) { f -> Pilula(f.rotulo, f == Ajustes.filtro) { Ajustes.filtro(f); vm.selecao.clear() } }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().fonteVidro().somePeloPe(), state = estado, contentPadding = PaddingValues(start = lateral, end = lateral, bottom = espacoPe())) {
            item { CabecalhoTitulo() }
            if (!deitado) item { filtros(Modifier.padding(top = 2.dp, bottom = 2.dp)) }
            if (visiveis.isEmpty() && !vm.carregando) item {
                Vazio(G.Pontos, if (Ajustes.filtro == Filtro.Desativados) "Nenhum app desativado" else "Nenhum app aqui", "Troque o filtro para ver os outros apps.")
            }
            blocos.forEachIndexed { n, b ->
                val chave = "${n}_${b.chave}"
                val aberto = chave !in recolhidos
                if (b.nome != null) item(key = "t_$chave") {
                    TituloGrupo("${b.nome} · ${contagem(b.apps.size, "app", "apps")}", aberto, {
                        if (aberto) recolhidos.add(chave) else recolhidos.remove(chave)
                    }, Modifier.animateItem())
                } else item(key = "e_$chave") { Spacer(Modifier.height(8.dp)) }
                if (!aberto) return@forEachIndexed
                val porLinha = if (Ajustes.grade) naGrade else colunas
                val linhas = b.apps.chunked(porLinha)
                linhas.forEachIndexed { i, linha ->
                    val primeiro = i == 0
                    val ultimo = i == linhas.lastIndex
                    item(key = "l_" + linha.first().pacote) {
                        Box(Modifier.animateItem().pedacoDeCartao(primeiro, ultimo)) {
                            when {
                                Ajustes.grade -> Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)) {
                                    linha.forEach { a -> CelulaApp(vm, a, sel, Modifier.weight(1f)) }
                                    repeat(naGrade - linha.size) { Spacer(Modifier.weight(1f)) }
                                }
                                porLinha > 1 -> Row(Modifier.fillMaxWidth()) {
                                    linha.forEach { a -> LinhaApp(vm, a, sel, Modifier.weight(1f), dataDaLinha(a), !ultimo) }
                                    repeat(porLinha - linha.size) { Spacer(Modifier.weight(1f)) }
                                }
                                else -> LinhaApp(vm, linha[0], sel, data = dataDaLinha(linha[0]), divisoria = !ultimo)
                            }
                        }
                    }
                }
            }
            item { EspacoRolagem(estado) }
        }
        BotaoVoltarAoTopo(estado, Modifier.align(Alignment.BottomCenter).acimaDaBarra())
        if (vm.selecionando) TopoSelecao(vm, visiveis, estado)
        else BarraTopo(
            "Apps",
            if (vm.carregando) "" else "${contagem(visiveis.size, "app", "apps")} · ${tamanho(ctx, total)}",
            estado,
            acoes = listOf(AcaoTopo(Icones.Ordenar, { opcoes = true })),
            aoBuscar = { vm.ir(Tela.Pesquisa) },
            menu = listOfNotNull(
                if (visiveis.isNotEmpty()) ItemDeMenu("Selecionar") { vm.selecao.add(visiveis.first().pacote) } else null,
                ItemDeMenu("Atualizar a lista") { vm.recarregar() },
            ),
            fimDoMenu = itemConfiguracoes(vm),
        )
        if (deitado && !vm.selecionando) {
            Box(Modifier.statusBarsPadding().height(56.dp).fillMaxWidth(0.62f), contentAlignment = Alignment.CenterStart) { filtros(Modifier) }
        }
    }
}

/**
 * Linha da lista, dentro de um cartão: ícone de 42 dp a 18 dp da borda, nome, versão e tamanho, e a data à direita.
 * O app aberto ao lado ganha um fundo leve na cor viva, não mais o azul cheio. [divisoria] desenha a linha fina embaixo.
 */
@Composable
fun LinhaApp(vm: AppsVM, a: App, sel: Selecionar, modifier: Modifier = Modifier, data: String? = dataCurtaDe(a), divisoria: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val aberto = LocalEscolhida.current == Tela.Detalhes(a.pacote) && !vm.selecionando
    val viva = LocalCorDoTitulo.current.takeOrElse { cs.primary }
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 6.dp, vertical = 3.dp).clip(RoundedCornerShape(20.dp))
                .background(if (aberto) viva.copy(alpha = if (cs.escuro) 0.22f else 0.13f) else Color.Transparent)
                .combinedClickableCompat({ sel.tocar(a) { vm.abrir(Tela.Detalhes(a.pacote)) } }, { sel.segurar(a) })
                .semantics { if (aberto) selected = true }.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (vm.selecionando) { Marca(a.pacote in vm.selecao); Spacer(Modifier.width(14.dp)) }
            IconeApp(a.pacote, ICONE_LINHA)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(a.nome, fontSize = 18.sp, color = if (a.ativado) cs.onBackground else cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (Ajustes.mostrarPacote) a.pacote else remember(a) { "${a.versao} · ${tamanho(ctx, a.tamanho)}" + if (!a.ativado) " · Desativado" else "" },
                    fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (!data.isNullOrEmpty()) {
                Spacer(Modifier.width(10.dp))
                Text(data, fontSize = 13.sp, color = cs.onSurfaceVariant)
            }
        }
        if (divisoria) Box(Modifier.align(Alignment.BottomStart)) { Divisoria(if (vm.selecionando) 110.dp else 74.dp) }
    }
}

/** A data à direita, como antes: "Hoje", "Ontem" ou a data curta, da instalação ou da atualização conforme a ordem. */
fun dataCurtaDe(a: App): String = dataCurta(if (Ajustes.ordem == Ordem.Instalacao) a.instalado else a.atualizado)

/**
 * A data à direita dentro dos cartões por data: nada em Hoje e Ontem, que o título já diz; o dia da semana em
 * "Esta semana" e o dia e o mês nos meses. Nas ordens por nome e tamanho, a data curta de sempre.
 */
fun dataDaLinha(a: App): String? {
    if (Ajustes.ordem == Ordem.Nome || Ajustes.ordem == Ordem.Tamanho) return dataCurtaDe(a)
    val ms = if (Ajustes.ordem == Ordem.Instalacao) a.instalado else a.atualizado
    val d = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    return when (periodo(ms, LocalDate.now())) {
        Periodo.Hoje, Periodo.Ontem -> null
        Periodo.EstaSemana -> d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, com.appmanager.yrrc.data.PORTUGUES).lowercase()
        is Periodo.Mes -> java.time.format.DateTimeFormatter.ofPattern("dd/MM").format(d)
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
        else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, com.appmanager.yrrc.data.PORTUGUES).format(java.util.Date(ms))
    }
}

/**
 * Opções da lista, como o guia pede: "Exibir" (lista ou grade) e "Ordenar por" em botões de rádio. Tocar de novo na
 * ordem atual inverte o sentido. Por último, o que mostrar embaixo do nome.
 */
@Composable
private fun FolhaOpcoes(aoFechar: () -> Unit) {
    Folha(aoFechar, "Opções da lista") {
        RotuloSecao("Exibir")
        listOf(false to "Lista", true to "Grade").forEach { (grade, t) ->
            LinhaRadio(t, Ajustes.grade == grade) { Ajustes.grade(grade); aoFechar() }
        }
        RotuloSecao("Ordenar por")
        Ordem.entries.forEach { o ->
            val atual = Ajustes.ordem == o
            val sentido = when {
                !atual -> null
                o == Ordem.Nome -> if (Ajustes.decrescente) "De Z a A" else "De A a Z"
                o == Ordem.Tamanho -> if (Ajustes.decrescente) "Os maiores primeiro" else "Os menores primeiro"
                else -> if (Ajustes.decrescente) "Os mais recentes primeiro" else "Os mais antigos primeiro"
            }
            LinhaRadio(o.rotulo, atual, apoio = sentido) {
                if (atual) Ajustes.decrescente(!Ajustes.decrescente)
                else { Ajustes.ordem(o); Ajustes.decrescente(o != Ordem.Nome) }
                aoFechar()
            }
        }
        Spacer(Modifier.height(6.dp))
        LinhaChave("Mostrar nome do pacote", "No lugar da versão e do tamanho", Ajustes.mostrarPacote) { Ajustes.mostrarPacote(it) }
        Spacer(Modifier.height(8.dp))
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
            { confirmar = false },
            if (removiveis.size == 1) "Desinstalar ${removiveis[0].nome}?" else "Desinstalar ${removiveis.size} apps?",
            "Desinstalar", { confirmar = false; removiveis.forEach { desinstalar(ctx, it) }; vm.selecao.clear() },
            texto = "O Android pede a confirmação de cada app, um depois do outro.", perigo = true,
        )
    }
    Box(Modifier.fillMaxWidth().noPe(), contentAlignment = Alignment.Center) {
        BarraAcoes(
            listOf(
                Acao(G.Extrair.desenho, "Extrair") { extrair(apps) },
                Acao(G.Share.desenho, "Compartilhar") { compartilhar(apps) },
                Acao(G.Trash.desenho, "Desinstalar", ativa = removiveis.isNotEmpty()) { confirmar = true },
            ),
            visivel = vm.selecao.isNotEmpty(),
        )
    }
}

/** Entrada das configurações, por último nos três pontos de Apps e de Ferramentas. */
fun itemConfiguracoes(vm: AppsVM) = ItemDeMenu("Configurações") { vm.abrir(Tela.Ajustes) }

@Composable
fun TelaAjustes(vm: AppsVM) {
    val estado = rememberLazyListState()
    val ctx = LocalContext.current
    val escolherPasta = rememberEscolherPasta()
    val acesso = lido(vm, "acesso") { Uso.liberado(it) } == true
    LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = 40.dp)) {
        item { CabecalhoTitulo() }
        item {
            // O valor atual de cada ajuste fica na cor viva, como nas Configurações da Samsung
            Cartao {
                Column(Modifier.padding(vertical = 4.dp)) {
                    LinhaAjuste("Pasta dos APKs extraídos", nomePasta(Ajustes.pasta) ?: "Escolhida na primeira vez que você extrair", nomePasta(Ajustes.pasta) != null) { escolherPasta() }
                    Divisoria(18.dp)
                    LinhaAjuste("Acesso a uso", if (acesso) "Liberado" else "Não liberado", acesso) { abrirAcessoUso(ctx) }
                }
            }
        }
        item {
            Text("Com o acesso a uso, o app mostra tempo de tela, internet, dados e cache de cada app.",
                Modifier.fillMaxWidth().padding(horizontal = Medidas.TEXTO_BORDA.dp, vertical = 14.dp), fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        item {
            Cartao {
                Column(Modifier.padding(vertical = 4.dp)) { LinhaAjuste("Sobre o Gerenciador de Aplicativos", null) { vm.ir(Tela.Sobre) } }
            }
        }
        item { EspacoRolagem(estado) }
    }
    BarraTopo("Configurações", null, estado, aoVoltar = { vm.voltar() })
}

/** O Sobre padrão do Tema: fundo plano, só o nome, a versão e os botões de licenças e de código-fonte. */
@Composable
fun TelaSobreDoApp(vm: AppsVM) {
    val ctx = LocalContext.current
    val versao = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
    TelaSobre(
        "Gerenciador de Aplicativos", versao,
        aoVoltar = { vm.voltar() }, aoLicencas = { vm.ir(Tela.Licencas) },
        aoInformacoes = { infoDoSistema(ctx, ctx.packageName) },
        aoCodigo = {
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CODIGO_FONTE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { avisar(ctx, "Nenhum navegador para abrir o link") }
        },
    )
}

private const val CODIGO_FONTE = "https://github.com/Yago-Roberto/Gerenciador-de-Aplicativos"

@Composable
private fun LinhaAjuste(t: String, apoio: String?, valor: Boolean = false, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = aoTocar).padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.Center) {
        Text(t, fontSize = 18.sp, color = cs.onBackground)
        if (apoio != null) Text(apoio, fontSize = 13.sp, color = if (valor) LocalCorDoTitulo.current.takeOrElse { cs.primary } else cs.onSurfaceVariant)
    }
}
