// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import com.appmanager.yrrc.data.Dn
import org.junit.Assert.assertEquals
import org.junit.Test

class DnTest {
    @Test fun simples() {
        val n = Dn.nome("CN=Yago Roberto Reis Costa,O=Apps,L=Belo Horizonte,ST=MG,C=BR")
        assertEquals("Yago Roberto Reis Costa", n.nome)
        assertEquals("Apps", n.organizacao)
        assertEquals("Belo Horizonte", n.cidade)
        assertEquals("MG", n.estado)
        assertEquals("BR", n.pais)
    }

    @Test fun virgulaEscapada() {
        val n = Dn.nome("CN=Android Debug,O=Empresa\\, Ltda,C=US")
        assertEquals("Empresa, Ltda", n.organizacao)
        assertEquals("Android Debug", n.nome)
    }

    @Test fun hexadecimal() = assertEquals("Sao Paulo", Dn.nome("L=Sa\\6F Paulo").cidade)

    @Test fun faltando() = assertEquals(null, Dn.nome("CN=Só nome").pais)
}
