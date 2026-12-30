// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import android.content.Context
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appmanager.yrrc.data.Acesso
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Arquivos
import com.appmanager.yrrc.data.Especial
import com.appmanager.yrrc.data.Estatisticas
import com.appmanager.yrrc.data.Fatia
import com.appmanager.yrrc.data.Grupo
import com.appmanager.yrrc.data.Pacotes
import com.appmanager.yrrc.data.Permissoes
import com.appmanager.yrrc.data.Uso
import com.appmanager.yrrc.ui.common.BarraTopo
import com.appmanager.yrrc.ui.common.BotaoIcone
import com.appmanager.yrrc.ui.common.CabecalhoTitulo
import com.appmanager.yrrc.ui.common.Cartao
import com.appmanager.yrrc.ui.common.Divisoria
import com.appmanager.yrrc.ui.common.EspacoRolagem
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.appmanager.yrrc.ui.common.LocalParte
import com.appmanager.yrrc.ui.common.Menu
import com.appmanager.yrrc.ui.common.Pilula
import com.appmanager.yrrc.ui.common.RotuloSecao
import com.appmanager.yrrc.ui.common.fonteVidro
import com.appmanager.yrrc.ui.common.margemLateral
import com.appmanager.yrrc.ui.common.tamanhoJanela

/* ---------- a aba ---------- */

private class Ferramenta(val g: G, val nome: String, val apoio: String, val tela: Tela?)

private val FERRAMENTAS = listOf(
    Ferramenta(G.Escudo, "Permissões", "Quais apps usam câmera, local e outras", Tela.Painel),
    Ferramenta(G.Memoria, "Memória", "O que ocupa o espaço e a RAM", Tela.Memoria),
    Ferramenta(G.Relogio, "Uso dos apps", "Tempo de tela e internet de cada app", Tela.Uso),
    Ferramenta(G.Barras, "Estatísticas", "Apps por versão, origem e tipo", Tela.Estatisticas),
    Ferramenta(G.Instalar, "Analisar e instalar", "APK, APKS, APKM e XAPK", Tela.Arquivo),
    Ferramenta(G.Lista, "Lista de apps em texto", "Nome, pacote e versão", null),
)

@Composable
fun AbaFerramentas(vm: AppsVM) {
    val estado = rememberLazyListState()
    val salvarLista = rememberSalvarLista(vm)
    // Com a tela dividida, a ferramenta que está ao lado fica destacada
    val dividida = LocalParte.current != null
    val escolhida = LocalEscolhida.current
    val tocar: (Ferramenta) -> Unit = { f -> if (f.tela != null) vm.abrir(f.tela) else salvarLista() }
    LazyColumn(Modifier.fillMaxSize().fonteVidro(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = espacoPe())) {
        item { CabecalhoTitulo(estado) }
        if (dividida) itemsIndexed(FERRAMENTAS) { _, f ->
            LinhaFerramenta(f, escolhida != null && f.tela == escolhida, Modifier.padding(horizontal = 12.dp, vertical = 1.dp).clip(RoundedCornerShape(24.dp))) { tocar(f) }
        } else itensCartao(FERRAMENTAS) { f -> LinhaFerramenta(f, false, Modifier) { tocar(f) } }
        item { EspacoRolagem(estado) }
    }
    var menu by remember { mutableStateOf(false) }
    BarraTopo("Ferramentas", null, estado, aoBuscar = { vm.ir(Tela.Pesquisa) }, acoes = {
        Box {
            BotaoIcone(G.More, { menu = true })
            Menu(menu, { menu = false }) { ItemConfiguracoes(vm) { menu = false } }
        }
    })
}

@Composable
private fun LinhaFerramenta(f: Ferramenta, escolhida: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().background(if (escolhida) cs.primaryContainer else Color.Transparent)
            .selectable(escolhida, role = Role.Button, onClick = aoTocar).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BolaIcone(f.g, 46.dp, if (escolhida) cs.primary else cs.primaryContainer, if (escolhida) cs.onPrimary else cs.onPrimaryContainer)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(f.nome, fontSize = 17.sp, color = if (escolhida) cs.onPrimaryContainer else cs.onBackground)
            Text(f.apoio, fontSize = 13.sp, color = if (escolhida) cs.onPrimaryContainer.copy(alpha = 0.75f) else cs.onSurfaceVariant)
        }
        Glyph(G.ChevronRight, if (escolhida) cs.onPrimaryContainer else cs.onSurfaceVariant, size = 20.dp)
    }
}

