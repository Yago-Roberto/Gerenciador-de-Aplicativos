// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import android.content.pm.PackageInstaller
import com.appmanager.yrrc.data.Acesso
import com.appmanager.yrrc.data.Analise
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Armazenamento
import com.appmanager.yrrc.data.Estatisticas
import com.appmanager.yrrc.data.Evento
import com.appmanager.yrrc.data.Grupo
import com.appmanager.yrrc.data.Instalador
import com.appmanager.yrrc.data.Memoria
import com.appmanager.yrrc.data.ParteApk
import com.appmanager.yrrc.data.Partes
import com.appmanager.yrrc.data.Permissoes
import com.appmanager.yrrc.data.Recusa
import com.appmanager.yrrc.data.Uso
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

private const val HORA = 3_600_000L
private const val DIA = 24 * HORA

private fun app(pacote: String, alvo: Int = 36, minimo: Int = 26, instalado: Long = 0, splits: Int = 0) = App(
    pacote, pacote, "1.0", 1, sistema = false, sistemaAtualizado = false, ativado = true, instalado = instalado, atualizado = instalado,
    tamanho = 0, splits = splits, uid = 10_000, alvo = alvo, minimo = minimo, categoria = 0, local = 0, instalador = null, apk = "", partes = emptyList(),
)

class UsoTest {
    private val dias = LongArray(3) { it * DIA }
    private fun abriu(p: String, h: Long, tela: String = "t") = Evento(p, tela, h, Evento.Tipo.Abriu)
    private fun saiu(p: String, h: Long, tela: String = "t") = Evento(p, tela, h, Evento.Tipo.Saiu)

    @Test fun somaOTempoDeCadaDia() {
        val s = Uso.somar(listOf(abriu("a", HORA), saiu("a", 3 * HORA), abriu("a", DIA + HORA), saiu("a", DIA + 2 * HORA)), dias, 3 * DIA)
        assertArrayEquals(longArrayOf(2 * HORA, HORA, 0), s.apps["a"])
        assertEquals(3 * HORA, s.doApp("a"))
        // O dia sem uso não puxa a média para baixo
        assertEquals(3 * HORA / 2, s.media())
    }

    @Test fun umaTelaPorCimaDaOutraNaoContaDuasVezes() {
        // A segunda tela entra antes de a primeira sair, como o Android faz
        val s = Uso.somar(listOf(abriu("a", 0, "x"), abriu("a", HORA, "y"), saiu("a", HORA + 5, "x"), saiu("a", 2 * HORA, "y")), dias, 3 * DIA)
        assertEquals(2 * HORA, s.doApp("a"))
    }

    @Test fun parteNaMeiaNoite() {
        val s = Uso.somar(listOf(abriu("a", DIA - HORA), saiu("a", DIA + 2 * HORA)), dias, 3 * DIA)
        assertArrayEquals(longArrayOf(HORA, 2 * HORA, 0), s.apps["a"])
    }

    @Test fun oQueEstaAbertoContaAteAgora() {
        val s = Uso.somar(listOf(abriu("a", 2 * DIA)), dias, 2 * DIA + HORA)
        assertEquals(HORA, s.total(2))
    }

    @Test fun desligarFechaTudo() {
        val s = Uso.somar(listOf(abriu("a", 0), Evento("", "", HORA, Evento.Tipo.Desligou), saiu("a", 5 * HORA)), dias, 3 * DIA)
        assertEquals(HORA, s.doApp("a"))
    }

    @Test fun saidaSemEntradaNaoConta() {
        val s = Uso.somar(listOf(saiu("a", HORA)), dias, 3 * DIA)
        assertTrue(s.apps.isEmpty())
        assertEquals(0L, s.media())
    }

    @Test fun osDiasSeguemOCalendario() {
        val antes = TimeZone.getDefault()
        try {
            // Na mudança do horário de verão um dia tem 23 horas e outro 25
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            val c = Calendar.getInstance().apply { clear(); set(2026, Calendar.NOVEMBER, 3, 15, 30) }
            val d = Uso.comecos(c.timeInMillis)
            assertEquals(7, d.size)
            d.forEach { ms -> c.timeInMillis = ms; assertEquals(0, c.get(Calendar.HOUR_OF_DAY)) }
            assertEquals(3, c.get(Calendar.DAY_OF_MONTH))
            assertEquals(25 * HORA, d[5] - d[4])
        } finally { TimeZone.setDefault(antes) }
    }
}

class PartesTest {
    private fun p(vararg splits: String?) = splits.map { ParteApk(if (it == null) "base.apk" else "split_$it.apk", it) }
    private fun escolher(l: List<ParteApk>, abis: List<String> = listOf("arm64-v8a", "armeabi-v7a"), dpi: Int = 450, linguas: List<String> = listOf("pt")) = Partes.escolher(l, abis, dpi, linguas)

    @Test fun soOQueEDoAparelho() {
        val e = escolher(p(null, "config.arm64_v8a", "config.armeabi_v7a", "config.x86", "config.xhdpi", "config.xxhdpi", "config.xxxhdpi", "config.pt", "config.en"))
        assertEquals(listOf(null, "config.arm64_v8a", "config.xxhdpi", "config.pt"), e.partes.map { it.split })
        assertTrue(e.serve)
    }

    @Test fun semOProcessadorNaoServe() {
        assertFalse(escolher(p(null, "config.x86_64")).serve)
        assertEquals("config.armeabi_v7a", escolher(p(null, "config.armeabi_v7a")).partes[1].split)
    }

    @Test fun densidadeAcimaDeTodasUsaAMaior() = assertEquals("config.hdpi", escolher(p(null, "config.mdpi", "config.hdpi"), dpi = 640).partes[1].split)

