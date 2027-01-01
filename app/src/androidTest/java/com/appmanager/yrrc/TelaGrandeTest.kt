// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import android.content.Intent
import android.graphics.Bitmap
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.data.Filtro
import com.appmanager.yrrc.ui.Tela
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Muda o tamanho da tela com o app aberto, como acontece ao abrir e fechar um dobrável, e confere que a arrumação
 * acompanha e que nada se perde. Os prints ficam na mesma pasta dos outros.
 */
@RunWith(AndroidJUnit4::class)
class TelaGrandeTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext

    private fun shell(cmd: String) = inst.uiAutomation.executeShellCommand(cmd).close()

    /** Tamanho em dp, com a densidade fixa em 240: o Android 12 só aceita até o dobro da largura do aparelho. */
    private fun tela(largura: Int, altura: Int) { shell("wm density 240"); shell("wm size ${largura * 3 / 2}x${altura * 3 / 2}"); Thread.sleep(2500) }

    @After fun volta() { shell("wm size reset"); shell("wm density reset"); shell("settings put global animator_duration_scale 1"); Thread.sleep(2000) }

    private fun ate(oque: String, condicao: () -> Boolean) {
        val fim = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < fim) { if (condicao()) return; Thread.sleep(300) }
        print("falha_" + oque.filter { it.isLetterOrDigit() })
        assertTrue("$oque; na tela: ${textos(inst.uiAutomation.rootInActiveWindow).takeLast(60)}", condicao())
    }

    /** O Compose não atende a busca por texto do sistema, por isso a árvore é percorrida nó a nó. */
    private fun textos(no: AccessibilityNodeInfo?): List<String> =
        if (no == null) emptyList() else listOfNotNull(no.text?.toString().takeIf { no.isVisibleToUser }) + (0 until no.childCount).flatMap { textos(no.getChild(it)) }

    private fun naTela(texto: String) = texto in textos(inst.uiAutomation.rootInActiveWindow)

    private fun print(nome: String) {
        inst.waitForIdleSync()
        val b: Bitmap = inst.uiAutomation.takeScreenshot() ?: return
        val pasta = File(ctx.getExternalFilesDir(null), "prints").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun mudaDeTamanhoComOAppAberto() {
        val eu = ctx.packageName
        shell("settings put global animator_duration_scale 0")
        shell("appops set $eu GET_USAGE_STATS allow")
        shell("cmd uimode night no")
        tela(411, 890)
        val cena = ActivityScenario.launch<MainActivity>(Intent(ctx, MainActivity::class.java))
        lateinit var primeira: MainActivity
        cena.onActivity { primeira = it }
        ate("carregou os apps") { !primeira.vm.carregando && primeira.vm.apps.isNotEmpty() }
        cena.onActivity { a ->
            Ajustes.filtro(Filtro.Todos); Ajustes.grade(false)
            a.vm.mudarAba(0); a.vm.abrir(Tela.Detalhes(eu)); a.vm.ir(Tela.Permissoes(eu))
        }
        ate("celular mostra só as permissões") { naTela("Permissões") && !naTela("Desinstalar") && !naTela("Usuário") }

        tela(750, 832)
        ate("dobrável aberto mostra os detalhes ao lado das permissões") { naTela("Permissões") && naTela("Desinstalar") && !naTela("Usuário") }
        cena.onActivity { assertSame("a tela não pode recomeçar", primeira, it); assertEquals(Tela.Permissoes(eu), it.vm.pilha.last()) }
        print("grande_dobravel_permissoes")
        inst.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        ate("voltar traz a lista de volta") { naTela("Usuário") && naTela("Desinstalar") }
        print("grande_dobravel")

        tela(890, 411)
        ate("celular deitado mostra uma tela por vez") { naTela("Desinstalar") && !naTela("Usuário") }
        cena.onActivity { assertSame("a tela não pode recomeçar", primeira, it) }
        print("deitado_detalhes")
        inst.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        ate("celular deitado tem a barra de Apps e Ferramentas embaixo") { naTela("Usuário") && naTela("Ferramentas") }
        print("deitado")
        cena.onActivity { it.vm.mudarAba(1) }
        ate("celular deitado mostra as ferramentas") { naTela("Uso dos apps") }
        print("deitado_ferramentas")
        cena.onActivity { it.vm.mudarAba(0) }

        tela(1280, 800)
        ate("tablet mostra a lista e os blocos") { naTela("Usuário") && naTela("Informações") && naTela("Espaço utilizado") }
        print("grande_tablet")
        cena.onActivity { it.vm.mudarAba(1); it.vm.abrir(Tela.Memoria) }
        ate("tablet mostra as ferramentas e a memória") { naTela("Uso dos apps") && naTela("Memória RAM") }
        print("grande_tablet_memoria")
        tela(800, 1280)
        ate("tablet em pé continua dividido") { naTela("Uso dos apps") && naTela("Memória RAM") }
        print("grande_tablet_em_pe")

        tela(411, 890)
        ate("fechado, volta a ser celular") { naTela("Memória RAM") && !naTela("Uso dos apps") }
        cena.onActivity { assertSame(primeira, it) }
        cena.close()
    }
}
