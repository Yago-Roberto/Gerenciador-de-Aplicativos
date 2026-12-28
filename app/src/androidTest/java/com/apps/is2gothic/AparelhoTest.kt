// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.apps.is2gothic.data.Certificados
import com.apps.is2gothic.data.Manifesto
import com.apps.is2gothic.data.Pacotes
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Leitura de verdade no emulador: lista, manifesto, permissões, componentes e certificado. */
@RunWith(AndroidJUnit4::class)
class AparelhoTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val nomes: Map<Int, String> by lazy { android.R.attr::class.java.fields.associate { it.getInt(null) to it.name } }

    @Test fun listaTemOProprioAppESistema() {
        val todos = Pacotes.todos(ctx)
        assertTrue(todos.any { it.pacote == ctx.packageName })
        assertTrue("Sem apps do sistema: falta a permissão de ver todos os apps", todos.count { it.sistema } > 10)
    }

    @Test fun manifestoDoProprioApp() {
        val a = Pacotes.um(ctx, ctx.packageName)!!
        val xml = Manifesto { nomes[it] }.doApk(a.apk)
        assertTrue(xml, xml.contains("package=\"${ctx.packageName}\""))
        assertTrue(xml, xml.contains("android.permission.QUERY_ALL_PACKAGES"))
        assertTrue(xml, xml.contains("android:exported=\"true\""))
        assertFalse(xml, xml.contains("android.permission.INTERNET\""))
    }

    @Test fun manifestoDeAppDoSistema() {
        val todos = Pacotes.todos(ctx)
        val a = todos.firstOrNull { it.pacote == "com.android.settings" } ?: todos.first { it.pacote == "com.android.shell" }
        val xml = Manifesto { nomes[it] }.doApk(a.apk)
        assertTrue(xml, xml.startsWith("<manifest"))
    }

    @Test fun permissoesEComponentes() {
        val p = Pacotes.permissoes(ctx, ctx.packageName)
        assertTrue(p.any { it.nome == "android.permission.QUERY_ALL_PACKAGES" })
        val c = Pacotes.componentes(ctx, ctx.packageName)
        assertTrue(c.any { it.principal && it.nome.endsWith("MainActivity") })
    }

    @Test fun certificado() {
        val c = Certificados.de(ctx, ctx.packageName)
        assertTrue(c.isNotEmpty())
        assertTrue(c[0].sha256.length == 64)
    }
}
