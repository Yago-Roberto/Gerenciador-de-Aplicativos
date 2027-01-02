// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import com.tema.yrrc.valores.Medidas
import com.tema.yrrc.AbasFlutuantes
import com.tema.yrrc.Abas
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.LazyListScope
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.Arquivos
import com.appmanager.yrrc.data.Pacotes
import com.tema.yrrc.BarraTopo
import com.tema.yrrc.CoresNoVidro
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.tema.yrrc.MarcarTudo
import com.tema.yrrc.vidroDeJanela
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun avisar(ctx: Context, t: String) = Toast.makeText(ctx, t, Toast.LENGTH_SHORT).show()

fun tamanho(ctx: Context, b: Long): String = Formatter.formatFileSize(ctx, b)

// Datas sempre em português, como o resto do app, mesmo com o aparelho em outra língua
fun dataHora(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, com.appmanager.yrrc.data.PORTUGUES).format(Date(ms))

fun dataLonga(d: Date): String = DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT, com.appmanager.yrrc.data.PORTUGUES).format(d)

fun contagem(n: Int, um: String, varios: String) = if (n == 1) "1 $um" else "$n $varios"

/** Um dado que o Android demora para responder. Vem da memória na hora e é lido de novo ao abrir a tela e ao voltar das configurações. */
@Composable
fun <T : Any> lido(vm: AppsVM, chave: String, vararg depende: Any?, ler: suspend (Context) -> T?): T? {
    val ctx = LocalContext.current.applicationContext
    val dono = LocalLifecycleOwner.current
    return key(chave) {
        @Suppress("UNCHECKED_CAST")
        val v by produceState(vm.guardado[chave] as T?, *depende) {
            dono.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                // Um serviço do sistema pode falhar neste aparelho; a tela fica sem o dado, mas o app não fecha
                value = withContext(Dispatchers.IO) {
                    try { ler(ctx) } catch (e: CancellationException) { throw e } catch (e: Exception) { Log.w("Apps", chave, e); null }
                }.also { if (it == null) vm.guardado.remove(chave) else vm.guardado[chave] = it }
            }
        }
        v
    }
}

/** "Hoje, 14:20", "Ontem, 21:05" ou "27/12/26, 09:12". */
fun quando(ms: Long): String = "${dataCurta(ms)}, ${DateFormat.getTimeInstance(DateFormat.SHORT, com.appmanager.yrrc.data.PORTUGUES).format(Date(ms))}"

/** "1 h 12 min", "41 min" ou "menos de 1 min". */
fun duracao(ms: Long): String {
    val m = ms / 60_000
    return when {
        ms <= 0 -> "0 min"
        m < 1 -> "menos de 1 min"
        m < 60 -> "$m min"
        m % 60 == 0L -> "${m / 60} h"
        else -> "${m / 60} h ${m % 60} min"
    }
}

/** Copia um valor. A partir do 13 o próprio Android mostra o que foi copiado. */
fun copiar(ctx: Context, rotulo: String, valor: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(rotulo, valor))
    if (Build.VERSION.SDK_INT < 33) avisar(ctx, "$rotulo: copiado")
}

/** Versão do Android de um nível de API, como "15 (API 35)". */
fun android(api: Int): String = versaoAndroid(api).let { if (it.startsWith("API")) it else "$it (API $api)" }

/** Só a versão, como "15", ou "API 38" quando ela é mais nova que este app. */
fun versaoAndroid(api: Int): String {
    return when (api) {
        21 -> "5.0"; 22 -> "5.1"; 23 -> "6"; 24 -> "7.0"; 25 -> "7.1"; 26 -> "8.0"; 27 -> "8.1"; 28 -> "9"
        29 -> "10"; 30 -> "11"; 31 -> "12"; 32 -> "12L"; 33 -> "13"; 34 -> "14"; 35 -> "15"; 36 -> "16"; 37 -> "17"
        else -> "API $api"
    }
}

