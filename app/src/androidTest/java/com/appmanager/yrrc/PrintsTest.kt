// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.data.Filtro
import com.appmanager.yrrc.ui.Tela
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Abre o app e tira prints das telas, nos temas claro e escuro. A CI baixa os prints do emulador. */
@RunWith(AndroidJUnit4::class)
class PrintsTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext

    private fun print(nome: String, espera: Long = 1600) {
        Thread.sleep(espera)
        inst.waitForIdleSync()
        val b: Bitmap = inst.uiAutomation.takeScreenshot() ?: return
        val pasta = File(ctx.getExternalFilesDir(null), "prints").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shell(cmd: String) {
        inst.uiAutomation.executeShellCommand(cmd).close()
        Thread.sleep(1200)
    }

    @Test fun telas() {
        shell("settings put global animator_duration_scale 0")
        // A janela "Pixel Launcher isn't responding" do emulador não pode sair nos prints
        shell("settings put global hide_error_dialogs 1")
        shell("appops set ${ctx.packageName} GET_USAGE_STATS allow")
        val eu = ctx.packageName
        for (tema in listOf("claro", "escuro")) {
            shell("cmd uimode night " + if (tema == "escuro") "yes" else "no")
            val cena = ActivityScenario.launch<MainActivity>(Intent(ctx, MainActivity::class.java))
            val fim = System.currentTimeMillis() + 20_000
            while (System.currentTimeMillis() < fim) {
                var pronto = false
                cena.onActivity { pronto = !it.vm.carregando }
                if (pronto) break
                Thread.sleep(300)
            }
            cena.onActivity { Ajustes.filtro(Filtro.Todos); Ajustes.grade(false); it.vm.aba = 0 }
            print("lista_$tema")
            // Rolada: cartões por data, voltar ao topo e a barra de baixo por cima do conteúdo que some
            shell("input swipe 540 1900 540 400 300")
            print("lista_rolada_$tema")
            shell("input swipe 540 400 540 2000 200"); shell("input swipe 540 400 540 2000 200")
            cena.onActivity { Ajustes.grade(true) }
            print("grade_$tema")
            cena.onActivity { Ajustes.grade(false); Ajustes.filtro(Filtro.Usuario) }
            print("lista_usuario_$tema")
            cena.onActivity { a -> a.vm.selecao.addAll(a.vm.visiveis().take(2).map { it.pacote }) }
            print("selecao_$tema")
            cena.onActivity { it.vm.selecao.clear(); it.vm.ir(Tela.Detalhes(eu)) }
            print("detalhes_$tema")
            shell("input swipe 540 1700 540 500 400")
            print("detalhes_rolado_$tema")
            cena.onActivity { it.vm.ir(Tela.Permissoes(eu)) }
            print("permissoes_$tema")
            cena.onActivity { it.vm.voltar(); it.vm.ir(Tela.Componentes(eu)) }
            print("componentes_$tema")
            // Rolada: as abas viram vidro logo abaixo do título
            shell("input swipe 540 1900 540 600 400")
            print("componentes_rolado_$tema")
            cena.onActivity { it.vm.voltar(); it.vm.ir(Tela.Manifesto(eu)) }
            print("manifesto_$tema")
            cena.onActivity { it.vm.voltar(); it.vm.ir(Tela.Certificado(eu)) }
            print("certificado_$tema")
            cena.onActivity { a -> a.vm.pilha.retainAll(listOf(Tela.Inicio)); a.vm.ir(Tela.Detalhes("com.android.settings")) }
            print("detalhes_sistema_$tema")
            // App do sistema com atualização: o botão vira "Desfazer atualizações", que precisa caber inteiro
            var atualizado: String? = null
            cena.onActivity { a -> atualizado = a.vm.apps.firstOrNull { it.sistemaAtualizado }?.pacote }
            atualizado?.let { p ->
                cena.onActivity { a -> a.vm.pilha.retainAll(listOf(Tela.Inicio)); a.vm.ir(Tela.Detalhes(p)) }
                print("detalhes_atualizado_$tema")
            }
            cena.onActivity { a -> a.vm.pilha.retainAll(listOf(Tela.Inicio)); a.vm.aba = 1 }
            print("ferramentas_$tema")
            for ((nome, tela) in listOf("painel" to Tela.Painel, "permissao" to Tela.NoPainel("Localizacao"), "memoria" to Tela.Memoria, "uso" to Tela.Uso, "estatisticas" to Tela.Estatisticas)) {
                cena.onActivity { it.vm.abrir(tela) }
                print("${nome}_$tema", 3000)
            }
            // Estatísticas rolada: o botão de escolher os apps, sozinho no topo, fica num círculo de vidro
            shell("input swipe 540 1700 540 700 400")
            print("estatisticas_rolado_$tema")
            cena.onActivity { a -> a.vm.abrir(Tela.Arquivo); a.vm.analisar(Uri.fromFile(File(ctx.applicationInfo.sourceDir))) }
            print("arquivo_$tema", 4000)
            cena.onActivity { a -> a.vm.abrir(Tela.Ajustes) }
            print("ajustes_$tema")
            cena.onActivity { a -> a.vm.ir(Tela.Sobre) }
            print("sobre_$tema")
            cena.onActivity { a -> a.vm.voltar() }
            cena.onActivity { it.vm.mudarAba(0); it.vm.ir(Tela.Pesquisa) }
            Thread.sleep(800)
            shell("input text config")
            print("pesquisa_$tema")
            shell("input keyevent 4")
            cena.onActivity { it.vm.pilha.retainAll(listOf(Tela.Inicio)) }
            cena.close()
        }
        shell("cmd uimode night no")
        shell("settings put global animator_duration_scale 1")
    }
}
