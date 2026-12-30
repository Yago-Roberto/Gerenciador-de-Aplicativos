// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.yrrc.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.apps.yrrc.data.Ajustes
import com.apps.yrrc.ui.common.G
import com.apps.yrrc.ui.common.LocalJanela
import com.apps.yrrc.ui.common.LocalParte
import com.apps.yrrc.ui.common.Parte
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun App(vm: AppsVM) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CompositionLocalProvider(LocalJanela provides IntSize(constraints.maxWidth, constraints.maxHeight)) { NaJanela(vm, DpSize(maxWidth, maxHeight)) }
    }
}

@Composable
private fun NaJanela(vm: AppsVM, janela: DpSize) {
    var progresso by remember { mutableFloatStateOf(0f) }
    val dobra = dobraAtual()
    val arranjo = arranjo(janela.width, janela.height, dobra)

    // Voltar com a prévia do sistema: a tela encolhe enquanto o gesto acontece
    PredictiveBackHandler(enabled = vm.pilha.size > 1 || vm.selecionando || vm.aba != 0) { eventos ->
        try {
            eventos.collect { progresso = it.progress }
            vm.voltar()
        } catch (e: CancellationException) {
            progresso = 0f
            throw e
        } finally {
            progresso = 0f
        }
    }

    val guarda = rememberSaveableStateHolder()
    val telas = remember(vm) { Telas(vm, guarda) }
    // Com a tela dividida, a parte da direita nunca fica vazia: mostra o primeiro app, a primeira ferramenta ou as licenças
    val primeiro = remember(vm.apps, Ajustes.filtro, Ajustes.ordem, Ajustes.decrescente) { vm.visiveis().firstOrNull()?.pacote }
    val sozinha = when {
        !arranjo.dividido -> null
        vm.aba == 0 -> primeiro?.let { Tela.Detalhes(it) }
        vm.aba == 1 -> Tela.Painel
        else -> Tela.Licencas
    }
    SideEffect { vm.sozinha = sozinha }
    LaunchedEffect(vm) { snapshotFlow { vm.pilha.toList() + listOfNotNull(vm.sozinha) }.collect(telas::esquecerFora) }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        if (arranjo.dividido) Dividida(vm, arranjo, janela, dobra, sozinha, telas) { progresso }
        else CompositionLocalProvider(LocalMeiaDobra provides dobra.takeIf { arranjo == Arranjo.FLIP }) { Pilha(vm, telas) { progresso } }
    }
}

/**
 * As telas da pilha. Cada uma leva junto a rolagem e o texto digitado quando o aparelho dobra ou gira e ela muda de
 * lugar, e os recupera quando a pessoa volta para ela.
 */
private class Telas(private val vm: AppsVM, private val guarda: SaveableStateHolder) {
    private val prontas = HashMap<String, @Composable () -> Unit>()
    private fun chave(nivel: Int, t: Tela) = "$nivel $t"

    fun de(nivel: Int, t: Tela): @Composable () -> Unit {
        val k = chave(nivel, t)
        return prontas.getOrPut(k) { movableContentOf { guarda.SaveableStateProvider(k) { Conteudo(vm, t) } } }
    }

    /** O que saiu da pilha recomeça do zero na próxima vez. */
    fun esquecerFora(pilha: List<Tela>) {
        val vivas = pilha.mapIndexed { i, t -> chave(i + 1, t) }.toSet()
        (prontas.keys - vivas).forEach { prontas.remove(it); guarda.removeState(it) }
    }
}

/** Uma tela por vez, com a passagem de uma para a outra e o recuo do gesto de voltar. */
@Composable
private fun Pilha(vm: AppsVM, telas: Telas, progresso: () -> Float) {
    val alvo = vm.pilha.size to vm.pilha.last()
    AnimatedContent(
        targetState = alvo,
        transitionSpec = {
            if (targetState.first > initialState.first) (slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(220))) togetherWith fadeOut(tween(180))
            else fadeIn(tween(220)) togetherWith (slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(200)))
        },
        contentKey = { it },
        label = "telas",
    ) { (nivel, tela) ->
        val conteudo = remember { telas.de(nivel, tela) }
        Box(Modifier.fillMaxSize().recua { if (nivel == alvo.first && nivel > 1) progresso() else 0f }.background(MaterialTheme.colorScheme.background)) { conteudo() }
    }
}