/** Salva a lista em texto num arquivo que a pessoa escolhe pelo seletor do sistema. */
@Composable
private fun rememberSalvarLista(vm: AppsVM): () -> Unit {
    val ctx = LocalContext.current
    val criar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) runCatching {
            (ctx.contentResolver.openOutputStream(uri) ?: error("O arquivo não abriu")).use { it.write(Arquivos.listaTexto(vm.visiveis()).toByteArray()) }
        }.onSuccess { avisar(ctx, "Lista salva") }.onFailure { avisar(ctx, "Não deu para salvar a lista") }
    }
    return { criar.launch("Apps ${Ajustes.filtro.rotulo.lowercase()}.txt") }
}

/* ---------- peças das ferramentas ---------- */

/** Círculo com um ícone, no começo de uma linha. */
@Composable
fun BolaIcone(g: G, tamanho: Dp, fundo: Color = MaterialTheme.colorScheme.primaryContainer, frente: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Box(Modifier.size(tamanho).clip(CircleShape).background(fundo), contentAlignment = Alignment.Center) { Glyph(g, frente, size = tamanho * 0.52f) }
}

/** Itens dentro de um só bloco arredondado, mas montados um a um: um app pode ter centenas de componentes. */
fun <T> LazyListScope.itensCartao(lista: List<T>, chave: ((T) -> Any)? = null, recuo: Dp = 78.dp, linha: @Composable (T) -> Unit) {
    itemsIndexed(lista, key = if (chave == null) null else { _, x -> chave(x) }) { i, x ->
        val cima = if (i == 0) 26.dp else 0.dp
        val baixo = if (i == lista.lastIndex) 26.dp else 0.dp
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(cima, cima, baixo, baixo)).background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(top = if (i == 0) 6.dp else 0.dp, bottom = if (i == lista.lastIndex) 6.dp else 0.dp),
        ) {
            if (i > 0) Divisoria(recuo)
            linha(x)
        }
    }
}

/** Linha de um app dentro de um bloco, com a seta. */
@Composable
fun LinhaSimples(pacote: String, nome: String, apoio: String, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconeApp(pacote, 42.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(nome, fontSize = 16.sp, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(apoio, fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Glyph(G.ChevronRight, cs.onSurfaceVariant, size = 20.dp)
    }
}

/** Texto pequeno e centrado, para uma explicação no fim ou no começo de uma lista. */
@Composable
fun Nota(t: String) {
    Text(t, Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 14.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** Largura que a tela tem: a da parte dela, ou a da janela inteira. */
@Composable
fun larguraDaTela(): Dp = LocalParte.current?.largura ?: with(LocalDensity.current) { tamanhoJanela().width.toDp() }

/**
 * Tela com dois assuntos: o resumo e a lista. Um embaixo do outro no espaço de um celular, ou lado a lado, cada um com
 * a sua rolagem, a partir de 700 dp.
 */
@Composable
fun TelaDupla(vm: AppsVM, titulo: String, apoio: String?, acoes: (@Composable RowScope.() -> Unit)? = null,
              rodape: (@Composable () -> Unit)? = null, resumo: LazyListScope.() -> Unit, lista: (LazyListScope.() -> Unit)? = null) {
    val estado = rememberLazyListState()
    val aoLado = rememberLazyListState()
    val lado = margemLateral()
    val pe = if (rodape == null) 40.dp else 120.dp
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (lista != null && larguraDaTela() >= 700.dp) Row(Modifier.fillMaxSize()) {
            Coluna(estado, pe, resumo)
            Coluna(aoLado, pe, lista)
        } else LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = lado, end = lado, bottom = pe)) {
            item { CabecalhoTitulo(estado) }
            resumo()
            lista?.invoke(this)
            item { EspacoRolagem(estado) }
        }
        BarraTopo(titulo, apoio, estado, aoVoltar = { vm.voltar() }, acoes = acoes)
        if (rodape != null) Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp)) { rodape() }
    }
}

