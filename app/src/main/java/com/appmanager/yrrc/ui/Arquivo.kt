// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appmanager.yrrc.data.ArquivoApk
import com.appmanager.yrrc.data.Instalacao
import com.appmanager.yrrc.data.Instalador
import com.appmanager.yrrc.data.Permissao
import com.appmanager.yrrc.data.Recusa
import com.appmanager.yrrc.data.TipoPermissao
import com.appmanager.yrrc.ui.common.BotaoIcone
import com.appmanager.yrrc.ui.common.Cartao
import com.appmanager.yrrc.ui.common.Divisoria
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.appmanager.yrrc.ui.common.Menu

/** Analisar e instalar: abre um APK ou um pacote com APKs, compara com o instalado e instala. */
@Composable
fun TelaArquivo(vm: AppsVM) {
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.analisar(uri) }
    // Cada programa dá um tipo diferente para APKS, APKM e XAPK, então o seletor mostra todos os arquivos
    val abrir = { escolher.launch(arrayOf("*/*")) }
    val aberto = vm.aberto
    val a = (aberto as? Aberto.Pronto)?.arquivo
    var menu by remember { mutableStateOf(false) }
    val estado = Instalador.estado
    LaunchedEffect(estado) { if (estado is Instalacao.Feita) vm.recarregar() }

    TelaDupla(vm, if (a == null) "Analisar e instalar" else "Arquivo APK", null, acoes = if (a == null) null else ({
        Box {
            BotaoIcone(G.More, { menu = true })
            Menu(menu, { menu = false }) { DropdownMenuItem({ Text("Abrir outro arquivo") }, { menu = false; abrir() }) }
        }
    }), rodape = if (a == null) null else ({ BotaoInstalar(vm, a, estado) }), resumo = {
        when (aberto) {
            Aberto.Nenhum -> item {
                Convite(G.Instalar, "Abra um APK, APKS, APKM ou XAPK", "Veja o que o app pede e o que muda em relação ao instalado, antes de instalar.", "Escolher arquivo", abrir)
            }
            Aberto.Lendo -> item {
                Column(Modifier.fillMaxWidth().padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Nota("Lendo o arquivo…")
                }
            }
            is Aberto.Erro -> item { Convite(G.Alerta, "Não deu para abrir", aberto.mensagem, "Escolher outro arquivo", abrir) }
            is Aberto.Pronto -> {
                item { Identidade(aberto.arquivo.app.apk, aberto.arquivo.app.nome, listOf(aberto.arquivo.app.pacote, "${aberto.arquivo.nome} · ${tamanho(LocalContext.current, aberto.arquivo.bytes)}")) }
                if (estado is Instalacao.Falhou) item { Falha(estado.motivo) }
                item { Comparacao(aberto.arquivo) }
            }
        }
    }, lista = {
        if (a != null) {
            item { Atalhos(vm, a.app.apk) }
            item { Informacoes(a.app, null, null, colunas(), doArquivo = true) }
        }
    })
}

@Composable
private fun Convite(g: G, t: String, apoio: String, botao: String, aoTocar: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Vazio(g, t, apoio)
        BotaoPilula(botao, G.Pasta, aoTocar)
    }
}

@Composable
private fun Falha(motivo: String) {
    val cs = MaterialTheme.colorScheme
    Cartao(Modifier.padding(bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth().background(cs.errorContainer).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(G.Alerta, cs.onErrorContainer, size = 22.dp)
            Spacer(Modifier.width(14.dp))
            Text(motivo, Modifier.weight(1f), fontSize = 14.5.sp, lineHeight = 20.sp, color = cs.onErrorContainer)
        }
    }
}

