// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import androidx.compose.ui.unit.dp
import com.appmanager.yrrc.ui.Arranjo
import com.appmanager.yrrc.ui.Dobra
import com.appmanager.yrrc.ui.Tela
import com.appmanager.yrrc.ui.arranjo
import com.appmanager.yrrc.ui.TRILHO
import com.appmanager.yrrc.ui.esquerda
import com.appmanager.yrrc.ui.partes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArranjoTest {
    private val meia = Dobra(vertical = false, meioAberta = true, inicio = 375.dp, fim = 375.dp)

    @Test fun cadaTamanhoTemOSeu() {
        assertEquals(Arranjo.CELULAR, arranjo(412.dp, 915.dp, null))
        assertEquals(Arranjo.CELULAR, arranjo(890.dp, 411.dp, null))
        assertEquals(Arranjo.TABLET, arranjo(1280.dp, 800.dp, null))
        assertEquals(Arranjo.TABLET, arranjo(800.dp, 1280.dp, null))
        assertEquals(Arranjo.LIVRO, arranjo(750.dp, 832.dp, Dobra(true, false, 375.dp, 375.dp)))
        assertEquals(Arranjo.CELULAR, arranjo(640.dp, 360.dp, null))
    }

    @Test fun meioAberto() {
        assertEquals(Arranjo.MESA, arranjo(832.dp, 750.dp, meia))
        assertEquals(Arranjo.FLIP, arranjo(412.dp, 960.dp, meia.copy(inicio = 480.dp, fim = 480.dp)))
        // Aberta de todo, a dobra não divide nada
        assertEquals(Arranjo.CELULAR, arranjo(412.dp, 960.dp, meia.copy(meioAberta = false)))
    }

    @Test fun aDivisaoSegueADobra() {
        // A coluna de abas (TRILHO) fica à esquerda; a dobra continua separando as duas partes
        assertEquals((370.dp - TRILHO) to 10.dp, esquerda(Arranjo.LIVRO, 750.dp, Dobra(true, false, 370.dp, 380.dp)))
        assertEquals((750.dp - TRILHO) / 2 to 0.dp, esquerda(Arranjo.LIVRO, 750.dp, null))
        // Tablet: 38% a partir de 960 dp, 42% abaixo
        assertEquals((1280.dp - TRILHO) * 0.38f to 0.dp, esquerda(Arranjo.TABLET, 1280.dp, null))
        assertEquals((800.dp - TRILHO) * 0.42f to 0.dp, esquerda(Arranjo.TABLET, 800.dp, null))
    }

    @Test fun semNadaAbertoADireitaMostraASozinha() {
        val p = partes(Arranjo.TABLET, listOf(Tela.Inicio), Tela.Painel)
        assertEquals(1 to Tela.Inicio, p.esquerda)
        assertEquals(2 to Tela.Painel, p.direita)
        assertNull(partes(Arranjo.TABLET, listOf(Tela.Inicio), null).direita)
    }

    @Test fun noLivroATelaDeDentroEmpurraALista() {
        val pilha = listOf(Tela.Inicio, Tela.Detalhes("a"), Tela.Permissoes("a"))
        val livro = partes(Arranjo.LIVRO, pilha, null)
        assertTrue(livro.desliza)
        assertEquals(2 to Tela.Detalhes("a"), livro.esquerda)
        assertEquals(3 to Tela.Permissoes("a"), livro.direita)
        val tablet = partes(Arranjo.TABLET, pilha, null)
        assertFalse(tablet.desliza)
        assertEquals(1 to Tela.Inicio, tablet.esquerda)
        assertEquals(3 to Tela.Permissoes("a"), tablet.direita)
    }

    @Test fun aPesquisaFicaNoLugarDaLista() {
        val p = partes(Arranjo.TABLET, listOf(Tela.Inicio, Tela.Pesquisa, Tela.Detalhes("a")), null)
        assertEquals(2 to Tela.Pesquisa, p.esquerda)
    }
}
