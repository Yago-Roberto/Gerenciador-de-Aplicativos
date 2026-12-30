// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.appmanager.yrrc.data.Analise
import com.appmanager.yrrc.data.ArquivoInvalido
import com.appmanager.yrrc.data.Certificados
import com.appmanager.yrrc.data.Manifesto
import com.appmanager.yrrc.data.Memoria
import com.appmanager.yrrc.data.Pacotes
import com.appmanager.yrrc.data.Permissoes
import com.appmanager.yrrc.data.Uso
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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

    @Test fun analisaUmApk(): Unit = runBlocking {
        val eu = Pacotes.um(ctx, ctx.packageName)!!
        val a = Analise.ler(ctx, Uri.fromFile(File(eu.apk)))
        assertEquals(ctx.packageName, a.app.pacote)
        assertTrue(a.mesmaVersao)
        assertEquals(true, a.mesmaChave)
        assertNull(a.recusa)
        assertTrue("A mesma versão não pede nada de novo", a.novas.isEmpty())
        assertEquals(1, a.arquivos.size)
        Analise.limpar(ctx)
    }

    @Test fun analisaUmPacoteComApkDentro(): Unit = runBlocking {
        val eu = Pacotes.um(ctx, ctx.packageName)!!
        val pacote = File(ctx.cacheDir, "teste.apks")
        ZipOutputStream(pacote.outputStream()).use { z -> z.putNextEntry(ZipEntry("base.apk")); File(eu.apk).inputStream().use { it.copyTo(z) }; z.closeEntry() }
        val a = Analise.ler(ctx, Uri.fromFile(pacote))
        assertEquals(ctx.packageName, a.app.pacote)
        assertEquals(0, a.deFora)
        assertNull(a.recusa)
        pacote.delete(); Analise.limpar(ctx)
    }

    @Test fun recusaUmArquivoQualquer(): Unit = runBlocking {
        val f = File(ctx.cacheDir, "foto.apk").apply { writeText("não é um zip") }
        val erro = runCatching { Analise.ler(ctx, Uri.fromFile(f)) }.exceptionOrNull()
        assertTrue("$erro", erro is ArquivoInvalido)
        f.delete()
    }

    @Test fun ferramentasLeemOAparelho() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("appops set ${ctx.packageName} GET_USAGE_STATS allow").close()
        val fim = System.currentTimeMillis() + 10_000
        while (!Uso.liberado(ctx) && System.currentTimeMillis() < fim) Thread.sleep(200)
        assertTrue("O acesso a uso não foi liberado", Uso.liberado(ctx))
        val m = Memoria.ler(ctx, listOf(ctx.packageName))
        assertTrue(m.disco.total > 0 && m.disco.livre in 1 until m.disco.total)
        assertNotNull("Com o acesso liberado, o espaço vem dividido", m.disco.partes)
        assertTrue(m.ramUsada in 1 until m.ramTotal)
        assertTrue(m.apps.getValue(ctx.packageName).app > 0)
        assertNotNull(Uso.semana(ctx))
        assertNotNull(Uso.internet(ctx))
        val painel = Permissoes.painel(ctx)
        assertTrue("Nenhum app pede câmera", painel.grupos.values.any { it.isNotEmpty() })
        assertTrue("O próprio app tem acesso a uso", painel.especiais.values.flatten().any { it.pacote == ctx.packageName && it.permitido })
    }
}