@Composable
private fun RowScope.Coluna(estado: LazyListState, pe: Dp, conteudo: LazyListScope.() -> Unit) {
    LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = estado, contentPadding = PaddingValues(bottom = pe)) {
        item { CabecalhoTitulo(estado) }
        conteudo()
        item { EspacoRolagem(estado) }
    }
}

/** Botão que troca entre os apps do usuário e todos. */
@Composable
private fun EscolherApps(vm: AppsVM) {
    var menu by remember { mutableStateOf(false) }
    Box {
        BotaoIcone(G.Ordenar, { menu = true }, descricao = "Escolher os apps")
        Menu(menu, { menu = false }) {
            listOf(false to "Apps do usuário", true to "Todos os apps").forEach { (todos, t) ->
                DropdownMenuItem({ Text(t) }, { menu = false; vm.comSistema = todos }, trailingIcon = { if (vm.comSistema == todos) Glyph(G.Check, MaterialTheme.colorScheme.primary, size = 20.dp) })
            }
        }
    }
}

private fun AppsVM.contados(): List<App> = if (comSistema) apps else apps.filter { !it.sistema }

@Composable
private fun quantos(vm: AppsVM, n: Int) = contagem(n, "app", "apps") + if (vm.comSistema) "" else " do usuário"

/* ---------- permissões de todos os apps ---------- */

private fun iconeDe(g: Grupo) = when (g) {
    Grupo.Localizacao -> G.Local
    Grupo.Camera -> G.Camera
    Grupo.Microfone -> G.Microfone
    Grupo.Contatos -> G.Pessoa
    Grupo.Fotos -> G.Foto
    Grupo.Audio -> G.Nota
    Grupo.Arquivos -> G.Pasta
    Grupo.Calendario -> G.Agenda
    Grupo.Telefone, Grupo.Chamadas -> G.Telefone
    Grupo.Sms -> G.Mensagem
    Grupo.Notificacoes -> G.Sino
    Grupo.Perto -> G.Ondas
    Grupo.Movimento -> G.Raio
    Grupo.Corpo -> G.Coracao
}

private fun iconeDe(e: Especial) = when (e) {
    Especial.TodosArquivos -> G.Pasta
    Especial.Sobrepor -> G.Camadas
    Especial.InstalarApps -> G.Instalar
    Especial.MudarAjustes -> G.Ajustes
    Especial.VerUso -> G.Relogio
    Especial.LerNotificacoes -> G.Sino
    Especial.Acessibilidade -> G.Acessibilidade
    Especial.Administrador -> G.Escudo
}

private class Assunto(val g: G, val nome: String, val chave: String, val acessos: List<Acesso>, val conta: String)

@Composable
fun TelaPainel(vm: AppsVM) {
    val painel = lido(vm, "painel") { Permissoes.painel(it) }
    val mostra = remember(vm.apps, vm.comSistema) { vm.contados().map { it.pacote }.toSet() }
    val (pedidas, especiais) = remember(painel, mostra) {
        val p = painel?.grupos.orEmpty().mapNotNull { (g, l) ->
            val meus = l.filter { it.pacote in mostra }
            if (meus.isEmpty()) null else Assunto(iconeDe(g), g.rotulo, g.name, meus, "${meus.count { it.permitido }} de ${contagem(meus.size, "app", "apps")}")
        }
        val e = painel?.especiais.orEmpty().mapNotNull { (x, l) ->
            val meus = l.filter { it.pacote in mostra }
            val n = meus.count { it.permitido }
            if (meus.isEmpty()) null else Assunto(iconeDe(x), x.rotulo, x.name, meus, if (n == 0) "Nenhum app" else contagem(n, "app", "apps"))
        }
        p to e
    }
    TelaDupla(vm, "Permissões", quantos(vm, mostra.size), { EscolherApps(vm) }, resumo = {
        if (pedidas.isNotEmpty()) {
            item { RotuloSecao("Pedidas durante o uso") }
            itensCartao(pedidas, { it.chave }, 74.dp) { a -> LinhaAssunto(a) { vm.ir(Tela.NoPainel(a.chave)) } }
        }
    }, lista = {
        if (especiais.isNotEmpty()) {
            item { RotuloSecao("Acesso especial") }
            itensCartao(especiais, { it.chave }, 74.dp) { a -> LinhaAssunto(a) { vm.ir(Tela.NoPainel(a.chave)) } }
        }
    })
}

