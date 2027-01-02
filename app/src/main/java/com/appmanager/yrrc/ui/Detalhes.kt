// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.graphics.takeOrElse
import com.tema.yrrc.LocalCorDoTitulo
import com.tema.yrrc.RotuloSecao
import com.appmanager.yrrc.ui.common.desenho
import com.tema.yrrc.Dialogo
import com.tema.yrrc.somePeloPe
import com.tema.yrrc.espacoDaBarra
import com.tema.yrrc.noPe
import com.tema.yrrc.BarraAcoes
import com.tema.yrrc.Acao
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Certificados
import com.appmanager.yrrc.data.Espaco
import com.appmanager.yrrc.data.Memoria
import com.appmanager.yrrc.data.Pacotes
import com.appmanager.yrrc.data.Uso
import com.appmanager.yrrc.ui.common.BotaoIcone
import com.tema.yrrc.Volta
import com.tema.yrrc.Cartao
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.tema.yrrc.LocalParte
import com.tema.yrrc.Menu
import com.tema.yrrc.encolhe
import com.tema.yrrc.margemLateral
import com.tema.yrrc.sombraDoTopo
import com.tema.yrrc.tamanhoJanela
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Contagens que os atalhos mostram embaixo do nome. */
private data class Contagens(val permissoes: Int, val componentes: Int)

/** O que a tela mostra de um app, já lido. O uso e o espaço são nulos enquanto não chegam ou sem o acesso a uso. */
private class Detalhe(val a: App, val instalador: String?, val pais: String?, val tempo: Long?, val espaco: Espaco?, val acesso: Boolean) {
    val total get() = if (espaco == null) a.tamanho else espaco.total
}

@Composable
fun TelaDetalhes(vm: AppsVM, pacote: String) {
    val ctx = LocalContext.current
    val reserva = remember(pacote) { if (vm.app(pacote) == null) Pacotes.um(ctx, pacote) else null }
    // Sem o app não há o que mostrar: ele acabou de sair do aparelho, e a tela sai junto
    val a = vm.app(pacote) ?: reserva ?: return
    val acesso = lido(vm, "acesso") { Uso.liberado(it) } ?: true
    val semana = lido(vm, "semana") { Uso.semana(it) }
    val espaco = lido(vm, "espaco $pacote", a) { if (Uso.liberado(it)) Memoria.espaco(it, pacote) else null }
    val origem by produceState<Pair<String?, String?>>(null to null, a) {
        value = withContext(Dispatchers.IO) { Pacotes.nomeDe(ctx, a.instalador) to Certificados.de(ctx, pacote).firstOrNull()?.assunto?.pais }
    }
    val d = Detalhe(a, origem.first, origem.second, semana?.doApp(pacote), espaco, acesso)
    val parte = LocalParte.current
    val dobra = LocalMeiaDobra.current
    val altura = parte?.altura ?: with(LocalDensity.current) { tamanhoJanela().height.toDp() }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            parte != null && parte.colunas > 1 -> NaMesa(vm, d)
            dobra != null -> NoFlip(vm, d, dobra)
            larguraDaTela() >= 700.dp && parte != null -> EmBlocos(vm, d)
            else -> EmColuna(vm, d, altura < 480.dp)
        }
        // No celular, Abrir, Extrair, Compartilhar e Desinstalar ficam numa barra de vidro fixa, na altura da barra de baixo
        if ((parte?.colunas ?: 1) <= 1 && dobra == null && !(larguraDaTela() >= 700.dp && parte != null)) {
            val lista = acoes(d.a)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().noPe(), contentAlignment = Alignment.Center) {
                BarraAcoes(lista.map { Acao(it.g.desenho, it.t, it.ativa, it.tocar) }, visivel = true)
            }
        }
    }
}

/* ---------- arrumações ---------- */

