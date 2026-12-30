// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.ListaGuardada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ListaGuardadaTest {
    @get:Rule val pasta = TemporaryFolder()

    private val musica = App("org.exemplo.musica", "Música", "1.1.0", 110, false, false, true, 1_000, 2_000, 3_220_000, 2, 10_101, 36, 31, -1, 0, "org.exemplo.loja", "/data/app/m/base.apk", listOf("/data/app/m/a.apk", "/data/app/m/b.apk"))
    private val outro = musica.copy(pacote = "org.exemplo.outro", nome = "Relógio", ativado = false, instalador = null, partes = emptyList(), splits = 0)

    @Test fun voltaIgual() {
        val f = File(pasta.root, "lista")
        ListaGuardada.gravar(f, "pt-BR 1", listOf(musica, outro))
        assertEquals(listOf(musica, outro), ListaGuardada.ler(f, "pt-BR 1"))
        assertNull("Outro idioma: os nomes mudam", ListaGuardada.ler(f, "en-US 1"))
        assertEquals(listOf("lista"), pasta.root.list()!!.toList())
    }

    @Test fun estragadaOuAusenteNaoServe() {
        val f = File(pasta.root, "lista")
        assertNull(ListaGuardada.ler(f, "x"))
        ListaGuardada.gravar(f, "x", listOf(musica, outro))
        f.writeBytes(f.readBytes().copyOf(f.length().toInt() - 20))
        assertNull(ListaGuardada.ler(f, "x"))
    }

    @Test fun soReaproveitaOQueNaoMudou() {
        assertTrue(musica.serve(2_000, 110, musica.apk, musica.partes))
        assertFalse("Atualizado", musica.serve(2_001, 110, musica.apk, musica.partes))
        assertFalse("Outra versão", musica.serve(2_000, 111, musica.apk, musica.partes))
        assertFalse("Outro arquivo", musica.serve(2_000, 110, "/data/app/n/base.apk", musica.partes))
        assertFalse("Outra parte", musica.serve(2_000, 110, musica.apk, musica.partes.take(1)))
    }
}