@Composable
private fun LinhaAssunto(a: Assunto, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        BolaIcone(a.g, 42.dp, cs.surfaceContainerHighest.copy(alpha = 0.7f), cs.onBackground)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(a.nome, fontSize = 16.sp, color = cs.onBackground)
            Text(a.conta, fontSize = 13.sp, color = cs.onSurfaceVariant)
        }
        // Os três primeiros que podem, um por cima do outro, com um contorno que os separa
        Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy((-7).dp)) {
            a.acessos.filter { it.permitido }.take(3).forEach { x ->
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceContainer), contentAlignment = Alignment.Center) { IconeApp(x.pacote, 26.dp) }
            }
        }
    }
}

/** Os apps de uma permissão: quem pode e quem foi negado. */
@Composable
fun TelaNoPainel(vm: AppsVM, chave: String) {
    val ctx = LocalContext.current
    val painel = lido(vm, "painel") { Permissoes.painel(it) }
    val ultima = lido(vm, "ultimaVez") { Uso.ultimaVez(it) }.orEmpty()
    val grupo = remember(chave) { Grupo.entries.firstOrNull { it.name == chave } }
    val especial = remember(chave) { Especial.entries.firstOrNull { it.name == chave } }
    var negados by rememberSaveable { mutableStateOf(false) }
    val todos = remember(painel, vm.apps, vm.comSistema) {
        val mostra = vm.contados().associateBy { it.pacote }
        (painel?.grupos?.get(grupo) ?: painel?.especiais?.get(especial)).orEmpty().mapNotNull { a -> mostra[a.pacote]?.let { it to a } }
            .sortedWith { x, y -> vm.comparar(x.first.nome, y.first.nome) }
    }
    val (sim, nao) = todos.partition { it.second.permitido }
    val servico = especial?.servico != null
    TelaDupla(vm, grupo?.rotulo ?: especial?.rotulo ?: "", contagem(todos.size, "app", "apps") + if (servico) " com este recurso" else if (todos.size == 1) " pede esta permissão" else " pedem esta permissão", resumo = {
        item {
            LazyRow(Modifier.padding(top = 2.dp, bottom = 10.dp), contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Pilula("${if (servico) "Ligados" else "Permitidos"} ${sim.size}", !negados) { negados = false } }
                item { Pilula("${if (servico) "Desligados" else "Negados"} ${nao.size}", negados) { negados = true } }
            }
        }
        val lista = if (negados) nao else sim
        if (painel != null && lista.isEmpty()) item {
            Vazio(G.Escudo, if (negados) "Nenhum app negado" else "Nenhum app com acesso", "Os apps que pedem e a sua resposta aparecem aqui.")
        }
        itensCartao(lista, { it.first.pacote }, 74.dp) { (a, x) ->
            val visto = ultima[a.pacote]?.let { "Aberto por último: ${quando(it)}" } ?: a.pacote
            LinhaSimples(a.pacote, a.nome, if (x.sempre) "O tempo todo · $visto" else visto) { mudarAcesso(ctx, especial, a.pacote) }
        }
        if (lista.isNotEmpty()) item { Nota("Toque num app para mudar nas configurações do sistema.") }
    })
}

/** Abre a tela do sistema em que a pessoa muda aquele acesso. Sem root, só o Android pode mudar. */
private fun mudarAcesso(ctx: Context, e: Especial?, pacote: String) {
    when (e) {
        null, Especial.Administrador -> infoDoSistema(ctx, pacote)
        Especial.TodosArquivos -> abrirConfiguracao(ctx, Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pacote, true)
        Especial.Sobrepor -> abrirConfiguracao(ctx, Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote, true)
        Especial.InstalarApps -> abrirConfiguracao(ctx, Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pacote, true)
        Especial.MudarAjustes -> abrirConfiguracao(ctx, Settings.ACTION_MANAGE_WRITE_SETTINGS, pacote, true)
        Especial.VerUso -> abrirConfiguracao(ctx, Settings.ACTION_USAGE_ACCESS_SETTINGS, pacote, true)
        Especial.LerNotificacoes -> abrirConfiguracao(ctx, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, pacote, false)
        Especial.Acessibilidade -> abrirConfiguracao(ctx, Settings.ACTION_ACCESSIBILITY_SETTINGS, pacote, false)
    }
}

