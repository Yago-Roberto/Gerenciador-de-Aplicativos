// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import com.tema.yrrc.BotaoVoltarAoTopo
import com.tema.yrrc.pedacoDeCartao
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appmanager.yrrc.data.Certificado
import com.appmanager.yrrc.data.Certificados
import com.appmanager.yrrc.data.Componente
import com.appmanager.yrrc.data.Manifesto
import com.appmanager.yrrc.data.Nome
import com.appmanager.yrrc.data.Pacotes
import com.appmanager.yrrc.data.Permissao
import com.appmanager.yrrc.data.TipoComponente
import com.appmanager.yrrc.data.TipoPermissao
import com.tema.yrrc.Volta
import com.tema.yrrc.RotuloSecao
import com.tema.yrrc.rememberHistoricoBusca
import com.tema.yrrc.BarraTopo
import com.appmanager.yrrc.ui.common.BotaoIcone
import com.tema.yrrc.CabecalhoTitulo
import com.tema.yrrc.Cartao
import com.tema.yrrc.Divisoria
import com.tema.yrrc.EspacoRolagem
import com.appmanager.yrrc.ui.common.G
import com.appmanager.yrrc.ui.common.Glyph
import com.tema.yrrc.GrupoOpcoes
import com.tema.yrrc.LocalParte
import com.tema.yrrc.Pilula
import com.tema.yrrc.margemLateral
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Etiqueta pequena colorida, como "Exportada" ou "Sensível". */
@Composable
private fun Etiqueta(t: String, fundo: Color, frente: Color) {
    Text(t, Modifier.clip(RoundedCornerShape(10.dp)).background(fundo).padding(horizontal = 8.dp, vertical = 2.dp),
        fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = frente)
}

/* ---------- Permissões ---------- */

@Composable
fun TelaPermissoes(vm: AppsVM, alvo: String) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val estado = rememberLazyListState()
    val arquivo = Pacotes.ehArquivo(alvo)
    val todas = lido(vm, "permissoes $alvo") { Pacotes.permissoes(it, alvo) }.orEmpty()
    var grupo by rememberSaveable { mutableStateOf(0) }
    // Um arquivo ainda não tem resposta da pessoa: só dá para separar o que o Android vai perguntar
    val abas = if (arquivo) listOf("Sensíveis" to todas.filter { it.tipo != TipoPermissao.Normal }, "Outras" to todas.filter { it.tipo == TipoPermissao.Normal })
    else listOf(
        "Concedidas" to todas.filter { it.tipo == TipoPermissao.Perigosa && it.concedida },
        "Negadas" to todas.filter { it.tipo == TipoPermissao.Perigosa && !it.concedida },
        "Outras" to todas.filter { it.tipo != TipoPermissao.Perigosa },
    )
    val (aba, lista) = abas[grupo.coerceAtMost(abas.lastIndex)]
    // Sempre há uma escolhida: são abas, e não filtros
    val abasDaTela = AbasDaTela(abas.map { (t, l) -> "$t ${l.size}" }, grupo.coerceAtMost(abas.lastIndex)) { grupo = it }

    Box(Modifier.fillMaxSize().background(cs.background)) {
        LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = 40.dp)) {
            item { CabecalhoTitulo() }
            itemAbas(abasDaTela)
            if (lista.isEmpty()) item {
                Vazio(G.Escudo, "Nenhuma permissão aqui", when (aba) {
                    "Outras" -> "O app não pede permissões de instalação."
                    "Sensíveis" -> "O app não pede nada que o Android pergunte a você."
                    else -> "As permissões que o Android pergunta durante o uso aparecem aqui."
                })
            }
            itensCartao(lista, { it.nome }, 20.dp) { p ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(p.rotulo ?: p.nome.substringAfterLast('.'), fontSize = 16.sp, color = cs.onBackground)
                        Text(p.nome, fontSize = 12.sp, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                    }
                    when (p.tipo) {
                        TipoPermissao.Perigosa -> Etiqueta("Sensível", cs.errorContainer, cs.onErrorContainer)
                        TipoPermissao.Especial -> Etiqueta("Especial", cs.tertiaryContainer, cs.onTertiaryContainer)
                        else -> {}
                    }
                }
            }
            if (!arquivo) item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BotaoPilula("Alterar nas configurações", G.Ajustes, { infoDoSistema(ctx, alvo) }, destaque = false)
                    Spacer(Modifier.height(10.dp))
                    Text("Sem root, o Android só deixa mudar permissões pela tela do app nas configurações.",
                        fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            item { EspacoRolagem(estado) }
        }
        BarraTopo("Permissões", "${vm.nome(alvo)} · ${contagem(todas.size, "permissão", "permissões")}", estado, aoVoltar = { vm.voltar() })
        AbasAoRolar(estado, abasDaTela)
    }
}

