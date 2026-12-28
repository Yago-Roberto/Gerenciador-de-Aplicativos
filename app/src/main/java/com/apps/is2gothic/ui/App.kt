// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun App(vm: AppsVM) {
    var progresso by remember { mutableFloatStateOf(0f) }
    val profundidade = vm.pilha.size

    // Voltar com a prévia do sistema: a tela encolhe enquanto o gesto acontece
    PredictiveBackHandler(enabled = profundidade > 1 || vm.selecionando || vm.aba != 0) { eventos ->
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

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = vm.pilha.size to vm.pilha.last(),
            transitionSpec = {
                if (targetState.first > initialState.first) (slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(220))) togetherWith fadeOut(tween(180))
                else fadeIn(tween(220)) togetherWith (slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(200)))
            },
            contentKey = { it },
            label = "telas",
        ) { (nivel, tela) ->
            val topo = nivel == vm.pilha.size && profundidade > 1
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    if (topo && progresso > 0f) {
                        val s = 1f - 0.1f * progresso
                        scaleX = s; scaleY = s
                        translationY = size.height * 0.06f * progresso
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        shape = RoundedCornerShape((32 * progresso).dp)
                        clip = true
                    }
                }.background(MaterialTheme.colorScheme.background)
            ) {
                when (tela) {
                    Tela.Inicio -> Inicio(vm)
                    Tela.Pesquisa -> TelaPesquisa(vm)
                    is Tela.Detalhes -> TelaDetalhes(vm, tela.pacote)
                    is Tela.Permissoes -> TelaPermissoes(vm, tela.pacote)
                    is Tela.Componentes -> TelaComponentes(vm, tela.pacote)
                    is Tela.Manifesto -> TelaManifesto(vm, tela.pacote)
                    is Tela.Certificado -> TelaCertificado(vm, tela.pacote)
                    Tela.Licencas -> TelaLicencas(vm)
                }
            }
        }
    }
}