/** Ícone do app, lido fora da linha principal e guardado na memória. */
@Composable
fun IconeApp(pacote: String, tamanho: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { tamanho.roundToPx() }
    val b by key(pacote, px) {
        produceState<Bitmap?>(Pacotes.iconePronto(pacote, px)) { if (value == null) value = withContext(Dispatchers.IO) { Pacotes.icone(ctx, pacote, px) } }
    }
    Box(modifier.size(tamanho), contentAlignment = Alignment.Center) {
        val bm = b
        if (bm != null) Image(remember(bm) { bm.asImageBitmap() }, null, Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize().clip(RoundedCornerShape(tamanho * 0.3f)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
    }
}

@Composable
fun Vazio(g: G, t: String, apoio: String) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(cs.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Glyph(g, cs.onSurfaceVariant, size = 30.dp)
        }
        Spacer(Modifier.height(16.dp))
        Text(t, fontSize = 17.sp, color = cs.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(apoio, fontSize = 14.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/**
 * Folha de opções da One UI: sobe da parte de baixo, ao alcance do polegar, com a largura da tela
 * no celular em pé.
 */
@Composable
fun Folha(aoFechar: () -> Unit, titulo: String? = null, conteudo: @Composable ColumnScope.() -> Unit) =
    com.tema.yrrc.Folha(aoFechar, titulo, conteudo)

@Composable
fun ItemFolha(g: G, t: String, cor: Color = MaterialTheme.colorScheme.onBackground, aoTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(horizontal = 22.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(g, cor, size = 22.dp)
        Spacer(Modifier.width(18.dp))
        Text(t, fontSize = 17.sp, color = cor)
    }
}

/** Botão cheio de ação principal, no formato de pílula da One UI. Sem [aoTocar], fica apagado e só informa. */
@Composable
fun BotaoPilula(t: String, g: G?, aoTocar: (() -> Unit)?, modifier: Modifier = Modifier, destaque: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val fundo = if (destaque) cs.primary else cs.surfaceContainerHigh
    val frente = if (destaque) cs.onPrimary else if (aoTocar == null) cs.onSurfaceVariant else cs.onBackground
    Row(
        modifier.height(50.dp).clip(RoundedCornerShape(25.dp)).background(fundo).clickable(aoTocar != null, role = Role.Button) { aoTocar?.invoke() }.padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (g != null) { Glyph(g, frente, size = 20.dp); Spacer(Modifier.width(8.dp)) }
        Text(t, color = frente, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Toque normal abre, segurar começa a seleção, e com a seleção aberta o toque marca. */
class Selecionar(private val vm: AppsVM, private val haptico: () -> Unit) {
    fun tocar(a: App, senao: () -> Unit) {
        if (vm.selecionando) { if (a.pacote in vm.selecao) vm.selecao.remove(a.pacote) else vm.selecao.add(a.pacote) } else senao()
    }
    fun segurar(a: App) { haptico(); if (a.pacote !in vm.selecao) vm.selecao.add(a.pacote) }
}

@Composable
fun rememberSelecionar(vm: AppsVM): Selecionar {
    val h = LocalHapticFeedback.current
    return remember(vm) { Selecionar(vm) { h.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

/** Cabeçalho do modo de seleção, no lugar da barra do título: "2 selecionados" e a caixa Tudo. */
@Composable
fun TopoSelecao(vm: AppsVM, visiveis: List<App>, estado: LazyListState) {
    val n = vm.selecao.size
    val todos = visiveis.isNotEmpty() && visiveis.all { it.pacote in vm.selecao }
    val total = remember(vm.selecao.toList(), vm.apps) { vm.selecionados().sumOf { it.tamanho } }
    val ctx = LocalContext.current
    com.tema.yrrc.TopoSelecao(n, todos, {
        if (todos) vm.selecao.clear() else { vm.selecao.clear(); vm.selecao.addAll(visiveis.map { it.pacote }) }
    }, estado, tamanho(ctx, total))
}

/* ---------- ações nos apps ---------- */

fun abrirApp(ctx: Context, a: App) {
    val i = ctx.packageManager.getLaunchIntentForPackage(a.pacote)
    if (i == null) avisar(ctx, "${a.nome} não tem uma tela para abrir")
    else runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { avisar(ctx, "Não deu para abrir ${a.nome}") }
}

/** Pede ao sistema para desinstalar: o Android mostra a confirmação dele. */
fun desinstalar(ctx: Context, a: App) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.pacote, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { avisar(ctx, "O sistema não deixou desinstalar ${a.nome}") }
}

fun infoDoSistema(ctx: Context, pacote: String) {
    runCatching {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pacote, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun abrirAcessoUso(ctx: Context) {
    try {
        ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        runCatching { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

/** A pasta salva ainda pode ser usada: a permissão do seletor de pastas continua de pé. */
private fun pastaValida(ctx: Context): Uri? {
    val p = Ajustes.pasta ?: return null
    val uri = Uri.parse(p)
    return uri.takeIf { u -> ctx.contentResolver.persistedUriPermissions.any { it.uri == u && it.isWritePermission } }
}

/**
 * Extrai os apps para a pasta escolhida. Na primeira vez, ou se a pasta sumir, abre o seletor de pastas do
 * sistema; a pasta fica guardada para as próximas.
 */
@Composable
fun rememberExtrair(aoTerminar: () -> Unit = {}): (List<App>) -> Unit {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var pendentes by remember { mutableStateOf(emptyList<App>()) }
    fun salvar(pasta: Uri, apps: List<App>) {
        avisar(ctx, if (apps.size == 1) "Extraindo ${apps[0].nome}…" else "Extraindo ${apps.size} apps…")
        escopo.launch {
            val n = withContext(Dispatchers.IO) { Arquivos.extrair(ctx, pasta, apps) }
            avisar(ctx, when {
                n == 0 -> "Não deu para salvar na pasta escolhida"
                n == 1 && apps.size == 1 -> "${apps[0].nome} salvo"
                n < apps.size -> "$n de ${apps.size} apps salvos"
                else -> "$n apps salvos"
            })
            aoTerminar()
        }
    }
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            Ajustes.pasta(uri.toString())
            salvar(uri, pendentes)
        }
        pendentes = emptyList()
    }
    return { apps ->
        if (apps.isNotEmpty()) {
            val p = pastaValida(ctx)
            if (p != null) salvar(p, apps) else { pendentes = apps; escolher.launch(null) }
        }
    }
}

/** Escolhe de novo a pasta para os APKs extraídos. */
@Composable
fun rememberEscolherPasta(): () -> Unit {
    val ctx = LocalContext.current
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            Ajustes.pasta(uri.toString())
        }
    }
    return { escolher.launch(null) }
}

/** Compartilha fora da linha principal: apps grandes demoram para copiar. */
@Composable
fun rememberCompartilhar(): (List<App>) -> Unit {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    return { apps ->
        if (apps.isNotEmpty()) escopo.launch {
            runCatching { withContext(Dispatchers.IO) { Arquivos.compartilhar(ctx, apps) } }
                .onFailure { avisar(ctx, "Não deu para preparar o arquivo") }
        }
    }
}

/** Nome legível da pasta escolhida, como "Download/APKs". */
fun nomePasta(uri: String?): String? {
    if (uri == null) return null
    val id = runCatching { android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(uri)) }.getOrNull() ?: return null
    val (vol, caminho) = id.split(':', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    val base = if (vol == "primary") "Memória interna" else vol
    return if (caminho.isEmpty()) base else "$base/$caminho"
}

/** Pede o acesso a uso, com o motivo. */
@Composable
fun PedirAcesso(motivo: String) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Glyph(G.Relogio, cs.onSurfaceVariant, size = 28.dp)
        Spacer(Modifier.height(8.dp))
        Text(motivo, fontSize = 15.sp, color = cs.onBackground, textAlign = TextAlign.Center)
        Text("O Android pede que você libere o acesso a uso uma vez.", fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("Liberar acesso", Modifier.clip(RoundedCornerShape(16.dp)).clickable { abrirAcessoUso(ctx) }.padding(horizontal = 12.dp, vertical = 8.dp),
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
    }
}

/** Abre uma tela das configurações e, se este aparelho não a tiver, a página do app. */
fun abrirConfiguracao(ctx: Context, acao: String, pacote: String, comPacote: Boolean) {
    val i = if (comPacote) Intent(acao, Uri.fromParts("package", pacote, null)) else Intent(acao)
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { infoDoSistema(ctx, pacote) }
}

/* ---------- abas das telas de dentro ---------- */

private const val CHAVE_ABAS = "abas"

/** As abas de uma tela de dentro: nomes, a escolhida e o que fazer ao tocar. */
class AbasDaTela(val nomes: List<String>, val escolhida: Int, val aoTocar: (Int) -> Unit)

/** A linha de abas na lista, a 10 dp das bordas, como os cartões. Use com [AbasAoRolar] por cima da lista. */
fun LazyListScope.itemAbas(abas: AbasDaTela) = item(key = CHAVE_ABAS) {
    Abas(abas.nomes, abas.escolhida, Modifier.padding(horizontal = Medidas.CARTAO_BORDA.dp).padding(top = 2.dp, bottom = 10.dp), abas.aoTocar)
}

/**
 * As mesmas abas em vidro, logo abaixo do título, depois que a linha da lista passou por baixo da barra. A posição da
 * linha muda com o que vem antes dela, então ela é lembrada pela chave do item.
 */
@Composable
fun AbasAoRolar(estado: LazyListState, abas: AbasDaTela) {
    var indice by remember(estado) { mutableIntStateOf(Int.MAX_VALUE) }
    LaunchedEffect(estado) {
        snapshotFlow { estado.layoutInfo.visibleItemsInfo.firstOrNull { it.key == CHAVE_ABAS }?.index }.collect { if (it != null) indice = it }
    }
    if (indice != Int.MAX_VALUE) AbasFlutuantes(abas.nomes, abas.escolhida, estado, indice, aoTocar = abas.aoTocar)
}