/* ---------- Componentes ---------- */

@Composable
fun TelaComponentes(vm: AppsVM, alvo: String) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val estado = rememberLazyListState()
    val todos by produceState(emptyList<Componente>(), alvo) { value = withContext(Dispatchers.IO) { Pacotes.componentes(ctx, alvo) } }
    val arquivo = Pacotes.ehArquivo(alvo)
    val pacote = if (arquivo) (vm.aberto as? Aberto.Pronto)?.arquivo?.app?.pacote ?: alvo else alvo
    var tipo by rememberSaveable { mutableStateOf(TipoComponente.Atividade) }
    val lista = todos.filter { it.tipo == tipo }
    val abasDaTela = AbasDaTela(TipoComponente.entries.map { t -> "${t.rotulo} ${todos.count { it.tipo == t }}" }, tipo.ordinal) { tipo = TipoComponente.entries[it] }

    Box(Modifier.fillMaxSize().background(cs.background)) {
        LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = 40.dp)) {
            item { CabecalhoTitulo() }
            itemAbas(abasDaTela)
            if (lista.isEmpty()) item { Vazio(G.Camadas, "Nada aqui", "O app não declara ${tipo.rotulo.lowercase()}.") }
            itensCartao(lista, null, 20.dp) { c ->
                val curto = if (c.nome.startsWith("$pacote.")) c.nome.removePrefix(pacote) else c.nome
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(curto, fontSize = 14.sp, color = if (c.ativado) cs.onBackground else cs.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (c.principal) Etiqueta("Principal", cs.primaryContainer, cs.onPrimaryContainer)
                            if (c.exportado) Etiqueta("Exportada", cs.tertiaryContainer, cs.onTertiaryContainer)
                            if (!c.ativado) Etiqueta("Desativada", cs.surfaceContainerHighest, cs.onSurfaceVariant)
                            if (!c.principal && !c.exportado && c.ativado) Text("Só uso interno", fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                        }
                        c.extra?.let { Text(it, fontSize = 12.sp, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace) }
                    }
                    if (!arquivo && c.tipo == TipoComponente.Atividade && c.exportado && c.ativado) BotaoIcone(G.Abrir, {
                        runCatching { ctx.startActivity(Intent().setComponent(ComponentName(pacote, c.nome)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            .onFailure { avisar(ctx, "O app não deixou abrir essa tela") }
                    }, tint = cs.primary, descricao = "Abrir ${c.nome.substringAfterLast('.')}")
                }
            }
            item { EspacoRolagem(estado) }
        }
        BarraTopo("Componentes", "${vm.nome(alvo)} · ${todos.size} no total", estado, aoVoltar = { vm.voltar() })
        AbasAoRolar(estado, abasDaTela)
        BotaoVoltarAoTopo(estado, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp))
    }
}

/* ---------- Manifesto ---------- */

/** Nomes dos atributos do sistema, para os APKs que tiram os nomes do manifesto. */
private val nomesAtributos: Map<Int, String> by lazy {
    android.R.attr::class.java.fields.mapNotNull { f -> runCatching { f.getInt(null) to f.name }.getOrNull() }.toMap()
}

@Composable
fun TelaManifesto(vm: AppsVM, alvo: String) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val texto by produceState<Result<String>?>(null, alvo) {
        value = withContext(Dispatchers.IO) {
            runCatching { Manifesto { nomesAtributos[it] }.doApk(if (Pacotes.ehArquivo(alvo)) alvo else vm.app(alvo)?.apk ?: Pacotes.um(ctx, alvo)!!.apk) }
        }
    }
    val linhas = remember(texto) { texto?.getOrNull()?.trimEnd()?.lines().orEmpty() }
    val salvar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/xml")) { uri ->
        val t = texto?.getOrNull()
        if (uri != null && t != null) runCatching {
            (ctx.contentResolver.openOutputStream(uri) ?: error("O arquivo não abriu")).use { it.write(t.toByteArray()) }
        }.onSuccess { avisar(ctx, "Manifesto salvo") }.onFailure { avisar(ctx, "Não deu para salvar") }
    }
    val cores = CoresXml(cs.primary, cs.tertiary, if (cs.background.red < 0.5f) Color(0xFF8FD9AE) else Color(0xFF1D7F4E), cs.onBackground)

    Column(Modifier.fillMaxSize().background(cs.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            val parte = LocalParte.current
            if (parte == null || parte.volta == Volta.Seta) { BotaoIcone(G.Back, { vm.voltar() }); Spacer(Modifier.width(8.dp)) } else Spacer(Modifier.width(10.dp))
            Text("Manifesto", Modifier.weight(1f), fontSize = 19.sp, color = cs.onBackground)
            BotaoIcone(G.Copiar, { texto?.getOrNull()?.let { copiar(ctx, "Manifesto", it) } })
            Spacer(Modifier.width(8.dp))
            BotaoIcone(G.Salvar, { salvar.launch("${vm.nome(alvo)} AndroidManifest.xml") })
            if (parte?.volta == Volta.Fechar) { Spacer(Modifier.width(8.dp)); BotaoIcone(G.Close, { vm.voltar() }) }
        }
        when {
            texto == null -> Box(Modifier.fillMaxSize())
            texto!!.isFailure -> Vazio(G.Codigo, "Não deu para ler o manifesto", texto!!.exceptionOrNull()?.message ?: "")
            else -> Cartao(Modifier.padding(bottom = 12.dp).navigationBarsPadding()) { Box {
                val lista = rememberLazyListState()
                LazyColumn(Modifier.fillMaxSize(), state = lista, contentPadding = PaddingValues(vertical = 12.dp)) {
                    itemsIndexed(linhas) { i, l ->
                        Row(Modifier.fillMaxWidth().padding(end = 12.dp)) {
                            Text("${i + 1}", Modifier.width(40.dp).padding(end = 8.dp), fontSize = 11.sp, color = cs.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace, textAlign = TextAlign.End)
                            Text(colorir(l, cores), fontSize = 12.sp, fontFamily = FontFamily.Monospace, lineHeight = 17.sp)
                        }
                    }
                }
                // Manifesto longo: voltar ao topo, como nas listas
                BotaoVoltarAoTopo(lista, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp), aPartirDe = 30)
            } }
        }
    }
}