/* ---------- estatísticas ---------- */

private val DIVISOES = listOf("Android alvo", "Android mínimo", "Origem", "Tipo")

@Composable
fun TelaEstatisticas(vm: AppsVM) {
    val ctx = LocalContext.current
    var divisao by rememberSaveable { mutableIntStateOf(0) }
    var escolhida by rememberSaveable { mutableIntStateOf(-1) }
    val apps = remember(vm.apps, vm.comSistema) { vm.contados() }
    val origens = lido(vm, "origens", vm.apps) { c -> vm.apps.mapNotNull { it.instalador }.distinct().associateWith { Pacotes.nomeDe(c, it) ?: it } }.orEmpty()
    val fatias = remember(apps, divisao, origens) {
        when (divisao) {
            0 -> Estatisticas.porVersao(apps, { it.alvo }, ::android)
            1 -> Estatisticas.porVersao(apps, { it.minimo }, ::android)
            2 -> Estatisticas.porNome(apps) { a -> a.instalador?.let { origens[it] ?: it } ?: if (a.sistema) "Veio com o aparelho" else "Não informada" }
            else -> Estatisticas.porNome(apps) { if (it.splits == 0) "APK único" else "Dividido em partes" }
        }
    }
    val doisLados = larguraDaTela() >= 700.dp
    // Com espaço para a lista ao lado, ela já começa com a maior barra
    val atual = if (escolhida < 0 && doisLados) fatias.indices.maxByOrNull { fatias[it].apps.size } ?: -1 else escolhida
    val aberta = fatias.getOrNull(atual)
    TelaDupla(vm, "Estatísticas", quantos(vm, apps.size), { EscolherApps(vm) }, resumo = {
        item {
            LazyRow(Modifier.padding(top = 2.dp, bottom = 10.dp), contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(DIVISOES) { i, t -> Pilula(t, divisao == i) { divisao = i; escolhida = -1 } }
            }
        }
        if (fatias.isNotEmpty()) item {
            val maior = fatias.maxOf { it.apps.size }
            Cartao {
                Column(Modifier.padding(vertical = 8.dp)) {
                    fatias.forEachIndexed { i, f -> LinhaFatia(f, maior, atual == i, atual >= 0 && atual != i) { escolhida = if (escolhida == i) -1 else i } }
                }
            }
        }
    }, lista = {
        if (aberta == null) { if (fatias.isNotEmpty()) item { Nota("Toque numa barra para ver os apps dela.") } }
        else {
            item { RotuloSecao("${aberta.rotulo}: ${contagem(aberta.apps.size, "app", "apps")}", if (doisLados) Modifier else Modifier.padding(top = 4.dp)) }
            itensCartao(aberta.apps.sortedWith { x, y -> vm.comparar(x.nome, y.nome) }, { it.pacote }, 74.dp) { a ->
                LinhaSimples(a.pacote, a.nome, when (divisao) {
                    0 -> "Feito para o Android ${android(a.alvo)}"
                    1 -> "Pede o Android ${android(a.minimo)} ou mais"
                    3 -> if (a.splits == 0) tamanho(ctx, a.tamanho) else "${contagem(a.splits + 1, "parte", "partes")} · ${tamanho(ctx, a.tamanho)}"
                    else -> a.pacote
                }) { vm.ir(Tela.Detalhes(a.pacote)) }
            }
        }
    })
}

@Composable
private fun LinhaFatia(f: Fatia, maior: Int, escolhida: Boolean, apagada: Boolean, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().selectable(escolhida, role = Role.Button, onClick = aoTocar).padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(f.rotulo, Modifier.weight(1f), fontSize = 15.sp, color = cs.onBackground, fontWeight = if (escolhida) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(10.dp))
            Text(contagem(f.apps.size, "app", "apps"), fontSize = 13.5.sp, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.height(7.dp))
        BarraMedida(f.apps.size.toFloat() / maior, 10.dp, trilha = false, apagada = apagada)
    }
}
