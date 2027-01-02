// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.ui.common.G
import com.tema.yrrc.Volta
import com.tema.yrrc.LocalJanela
import com.tema.yrrc.LocalParte
import com.tema.yrrc.Parte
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

    val pai = LocalSaveableStateRegistry.current
    val telas = rememberSaveable(vm, saver = Saver<Telas, HashMap<String, Guardado>>({ it.tudo() }, { Telas(vm, pai, it) })) { Telas(vm, pai) }
    // Com a tela dividida, a parte da direita nunca fica vazia: mostra o primeiro app ou a primeira ferramenta
    val primeiro = remember(vm.apps, Ajustes.filtro, Ajustes.ordem, Ajustes.decrescente) { vm.visiveis().firstOrNull()?.pacote }
    val sozinha = when {
        !arranjo.dividido -> null
        vm.aba == 0 -> primeiro?.let { Tela.Detalhes(it) }
        else -> Tela.Painel
    }
    SideEffect { vm.sozinha = sozinha }
    LaunchedEffect(vm) { snapshotFlow { vm.pilha.toList() + listOfNotNull(vm.sozinha) }.collect(telas::esquecerFora) }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        if (arranjo.dividido) Dividida(vm, arranjo, janela, dobra, sozinha, telas) { progresso }
        else CompositionLocalProvider(LocalMeiaDobra provides dobra.takeIf { arranjo == Arranjo.FLIP }) { Pilha(vm, telas) { progresso } }
    }
}

/** O que uma tela guarda com rememberSaveable: a rolagem, as escolhas e o texto digitado. */
private typealias Guardado = Map<String, List<Any?>>

/**
 * As telas da pilha. Cada uma leva junto a rolagem e o texto digitado quando o aparelho dobra ou gira e ela muda de
 * lugar, e os recupera quando a pessoa volta para ela.
 *
 * Faz o papel do SaveableStateHolder, que fecha o app se a mesma tela é montada duas vezes. Isso acontece por um
 * instante quando o aparelho dobra enquanto a lista está chegando; aqui a segunda continua de onde a primeira estava.
 */
private class Telas(private val vm: AppsVM, private val pai: SaveableStateRegistry?, private val guardados: HashMap<String, Guardado> = HashMap()) {
    private val prontas = HashMap<String, @Composable () -> Unit>()
    /** As que estão à vista, inclusive as que ainda saem numa animação. */
    private val aVista = HashMap<String, SaveableStateRegistry>()
    private var vivas: Set<String>? = null
    private fun chave(nivel: Int, t: Tela) = "$nivel $t"

    fun de(nivel: Int, t: Tela): @Composable () -> Unit {
        val k = chave(nivel, t)
        return prontas.getOrPut(k) { movableContentOf { Guardada(k) { Conteudo(vm, t) } } }
    }

    @Composable
    private fun Guardada(k: String, conteudo: @Composable () -> Unit) {
        val registro = remember { SaveableStateRegistry(aVista[k]?.performSave() ?: guardados[k]) { pai?.canBeSaved(it) ?: true } }
        CompositionLocalProvider(LocalSaveableStateRegistry provides registro, content = conteudo)
        // Depois do conteúdo: ao sair, guarda antes de ele se desfazer
        DisposableEffect(Unit) {
            aVista[k] = registro
            guardados.remove(k)
            onDispose {
                if (aVista[k] === registro) {
                    aVista.remove(k)
                    if (vivas?.contains(k) == false) prontas.remove(k) else guardados[k] = registro.performSave()
                }
            }
        }
    }

    /** O que saiu da pilha recomeça do zero na próxima vez. O que ainda está à vista só é esquecido quando some. */
    fun esquecerFora(pilha: List<Tela>) {
        val v = pilha.mapIndexed { i, t -> chave(i + 1, t) }.toSet()
        vivas = v
        (prontas.keys - v - aVista.keys).forEach { prontas.remove(it) }
        guardados.keys.retainAll(v)
    }

    /** Para quando o Android fecha o app em segundo plano e o abre de novo. */
    fun tudo(): HashMap<String, Guardado> = HashMap(guardados).also { m -> aVista.forEach { (k, r) -> m[k] = r.performSave() } }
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
    val voltaDireita = when { dentro < 2 -> null; arranjo == Arranjo.LIVRO -> Volta.Fechar; else -> Volta.Seta }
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
            // Tela média ou maior: as abas vão para a coluna da esquerda, no lugar da barra de baixo
            // (https://developer.samsung.com/one-ui/largescreen-and-foldable/intro.html)
            val (larg, vao) = esquerda(arranjo, janela.width, dobra)
            Trilho(vm)
            Box(Modifier.width(larg).fillMaxHeight()) {
                Lado(p.esquerda, Parte(larg, janela.height, if (p.desliza) Volta.Seta else null, trilho = true), telas)
            }
            Spacer(Modifier.width(vao))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Lado(p.direita, Parte(janela.width - TRILHO - larg - vao, janela.height, voltaDireita), telas, if (dentro > 0) progresso else ZERO)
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
        Tela.Ajustes -> TelaAjustes(vm)
        Tela.Licencas -> TelaLicencas(vm)
        Tela.Sobre -> TelaSobreDoApp(vm)
    }
}