private class CoresXml(val tag: Color, val atributo: Color, val texto: Color, val normal: Color)

private val reTag = Regex("^(\\s*)(</?[\\w.:-]+|/?>|\\s/>)")
private val reAttr = Regex("^(\\s*)([\\w.:-]+)(=)(\"[^\"]*\")(\\s*/?>)?\\s*$")

/** Cores simples do XML: marcas, nomes de atributo e valores. */
private fun colorir(l: String, c: CoresXml): AnnotatedString = buildAnnotatedString {
    val a = reAttr.find(l)
    if (a != null) {
        append(a.groupValues[1])
        withStyle(SpanStyle(color = c.atributo)) { append(a.groupValues[2]) }
        withStyle(SpanStyle(color = c.normal)) { append(a.groupValues[3]) }
        withStyle(SpanStyle(color = c.texto)) { append(a.groupValues[4]) }
        if (a.groupValues[5].isNotEmpty()) withStyle(SpanStyle(color = c.tag)) { append(a.groupValues[5]) }
        return@buildAnnotatedString
    }
    val t = reTag.find(l)
    if (t != null) {
        append(t.groupValues[1])
        withStyle(SpanStyle(color = c.tag)) { append(l.substring(t.groupValues[1].length)) }
    } else withStyle(SpanStyle(color = c.normal)) { append(l) }
}

/* ---------- Certificado ---------- */

