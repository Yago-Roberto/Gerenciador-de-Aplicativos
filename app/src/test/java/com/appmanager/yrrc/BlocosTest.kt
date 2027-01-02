// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2027 Yago Roberto Reis Costa
package com.appmanager.yrrc

import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Ordem
import com.appmanager.yrrc.data.Periodo
import com.appmanager.yrrc.data.agrupar
import com.appmanager.yrrc.data.letraDe
import com.appmanager.yrrc.data.nomeDoPeriodo
import com.appmanager.yrrc.data.periodo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class BlocosTest {
    private val zona = ZoneId.of("America/Sao_Paulo")
    private val br = Locale.forLanguageTag("pt-BR")
    // Quinta-feira; no Brasil a semana começa no domingo, aqui o dia 03/01/2027
    private val hoje = LocalDate.of(2027, 1, 7)

    private fun ms(d: LocalDate, hora: Int = 12) = d.atTime(hora, 0).atZone(zona).toInstant().toEpochMilli()
    private fun app(nome: String, atualizado: Long, tamanho: Long = 1) =
        App(nome, nome, "1", 1, false, false, true, atualizado, atualizado, tamanho, 0, 0, 0, 0, 0, 0, null, "", emptyList())

    @Test fun periodos() {
        assertEquals(Periodo.Hoje, periodo(ms(hoje, 0), hoje, zona, br))
        assertEquals(Periodo.Hoje, periodo(ms(hoje.plusDays(3)), hoje, zona, br))
        assertEquals(Periodo.Ontem, periodo(ms(hoje.minusDays(1), 23), hoje, zona, br))
        assertEquals(Periodo.EstaSemana, periodo(ms(LocalDate.of(2027, 1, 3)), hoje, zona, br))
        assertEquals(Periodo.Mes(2027, 1), periodo(ms(LocalDate.of(2027, 1, 2)), hoje, zona, br))
        assertEquals(Periodo.Mes(2026, 12), periodo(ms(LocalDate.of(2026, 12, 20)), hoje, zona, br))
    }

    @Test fun nomes() {
        assertEquals("Esta semana", nomeDoPeriodo(Periodo.EstaSemana, hoje, br))
        assertEquals("Janeiro", nomeDoPeriodo(Periodo.Mes(2027, 1), hoje, br))
        assertEquals("Dezembro de 2026", nomeDoPeriodo(Periodo.Mes(2026, 12), hoje, br))
        assertEquals("E", letraDe("Édito"))
        assertEquals("#", letraDe("9GAG"))
        assertEquals("#", letraDe(""))
    }

    @Test fun cartoesPorData() {
        val lista = listOf(
            app("a", ms(hoje)), app("b", ms(hoje)), app("c", ms(hoje.minusDays(1))),
            app("d", ms(LocalDate.of(2027, 1, 4))), app("e", ms(LocalDate.of(2026, 12, 2))), app("f", ms(LocalDate.of(2026, 12, 1))),
        )
        val b = agrupar(lista, Ordem.Atualizacao, hoje, zona, br)
        assertEquals(listOf("Hoje", "Ontem", "Esta semana", "Dezembro de 2026"), b.map { it.nome })
        assertEquals(listOf(2, 1, 1, 2), b.map { it.apps.size })
    }

    @Test fun cartoesPorLetraETamanho() {
        val lista = listOf(app("Agenda", 0), app("Álbum", 0), app("Banco", 0))
        assertEquals(listOf("A", "B"), agrupar(lista, Ordem.Nome, hoje, zona, br).map { it.nome })
        val t = agrupar(lista, Ordem.Tamanho, hoje, zona, br)
        assertEquals(1, t.size); assertEquals(null, t[0].nome)
    }
}