/** A tela dividida em duas: lista e detalhes, ou uma tela e a que abriu a partir dela. */
@Composable
private fun Dividida(vm: AppsVM, arranjo: Arranjo, janela: DpSize, dobra: Dobra?, sozinha: Tela?, telas: Telas, progresso: () -> Float) {
    val p = partes(arranjo, vm.pilha, sozinha)
    val lista = vm.pilha.indexOfLast { it.naLista }.coerceAtLeast(0)
    val dentro = vm.pilha.size - 1 - lista
    val voltaDireita = when { dentro < 2 -> null; arranjo == Arranjo.LIVRO -> G.Close; else -> G.Back }
    CompositionLocalProvider(LocalEscolhida provides (vm.pilha.getOrNull(lista + 1) ?: sozinha)) {
        if (arranjo == Arranjo.MESA) Column(Modifier.fillMaxSize()) {
            val d = dobra!!
            Box(Modifier.fillMaxWidth().height(d.inicio).consumeWindowInsets(WindowInsets.navigationBars)) {
                Lado(p.direita, Parte(janela.width, d.inicio, voltaDireita, colunas = 2), telas, if (dentro > 0) progresso else ZERO)
            }
            Spacer(Modifier.height(d.fim - d.inicio))
            Row(Modifier.fillMaxWidth().weight(1f).consumeWindowInsets(WindowInsets.statusBars)) {
                Trilho(vm)
                Lado(p.esquerda, Parte(janela.width - TRILHO, janela.height - d.fim, trilho = true, colunas = 2, embaixo = true), telas)
            }
        } else Row(Modifier.fillMaxSize()) {
            val trilho = arranjo == Arranjo.DEITADO
            val (larg, vao) = esquerda(arranjo, janela.width, dobra)
            if (trilho) Trilho(vm)
            Box(Modifier.width(larg).fillMaxHeight()) {
                Lado(p.esquerda, Parte(larg, janela.height, if (p.desliza) G.Back else null, trilho), telas)
            }
            Spacer(Modifier.width(vao))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Lado(p.direita, Parte(janela.width - larg - vao - if (trilho) TRILHO else 0.dp, janela.height, voltaDireita), telas, if (dentro > 0) progresso else ZERO)
            }
        }
    }
}

private val ZERO: () -> Float = { 0f }

/**
 * Uma das partes. A tela nova entra e a antiga sai na hora: uma mesma tela pode passar de um lado para o outro, e não
 * dá para ela estar nos dois ao mesmo tempo durante uma animação de saída.
 */
@Composable
private fun Lado(alvo: Pair<Int, Tela>?, parte: Parte, telas: Telas, progresso: () -> Float = ZERO) {
    if (alvo == null) return
    CompositionLocalProvider(LocalParte provides parte) {
        key(alvo) {
            val entra = remember { Animatable(0f) }
            LaunchedEffect(Unit) { entra.animateTo(1f, tween(240)) }
            Box(Modifier.fillMaxSize().recua(progresso).graphicsLayer { alpha = entra.value; translationX = 24.dp.toPx() * (1f - entra.value) }) {
                telas.de(alvo.first, alvo.second)()
            }
        }
    }
}

/** Encolhe para o pé da tela enquanto o dedo faz o gesto de voltar. */
private fun Modifier.recua(progresso: () -> Float) = graphicsLayer {
    val p = progresso()
    if (p <= 0f) return@graphicsLayer
    val s = 1f - 0.1f * p
    scaleX = s; scaleY = s
    translationY = size.height * 0.06f * p
    transformOrigin = TransformOrigin(0.5f, 1f)
    shape = RoundedCornerShape((32 * p).dp)
    clip = true
}

@Composable
private fun Conteudo(vm: AppsVM, tela: Tela) {
    when (tela) {
        Tela.Inicio -> Inicio(vm)
        Tela.Pesquisa -> TelaPesquisa(vm)
        is Tela.Detalhes -> TelaDetalhes(vm, tela.pacote)
        is Tela.Permissoes -> TelaPermissoes(vm, tela.alvo)
        is Tela.Componentes -> TelaComponentes(vm, tela.alvo)
        is Tela.Manifesto -> TelaManifesto(vm, tela.alvo)
        is Tela.Certificado -> TelaCertificado(vm, tela.alvo)
        Tela.Painel -> TelaPainel(vm)
        is Tela.NoPainel -> TelaNoPainel(vm, tela.chave)
        Tela.Memoria -> TelaMemoria(vm)
        Tela.Uso -> TelaUso(vm)
        Tela.Estatisticas -> TelaEstatisticas(vm)
        Tela.Arquivo -> TelaArquivo(vm)
        Tela.Licencas -> TelaLicencas(vm)
    }
}