@Composable
fun TelaCertificado(vm: AppsVM, alvo: String) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val estado = rememberLazyListState()
    val certs by produceState<List<Certificado>?>(null, alvo) { value = withContext(Dispatchers.IO) { Certificados.de(ctx, alvo) } }

    Box(Modifier.fillMaxSize().background(cs.background)) {
        LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = 40.dp)) {
            item { CabecalhoTitulo() }
            val lista = certs
            if (lista != null && lista.isEmpty()) item { Vazio(G.Chave, "Sem certificado", "O Android não informou a assinatura deste app.") }
            lista?.forEachIndexed { i, c ->
                item {
                    Cartao(Modifier.padding(bottom = 12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Glyph(G.Chave, if (c.depuracao) cs.error else cs.primary, size = 30.dp)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (c.depuracao) "Assinado com a chave de teste" else "Assinatura do desenvolvedor", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = cs.onBackground)
                                Text(
                                    when {
                                        c.depuracao -> "A chave \"Android Debug\" muda de um computador para outro: uma versão nova pode não instalar por cima."
                                        c.trocas > 0 -> "A chave do app já foi trocada ${contagem(c.trocas, "vez", "vezes")}; o Android aceita as atualizações."
                                        else -> "Atualizações só instalam por cima se vierem com esta mesma chave."
                                    } + if (lista.size > 1) " (${i + 1} de ${lista.size})" else "",
                                    fontSize = 13.sp, color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                item {
                    Bloco("Geral", Modifier.padding(bottom = 12.dp)) {
                        Campos(2, listOf("Algoritmo" to c.algoritmo, "Chave" to c.chave, "Criado em" to dataLonga(c.criado), "Válido até" to dataLonga(c.validoAte)))
                        Campo("Número de série", c.serie, mono = true)
                    }
                }
                item {
                    Bloco("Hashes", Modifier.padding(bottom = 12.dp)) {
                        CampoCopiar("MD5", c.md5)
                        CampoCopiar("SHA-1", c.sha1)
                        CampoCopiar("SHA-256", c.sha256)
                    }
                }
                item {
                    Bloco("Publicador", Modifier.padding(bottom = 12.dp)) { CamposNome(c.publicador) }
                }
                item {
                    Bloco("Assunto", Modifier.padding(bottom = 12.dp)) { CamposNome(c.assunto) }
                }
            }
            item {
                Text("Toque num campo para copiar o valor.", Modifier.fillMaxWidth().padding(16.dp), fontSize = 13.sp, color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center)
            }
            item { EspacoRolagem(estado) }
        }
        BarraTopo("Certificado", vm.nome(alvo), estado, aoVoltar = { vm.voltar() })
    }
}

@Composable
private fun CamposNome(n: Nome) {
    Campos(2, listOf(
        "Nome" to (n.nome ?: "Não informado"),
        "País" to (n.pais ?: "Não informado"),
        "Cidade e estado" to listOfNotNull(n.cidade, n.estado).joinToString(", ").ifEmpty { "Não informados" },
        "Organização" to listOfNotNull(n.organizacao, n.unidade).joinToString(" · ").ifEmpty { "Não informada" },
    ))
}

/* ---------- Pesquisa ---------- */

@Composable
fun TelaPesquisa(vm: AppsVM) {
    var busca by rememberSaveable { mutableStateOf("") }
    val sel = rememberSelecionar(vm)
    val historico = rememberHistoricoBusca("apps")
    val achados = remember(busca, vm.apps) { vm.procurar(busca) }
    val recentes = remember(vm.apps) { vm.apps.filter { !it.sistema }.sortedByDescending { it.atualizado }.take(4) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        com.tema.yrrc.TelaPesquisa(
            busca, { busca = it }, { vm.voltar() }, historico,
            dica = "Pesquisar por nome ou pacote",
            completar = { t -> com.tema.yrrc.Busca.completar(t, vm.apps.map { it.nome }) },
            sugestoes = {
                if (recentes.isNotEmpty()) {
                    item { RotuloSecao("Atualizados há pouco") }
                    itemsIndexed(recentes, key = { _, a -> "r_" + a.pacote }) { i, a ->
                        Box(Modifier.pedacoDeCartao(i == 0, i == recentes.lastIndex)) { LinhaApp(vm, a, sel, divisoria = i < recentes.lastIndex) }
                    }
                }
            },
        ) {
            if (achados.isEmpty()) item { Vazio(G.Search, "Nada encontrado", "Tente outra palavra.") }
            itemsIndexed(achados, key = { _, a -> a.pacote }) { i, a ->
                Box(Modifier.pedacoDeCartao(i == 0, i == achados.lastIndex)) { LinhaApp(vm, a, sel, divisoria = i < achados.lastIndex) }
            }
            item { Spacer(Modifier.height(140.dp)) }
        }
        if (vm.selecionando) Box(Modifier.align(Alignment.BottomCenter)) { BarraSelecao(vm) }
    }
}

/* ---------- Licenças ---------- */

@Composable
fun TelaLicencas(vm: AppsVM) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val estado = rememberLazyListState()
    val textos = remember {
        listOf(
            "Gerenciador de Aplicativos, Tema (tema comum dos apps, Yago Roberto Reis Costa), AndroidX, Jetpack Compose, Kotlin e Haze: Apache 2.0" to "licencas/apache-2.0.txt",
        ).map { (t, f) -> t to runCatching { ctx.assets.open(f).bufferedReader().use { it.readText() } }.getOrDefault("") }
    }
    var aberto by rememberSaveable { mutableStateOf(-1) }
    Box(Modifier.fillMaxSize().background(cs.background)) {
        LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(start = margemLateral(), end = margemLateral(), bottom = 40.dp)) {
            item { CabecalhoTitulo() }
            itemsIndexed(textos) { i, (t, corpo) ->
                Cartao(Modifier.padding(bottom = 12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(t, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)), fontSize = 16.sp, color = cs.onBackground)
                        Spacer(Modifier.height(6.dp))
                        Text(if (aberto == i) "Esconder o texto" else "Ver o texto",
                            Modifier.clip(RoundedCornerShape(12.dp)).clickable { aberto = if (aberto == i) -1 else i }.padding(vertical = 4.dp),
                            fontSize = 14.sp, color = cs.primary, fontWeight = FontWeight.SemiBold)
                        if (aberto == i) Text(corpo, fontSize = 12.sp, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace, overflow = TextOverflow.Clip)
                    }
                }
            }
            item { EspacoRolagem(estado) }
        }
        BarraTopo("Licenças", null, estado, aoVoltar = { vm.voltar() })
    }
}