    @Test fun cadaModuloTemAsSuasPartes() {
        val e = escolher(p(null, "camera", "camera.config.arm64_v8a", "camera.config.x86", "config.arm64_v8a"))
        assertEquals(setOf(null, "camera", "camera.config.arm64_v8a", "config.arm64_v8a"), e.partes.map { it.split }.toSet())
    }

    @Test fun idiomasComRegiaoECodigosAntigos() {
        assertEquals(2, escolher(p(null, "config.pt_BR")).partes.size)
        assertEquals(2, escolher(p(null, "config.iw"), linguas = listOf("he")).partes.size)
    }

    @Test fun semPrincipalNaoHaOQueInstalar() = assertFalse(escolher(p("config.pt")).serve)

    @Test fun nomeDaPartePeloArquivo() {
        assertEquals("config.pt", Partes.peloNome("splits/split_config.pt.apk"))
        assertNull(Partes.peloNome("com.exemplo.apk"))
    }
}

class PermissoesTest {
    private val fina = "android.permission.ACCESS_FINE_LOCATION"
    private val fundo = "android.permission.ACCESS_BACKGROUND_LOCATION"

    @Test fun umaConcedidaBasta() {
        assertEquals(Acesso("a", true), Permissoes.noGrupo("a", Grupo.Contatos, mapOf("android.permission.READ_CONTACTS" to true, "android.permission.WRITE_CONTACTS" to false)))
        assertEquals(Acesso("a", false), Permissoes.noGrupo("a", Grupo.Camera, mapOf("android.permission.CAMERA" to false)))
        assertNull(Permissoes.noGrupo("a", Grupo.Camera, mapOf(fina to true)))
    }

    @Test fun localizacaoOTempoTodo() {
        assertTrue(Permissoes.noGrupo("a", Grupo.Localizacao, mapOf(fina to true, fundo to true))!!.sempre)
        assertFalse(Permissoes.noGrupo("a", Grupo.Localizacao, mapOf(fina to true, fundo to false))!!.sempre)
    }

    @Test fun listaDeComponentesDoSistema() {
        assertEquals(setOf("com.a", "com.b"), Permissoes.componentes("com.a/.Leitor:com.a/.Outro:com.b/com.b.X"))
        assertTrue(Permissoes.componentes(null).isEmpty() && Permissoes.componentes("").isEmpty())
    }
}

class MemoriaTest {
    @Test fun paradosHaMaisDeUmMes() {
        val agora = 100 * DIA
        val apps = listOf(app("novo", instalado = 90 * DIA), app("usado"), app("parado"), app("nunca"))
        val r = Memoria.parados(apps, mapOf("usado" to 80 * DIA, "parado" to 20 * DIA), agora)
        assertEquals(listOf("nunca", "parado"), r.map { it.first.pacote })
        assertNull(r[0].second)
    }

    @Test fun oQueSobraNuncaENegativo() {
        assertEquals(50L, Armazenamento(200, 100, Armazenamento.Partes(20, 10, 5, 15)).outros)
        assertEquals(0L, Armazenamento(200, 190, Armazenamento.Partes(20, 10, 5, 15)).outros)
    }
}

class EstatisticasTest {
    @Test fun versoesDaMaisNovaParaAMaisAntiga() {
        val apps = listOf(28, 29, 30, 31, 33, 34, 34, 35, 36).mapIndexed { i, v -> app("a$i", alvo = v) }
        val f = Estatisticas.porVersao(apps, { it.alvo }) { "$it" }
        assertEquals(listOf("36", "35", "34", "33", "31", "30 ou menos"), f.map { it.rotulo })
        assertEquals(apps.size, f.sumOf { it.apps.size })
    }

    @Test fun asMenoresViramOutras() {
        val apps = (1..8).flatMap { n -> List(n) { app("a$n-$it", alvo = n) } }
        val f = Estatisticas.porNome(apps) { "loja ${it.alvo}" }
        assertEquals(Estatisticas.BARRAS, f.size)
        assertEquals("loja 8", f.first().rotulo)
        assertEquals("Outras" to 6, f.last().let { it.rotulo to it.apps.size })
    }
}

class AnaliseTest {
    @Test fun porQueNaoInstala() {
        assertNull(Analise.recusa(app("a"), true, 36))
        assertEquals(Recusa.AndroidMinimo(34), Analise.recusa(app("a", minimo = 34), true, 31))
        assertEquals(Recusa.Processador, Analise.recusa(app("a"), false, 36))
        assertEquals(Recusa.AndroidAlvo(23), Analise.recusa(app("a", alvo = 23), true, 35))
        assertNull(Analise.recusa(app("a", alvo = 23), true, 34))
        assertNull(Analise.recusa(app("a", alvo = 22), true, 33))
    }

    @Test fun processadorDasBibliotecas() {
        assertEquals("arm64-v8a", Analise.processador("lib/arm64-v8a/libx.so"))
        assertNull(Analise.processador("lib/x.so"))
        assertNull(Analise.processador("assets/lib/arm64-v8a/libx.so"))
    }

    @Test fun motivosDoInstalador() {
        assertNull(Instalador.motivo(PackageInstaller.STATUS_FAILURE_ABORTED, "INSTALL_FAILED_ABORTED: User rejected permissions"))
        assertTrue(Instalador.motivo(PackageInstaller.STATUS_FAILURE_INVALID, "INSTALL_FAILED_MISSING_SPLIT")!!.startsWith("Faltam partes"))
        assertTrue(Instalador.motivo(PackageInstaller.STATUS_FAILURE_CONFLICT, null)!!.contains("outra assinatura"))
        assertTrue(Instalador.motivo(PackageInstaller.STATUS_FAILURE, "X")!!.endsWith(": X"))
    }
}
