// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

/**
 * Uma das partes da tela dividida em duas, para o que aparece dentro dela se arrumar no espaço que tem.
 * [voltar]: o botão que ela mostra, a seta ou o X; nulo quando não há para onde voltar.
 * [trilho]: a troca entre Apps, Ferramentas e Ajustes já está numa coluna ao lado.
 * [embaixo]: fica na metade de baixo, sem a barra de status por cima.
 */
data class Parte(val largura: Dp, val altura: Dp, val voltar: G? = null, val trilho: Boolean = false, val colunas: Int = 1, val embaixo: Boolean = false)

/** Nulo quando a tela não está dividida. */
val LocalParte = compositionLocalOf<Parte?> { null }

/**
 * O tamanho da janela, em pixels, medido pelo espaço que o app ocupa. O do `LocalWindowInfo` depende de um aviso que,
 * em Androids mais antigos como o 12, passa pelo aplicativo e não pela tela: ao dobrar ou girar, ele poderia ficar com a medida antiga.
 */
val LocalJanela = compositionLocalOf<IntSize?> { null }

@Composable
fun tamanhoJanela(): IntSize = LocalJanela.current ?: LocalWindowInfo.current.containerSize