/** Celular em pé, tablet em pé e as páginas do dobrável: tudo numa coluna. Com pouca altura, o ícone fica ao lado do nome. */
@Composable
private fun EmColuna(vm: AppsVM, d: Detalhe, baixa: Boolean) {
    val estado = rememberLazyListState()
    val lado = margemLateral()
    val parte = LocalParte.current
    val ctx = LocalContext.current
    LazyColumn(Modifier.fillMaxSize().somePeloPe(), state = estado, contentPadding = PaddingValues(start = lado, end = lado, bottom = espacoDaBarra() + 16.dp)) {
        if (baixa && parte != null) item { Box(Modifier.statusBarsPadding().padding(top = 8.dp, start = if (parte.volta == Volta.Seta) 52.dp else 0.dp)) { EmLinha(d.a, 64.dp) } }
        else {
            item { Spacer(Modifier.statusBarsPadding().height(56.dp)) }
            item { Identidade(d.a.pacote, d.a.nome, listOf(d.a.pacote, versao(d.a))) }
        }
        // Resumo no alto: tamanho, tempo de tela e atualização
        item {
            Cartao(Modifier.padding(top = 4.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    Resumo(tamanho(ctx, d.total), "no total")
                    if (d.tempo != null) Resumo(duracao(d.tempo), "em 7 dias")
                    Resumo(dataCurta(d.a.atualizado), "atualizado")
                }
            }
        }
        item { Atalhos(vm, d.a.pacote) }
        item { Informacoes(d.a, d.instalador, d.pais, colunas()) }
        item { CartaoUso(d, Modifier.padding(top = 12.dp)) }
        item { CartaoEspaco(d, colunas(), Modifier.padding(top = 12.dp)) }
    }
    TopoDetalhes(vm, d.a, !baixa || parte == null, estado)
}

/** Tablet deitado: o nome em cima e os blocos em duas colunas, com quase tudo à vista sem rolar. */
@Composable
private fun EmBlocos(vm: AppsVM, d: Detalhe) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(start = 4.dp, end = 12.dp, top = 12.dp, bottom = 40.dp)) {
        Box(Modifier.padding(start = if (LocalParte.current?.volta == Volta.Seta) 60.dp else 0.dp)) { EmLinha(d.a, 76.dp) }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Acoes(d.a, Modifier.weight(1f))
            Box(Modifier.weight(1f)) { Atalhos(vm, d.a.pacote, 0.dp) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Column(Modifier.weight(1.45f)) { Informacoes(d.a, d.instalador, d.pais, 2) }
            Column(Modifier.weight(1f)) {
                CartaoUso(d)
                CartaoEspaco(d, 1, Modifier.padding(top = 12.dp))
            }
        }
    }
    TopoDetalhes(vm, d.a, false)
}

/** Dobrável meio aberto na mesa: o app e as ações de um lado, o resto do outro, tudo na parte que fica de pé. */
@Composable
private fun NaMesa(vm: AppsVM, d: Detalhe) {
    Row(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.weight(0.8f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Identidade(d.a.pacote, d.a.nome, listOf(d.a.pacote, versao(d.a)), 76.dp)
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                acoes(d.a).forEach { x -> Redondo(x.g, if (x.t == "Compartilhar") "Enviar" else x.t, null, MaterialTheme.colorScheme.surfaceContainer, x.cor, x.ativa, x.tocar) }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(top = 52.dp, bottom = 20.dp)) {
            item { Informacoes(d.a, d.instalador, d.pais, 2) }
            item { Atalhos(vm, d.a.pacote) }
            item { CartaoUso(d) }
            item { CartaoEspaco(d, 2, Modifier.padding(top = 12.dp)) }
        }
    }
    TopoDetalhes(vm, d.a, false)
}

/** Tipo flip meio aberto: o resumo do app na parte de pé e o que se toca na parte apoiada. */
@Composable
private fun NoFlip(vm: AppsVM, d: Detalhe, dobra: Dobra) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().height(dobra.inicio).statusBarsPadding().padding(top = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Identidade(d.a.pacote, d.a.nome, listOf(d.a.pacote, versao(d.a)))
            Cartao(Modifier.padding(top = 6.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    if (d.tempo != null) Resumo(duracao(d.tempo), "em 7 dias")
                    Resumo(tamanho(ctx, d.total), "no total")
                    Resumo(dataCurta(d.a.atualizado), "atualizado")
                }
            }
        }
        Spacer(Modifier.height(dobra.fim - dobra.inicio))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)) {
            item { Acoes(d.a) }
            item { Atalhos(vm, d.a.pacote) }
            item { Informacoes(d.a, d.instalador, d.pais, colunas()) }
            item { CartaoUso(d, Modifier.padding(top = 12.dp)) }
            item { CartaoEspaco(d, colunas(), Modifier.padding(top = 12.dp)) }
        }
    }
    TopoDetalhes(vm, d.a, false)
}

@Composable
private fun RowScope.Resumo(valor: String, rotulo: String) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 17.sp, color = cs.onBackground, maxLines = 1)
        Text(rotulo, fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1)
    }
}

/* ---------- blocos ---------- */