/** Versão instalada ao lado da do arquivo, e o que a pessoa precisa saber antes de instalar. */
@Composable
private fun Comparacao(a: ArquivoApk) {
    val cs = MaterialTheme.colorScheme
    val verde = if (cs.background.luminance() < 0.5f) Color(0xFF8FD9AE) else Color(0xFF1D7F4E)
    val i = a.instalado
    Cartao(Modifier.padding(bottom = 4.dp)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Versao("Instalado", if (i == null) "Nenhum" else "${i.versao} (${i.codigo})", Modifier.weight(1f), TextAlign.Start)
                Glyph(G.Seta, cs.primary, Modifier.padding(horizontal = 10.dp), size = 20.dp)
                Versao("Este arquivo", "${a.app.versao} (${a.app.codigo})", Modifier.weight(1f), TextAlign.End)
            }
            Spacer(Modifier.height(14.dp))
            Divisoria(0.dp)
            Spacer(Modifier.height(8.dp))
            when (val r = a.recusa) {
                null -> Aviso(G.Check, verde, "Serve neste aparelho (Android ${versaoAndroid(a.app.minimo)} ou mais)")
                is Recusa.AndroidMinimo -> Aviso(G.Alerta, cs.error, "Pede o Android ${versaoAndroid(r.api)} ou mais novo; este aparelho tem o ${versaoAndroid(android.os.Build.VERSION.SDK_INT)}")
                is Recusa.AndroidAlvo -> Aviso(G.Alerta, cs.error, "Feito para o Android ${versaoAndroid(r.api)}, antigo demais para este sistema instalar")
                Recusa.Processador -> Aviso(G.Alerta, cs.error, "Não tem versão para o processador deste aparelho")
            }
            when (a.mesmaChave) {
                true -> Aviso(G.Check, verde, if (a.maisAntigo) "Mesma assinatura do instalado" else "Mesma assinatura: atualiza sem perder dados")
                false -> Aviso(G.Alerta, cs.error, "Outra assinatura: só instala se você desinstalar o atual, e os dados dele se perdem")
                null -> Aviso(G.Info, cs.onSurfaceVariant, "Este app ainda não está instalado")
            }
            if (a.maisAntigo) Aviso(G.Alerta, cs.error, "Mais antigo que o instalado: o Android não volta de versão sem desinstalar, e os dados se perdem")
            if (a.mesmaVersao) Aviso(G.Info, cs.onSurfaceVariant, "Esta versão já está instalada")
            if (i != null) { val (t, sensivel) = novas(a.novas); Aviso(G.Escudo, if (sensivel) cs.error else cs.onSurfaceVariant, t) }
            if (a.deFora > 0) Aviso(G.Camadas, cs.onSurfaceVariant, "${contagem(a.arquivos.size, "parte", "partes")} para este aparelho; ${contagem(a.deFora, "outra fica", "outras ficam")} de fora")
            if (a.temObb) Aviso(G.Alerta, cs.error, "Traz arquivos de dados (OBB) que o Android não deixa instalar por aqui: o app pode pedir para baixá-los")
        }
    }
}

/** As permissões que o app instalado não pede, com o nome das que o Android trata como sensíveis. */
private fun novas(l: List<Permissao>): Pair<String, Boolean> {
    val sensiveis = l.filter { it.tipo != TipoPermissao.Normal }
    val nomes = sensiveis.map { it.rotulo ?: it.nome.substringAfterLast('.') }
    return when {
        l.isEmpty() -> "Nenhuma permissão nova" to false
        sensiveis.isEmpty() -> "${contagem(l.size, "permissão nova", "permissões novas")}, nenhuma sensível" to false
        else -> "${if (sensiveis.size == 1) "Permissão nova" else "Permissões novas"}: ${nomes.take(4).joinToString("; ")}${if (nomes.size > 4) " e mais ${nomes.size - 4}" else ""}" to true
    }
}

@Composable
private fun Versao(rotulo: String, valor: String, modifier: Modifier, lado: TextAlign) {
    val cs = MaterialTheme.colorScheme
    Column(modifier) {
        Text(rotulo, Modifier.fillMaxWidth(), fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = lado)
        Text(valor, Modifier.fillMaxWidth(), fontSize = 17.sp, color = cs.onBackground, textAlign = lado, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Aviso(g: G, cor: Color, t: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Glyph(g, cor, size = 20.dp)
        Spacer(Modifier.width(14.dp))
        Text(t, Modifier.weight(1f), fontSize = 14.5.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onBackground)
    }
}

/** O botão de baixo diz o que vai acontecer: instalar, atualizar, tirar o app que impede, ou abrir o que instalou. */
@Composable
private fun BotaoInstalar(vm: AppsVM, a: ArquivoApk, estado: Instalacao) {
    val ctx = LocalContext.current
    val i = a.instalado
    val impede = i != null && (a.mesmaChave == false || a.maisAntigo)
    val m = Modifier.padding(horizontal = 16.dp).widthIn(max = 460.dp).fillMaxWidth()
    when {
        estado is Instalacao.Copiando -> BotaoPilula("Preparando… ${(estado.parte * 100).toInt()}%", null, {}, m, destaque = false)
        estado is Instalacao.Feita && i != null -> BotaoPilula("Abrir ${a.app.nome}", G.Abrir, { abrirApp(ctx, i) }, m)
        a.recusa != null -> BotaoPilula("Não instala neste aparelho", null, null, m, destaque = false)
        impede && (!i.sistema || i.sistemaAtualizado) -> BotaoPilula(if (i.sistema) "Desfazer as atualizações do atual" else "Desinstalar o atual", G.Trash, { desinstalar(ctx, i) }, m, destaque = false)
        impede -> BotaoPilula("Não substitui o app do sistema", null, null, m, destaque = false)
        else -> BotaoPilula(
            when {
                estado == Instalacao.Confirmando -> "Confirme na janela do Android"
                i == null -> "Instalar"
                a.mesmaVersao -> "Instalar de novo"
                else -> "Atualizar para a ${a.app.versao}"
            }, G.Instalar, { vm.instalar(a) }, m,
        )
    }
}