/** Voltar e o menu. Quem rola por baixo precisa da [sombra]; na tela dividida só aparece o que faz sentido ali. */
@Composable
private fun TopoDetalhes(vm: AppsVM, a: App, sombra: Boolean, estado: LazyListState? = null) {
    val ctx = LocalContext.current
    val parte = LocalParte.current
    var menu by remember { mutableStateOf(false) }
    // O nome continua no topo depois que o nome grande sai da tela
    val nomeNoTopo by remember(estado) { derivedStateOf { estado != null && estado.firstVisibleItemIndex >= 2 } }
    Row(
        Modifier.fillMaxWidth().then(if (sombra) Modifier.sombraDoTopo() else Modifier).statusBarsPadding().height(56.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (parte == null || parte.volta == Volta.Seta) BotaoIcone(G.Back, { vm.voltar() })
        Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            androidx.compose.animation.AnimatedVisibility(nomeNoTopo, enter = fadeIn(), exit = fadeOut()) {
                Text(a.nome, fontSize = 19.sp, color = LocalCorDoTitulo.current.takeOrElse { MaterialTheme.colorScheme.onBackground }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box {
            BotaoIcone(G.More, { menu = true })
            Menu(menu, { menu = false }) {
                DropdownMenuItem({ Text("Informações do app no sistema") }, { menu = false; infoDoSistema(ctx, a.pacote) })
            }
        }
        if (parte?.volta == Volta.Fechar) { Spacer(Modifier.width(8.dp)); BotaoIcone(G.Close, { vm.voltar() }) }
    }
}

private fun versao(a: App) = "Versão ${a.versao} (${a.codigo})" + if (!a.ativado) " · Desativado" else ""

/** Ícone grande, nome e as linhas de apoio, no meio. O [alvo] é um app instalado ou um arquivo APK. */
@Composable
fun Identidade(alvo: String, nome: String, linhas: List<String>, icone: Dp = 84.dp) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconeApp(alvo, icone)
        Spacer(Modifier.height(14.dp))
        // Nome na cor viva, como o título das telas
        Text(nome, fontSize = 26.sp, lineHeight = 32.sp, color = LocalCorDoTitulo.current.takeOrElse { cs.onBackground }, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        linhas.forEach { Text(it, fontSize = 14.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun EmLinha(a: App, icone: Dp) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 64.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconeApp(a.pacote, icone)
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(a.nome, fontSize = 24.sp, lineHeight = 29.sp, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(a.pacote, fontSize = 13.5.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(versao(a), fontSize = 13.5.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private class AcaoApp(val g: G, val t: String, val cor: Color, val ativa: Boolean, val tocar: () -> Unit)

@Composable
private fun acoes(a: App): List<AcaoApp> {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extrair = rememberExtrair()
    val compartilhar = rememberCompartilhar()
    // "Desfazer atualizações" não cabe na barra: vira "Restaurar", e a janela explica antes de o Android confirmar
    var restaurar by remember(a.pacote) { mutableStateOf(false) }
    if (restaurar) Dialogo(
        { restaurar = false }, "Restaurar ${a.nome}?", "Restaurar", { restaurar = false; desinstalar(ctx, a) },
        texto = "Tira as atualizações e volta à versão que veio com o aparelho. O Android ainda pede a confirmação.",
    )
    // Todas na cor do texto, como na Seleção: Desinstalar deixa de ser vermelho
    return listOf(
        AcaoApp(G.Abrir, "Abrir", cs.onBackground, true) { abrirApp(ctx, a) },
        AcaoApp(G.Extrair, "Extrair", cs.onBackground, true) { extrair(listOf(a)) },
        AcaoApp(G.Share, "Compartilhar", cs.onBackground, true) { compartilhar(listOf(a)) },
        if (a.sistemaAtualizado) AcaoApp(G.Trash, "Restaurar", cs.onBackground, true) { restaurar = true }
        else AcaoApp(G.Trash, "Desinstalar", cs.onBackground, !a.sistema) { desinstalar(ctx, a) },
    )
}

@Composable
private fun Acoes(a: App, modifier: Modifier = Modifier) {
    Cartao(modifier) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            acoes(a).forEach { x ->
                val c = if (x.ativa) x.cor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable(enabled = x.ativa, role = Role.Button, onClick = x.tocar).padding(vertical = 10.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Glyph(x.g, c, size = 24.dp)
                    Spacer(Modifier.height(6.dp))
                    // Rótulo longo, como "Desfazer atualizações", quebra a linha em vez de encolher ou ser cortado
                    Text(x.t, fontSize = 13.sp, lineHeight = 16.sp, color = c, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Permissões, componentes, certificado e manifesto do app ou do arquivo. A que está aberta ao lado fica acesa. */
@Composable
fun Atalhos(vm: AppsVM, alvo: String, vertical: Dp = 16.dp) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val n by key(alvo) {
        produceState<Contagens?>(null) { value = withContext(Dispatchers.IO) { Contagens(Pacotes.permissoes(ctx, alvo).size, Pacotes.componentes(ctx, alvo).size) } }
    }
    // Só o dobrável mostra as duas telas juntas; nas outras a de dentro cobre esta
    val aberta = vm.pilha.last()
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = vertical)) {
        listOf(
            Triple(G.Escudo, "Permissões" to n?.permissoes, Tela.Permissoes(alvo)),
            Triple(G.Camadas, "Componentes" to n?.componentes, Tela.Componentes(alvo)),
            Triple(G.Chave, "Certificado" to null, Tela.Certificado(alvo)),
            Triple(G.Codigo, "Manifesto" to null, Tela.Manifesto(alvo)),
        ).forEach { (g, t, tela) ->
            val acesa = aberta == tela
            Redondo(g, t.first, t.second?.toString() ?: " ", if (acesa) cs.onBackground.copy(alpha = 0.16f) else cs.surfaceContainerHighest, cs.onBackground, true, corTexto = cs.onBackground) {
                // Tocar em outra troca a que está ao lado, em vez de abrir uma por cima da outra
                if (!acesa) { if (aberta.irma(alvo)) vm.voltar(); vm.ir(tela) }
            }
        }
    }
}

/** Já há uma das quatro telas deste mesmo app aberta por cima dos detalhes. */
private fun Tela.irma(alvo: String) = when (this) {
    is Tela.Permissoes -> this.alvo == alvo
    is Tela.Componentes -> this.alvo == alvo
    is Tela.Certificado -> this.alvo == alvo
    is Tela.Manifesto -> this.alvo == alvo
    else -> false
}

@Composable
private fun RowScope.Redondo(g: G, t: String, n: String?, fundo: Color, frente: Color, ativa: Boolean, aoTocar: () -> Unit) = Redondo(g, t, n, fundo, frente, ativa, frente, aoTocar)

@Composable
private fun RowScope.Redondo(g: G, t: String, n: String?, fundo: Color, frente: Color, ativa: Boolean, corTexto: Color, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val apagado = cs.onSurfaceVariant.copy(alpha = 0.5f)
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable(ativa, role = Role.Button, onClick = aoTocar).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BolaIcone(g, 52.dp, fundo, if (ativa) frente else apagado)
        Spacer(Modifier.height(8.dp))
        Text(t, fontSize = 13.sp, lineHeight = 16.sp, color = if (ativa) corTexto else apagado, maxLines = 2, textAlign = TextAlign.Center)
        if (n != null) Text(n, fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

/** Colunas de campos que cabem num bloco. Com a letra do sistema bem aumentada, uma só. */
@Composable
fun colunas(): Int = if (larguraDaTela() >= 330.dp && LocalDensity.current.fontScale < 1.35f) 2 else 1

@Composable
fun Informacoes(a: App, instalador: String?, paisDaChave: String?, colunas: Int, doArquivo: Boolean = false) {
    Bloco("Informações") {
        Campos(colunas, buildList {
            add("Tipo de app" to if (a.splits == 0) "APK único" else "Dividido: base e ${contagem(a.splits, "parte", "partes")}")
            if (!doArquivo) add("Origem" to if (a.sistema) (if (a.sistemaAtualizado) "Sistema, atualizado" else "Sistema") else "Instalado por você")
            add("Android mínimo" to android(a.minimo))
            add("Android alvo" to android(a.alvo))
            add("Categoria" to categoria(a.categoria))
            if (!doArquivo) {
                add("Estado" to if (a.ativado) "Ativado" else "Desativado")
                add("Instalado em" to dataHora(a.instalado))
                add("Atualizado em" to dataHora(a.atualizado))
                add("UID" to a.uid.toString())
                add("Fonte de instalação" to (instalador ?: "Não informada"))
            }
            add("Local de instalação" to local(a.local))
            if (!doArquivo) add("País do certificado" to (paisDaChave?.let { pais(it) } ?: "Não informado"))
        })
    }
}

@Composable
private fun CartaoUso(d: Detalhe, modifier: Modifier = Modifier) {
    Bloco("Uso", modifier) {
        if (!d.acesso) PedirAcesso("Tempo de tela deste app")
        else Campo("Tempo de tela nos últimos 7 dias", when { d.tempo == null -> "…"; d.tempo == 0L -> "Não aberto"; else -> duracao(d.tempo).replaceFirstChar { it.uppercase() } })
    }
}

@Composable
private fun CartaoEspaco(d: Detalhe, colunas: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val e = d.espaco
    Bloco("Espaço utilizado", modifier) {
        if (e != null) {
            // Barra dividida com as três partes e a legenda embaixo, como em Memória
            val c = coresGrafico()
            Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                BarraPartes(listOf(e.app to c.azul, e.dados to c.laranja, e.cache to c.verde), e.total)
                Spacer(Modifier.height(10.dp))
                ItemLegenda(c.azul, "Aplicativo", tamanho(ctx, e.app))
                ItemLegenda(c.laranja, "Dados", tamanho(ctx, e.dados))
                ItemLegenda(c.verde, "Cache", tamanho(ctx, e.cache))
            }
        } else {
            Campo("Aplicativo", tamanho(ctx, d.a.tamanho))
            if (!d.acesso) Text("Dados e cache aparecem com o acesso a uso liberado.", Modifier.padding(horizontal = 20.dp, vertical = 6.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Bloco de foco com título na cor de destaque, como nas Configurações da One UI. */
@Composable
fun Bloco(titulo: String, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    // Título do grupo fora do cartão, em cinza, como nos apps da Samsung
    Column(modifier) {
        RotuloSecao(titulo)
        Cartao { Column(Modifier.padding(vertical = 10.dp)) { conteudo() } }
    }
}

/** Campo longo, como um hash: o valor em letra fixa e o botão de copiar à direita. */
@Composable
fun CampoCopiar(rotulo: String, valor: String) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(rotulo, fontSize = 13.sp, color = cs.onSurfaceVariant)
            Text(valor, fontSize = 12.5.sp, lineHeight = 18.sp, color = cs.onBackground, fontFamily = FontFamily.Monospace)
        }
        BotaoIcone(G.Copiar, { copiar(ctx, rotulo, valor) }, tint = cs.onSurfaceVariant, descricao = "Copiar $rotulo")
    }
}

/** Campos em uma ou mais colunas, lidos da esquerda para a direita. */
@Composable
fun Campos(colunas: Int, campos: List<Pair<String, String>>) {
    campos.chunked(colunas).forEach { linha ->
        Row(Modifier.fillMaxWidth()) {
            linha.forEach { (r, v) -> Box(Modifier.weight(1f)) { Campo(r, v) } }
            repeat(colunas - linha.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Rótulo pequeno em cima e o valor embaixo. Tocar copia o valor. */
@Composable
fun Campo(rotulo: String, valor: String, mono: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Copiar") { copiar(ctx, rotulo, valor) }.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(rotulo, fontSize = 13.sp, color = cs.onSurfaceVariant)
        Text(valor, fontSize = if (mono) 14.sp else 16.sp, lineHeight = 21.sp, color = cs.onBackground, fontFamily = if (mono) FontFamily.Monospace else null)
    }
}

private fun local(v: Int) = when (v) {
    PackageInfo.INSTALL_LOCATION_INTERNAL_ONLY -> "Só memória interna"
    PackageInfo.INSTALL_LOCATION_PREFER_EXTERNAL -> "Prefere cartão de memória"
    else -> "Automático"
}

private fun categoria(v: Int) = when (v) {
    ApplicationInfo.CATEGORY_GAME -> "Jogo"
    ApplicationInfo.CATEGORY_AUDIO -> "Áudio"
    ApplicationInfo.CATEGORY_VIDEO -> "Vídeo"
    ApplicationInfo.CATEGORY_IMAGE -> "Imagem"
    ApplicationInfo.CATEGORY_SOCIAL -> "Social"
    ApplicationInfo.CATEGORY_NEWS -> "Notícias"
    ApplicationInfo.CATEGORY_MAPS -> "Mapas"
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Produtividade"
    ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Acessibilidade"
    else -> "Não definida"
}

private fun pais(codigo: String): String {
    val nome = runCatching { Locale.Builder().setRegion(codigo).build().getDisplayCountry(com.appmanager.yrrc.data.PORTUGUES) }.getOrDefault("")
    return if (nome.isBlank() || nome == codigo) codigo else "$nome ($codigo)"
}
