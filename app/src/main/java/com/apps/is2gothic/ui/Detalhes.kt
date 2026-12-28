// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.apps.is2gothic.data.App
import com.apps.is2gothic.data.Certificados
import com.apps.is2gothic.data.Pacotes
import com.apps.is2gothic.data.Uso
import com.apps.is2gothic.ui.common.BotaoIcone
import com.apps.is2gothic.ui.common.Cartao
import com.apps.is2gothic.ui.common.Divisoria
import com.apps.is2gothic.ui.common.G
import com.apps.is2gothic.ui.common.Glyph
import com.apps.is2gothic.ui.common.Menu
import com.apps.is2gothic.ui.common.sombraDoTopo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Contagens que os atalhos mostram embaixo do nome. */
private data class Contagens(val permissoes: Int, val componentes: Int, val paisCert: String?)

@Composable
fun TelaDetalhes(vm: AppsVM, pacote: String) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val reserva = remember(pacote) { if (vm.app(pacote) == null) Pacotes.um(ctx, pacote) else null }
    val a = vm.app(pacote) ?: reserva
    if (a == null) {
        // O app saiu do aparelho, por exemplo depois de desinstalar
        LaunchedEffect(Unit) { vm.voltar() }
        return
    }
    val estado = rememberLazyListState()
    val extrair = rememberExtrair()
    val compartilhar = rememberCompartilhar()
    var menu by remember { mutableStateOf(false) }
    val contagens by produceState<Contagens?>(null, pacote) {
        value = withContext(Dispatchers.IO) {
            Contagens(Pacotes.permissoes(ctx, pacote).size, Pacotes.componentes(ctx, pacote).size, Certificados.de(ctx, pacote).firstOrNull()?.assunto?.pais)
        }
    }
    val instalador by produceState<String?>(null, pacote) { value = withContext(Dispatchers.IO) { Pacotes.nomeDe(ctx, a.instalador) } }
    // Volta a ler o uso quando a pessoa retorna das configurações, depois de liberar o acesso
    val dono = LocalLifecycleOwner.current
    val uso by produceState<Uso?>(null, pacote) {
        dono.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { value = withContext(Dispatchers.IO) { Pacotes.uso(ctx, a) } }
    }
    val acesso = remember(uso) { Pacotes.temAcessoUso(ctx) }

    Box(Modifier.fillMaxSize().background(cs.background)) {
        LazyColumn(Modifier.fillMaxSize(), state = estado, contentPadding = PaddingValues(bottom = 40.dp)) {
            item { Spacer(Modifier.statusBarsPadding().height(56.dp)) }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconeApp(a.pacote, 84.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(a.nome, fontSize = 26.sp, color = cs.onBackground, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(a.pacote, fontSize = 14.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                    Text("Versão ${a.versao} (${a.codigo})" + if (!a.ativado) " · Desativado" else "", fontSize = 14.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            item {
                Cartao(Modifier.padding(top = 12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        val removivel = !a.sistema || a.sistemaAtualizado
                        Acao(G.Abrir, "Abrir") { abrirApp(ctx, a) }
                        Acao(G.Extrair, "Extrair") { extrair(listOf(a)) }
                        Acao(G.Share, "Compartilhar") { compartilhar(listOf(a)) }
                        Acao(G.Trash, if (a.sistemaAtualizado) "Desfazer atualizações" else "Desinstalar", cor = cs.error, ativa = removivel) { desinstalar(ctx, a) }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp)) {
                    Atalho(G.Escudo, "Permissões", contagens?.permissoes?.toString()) { vm.ir(Tela.Permissoes(pacote)) }
                    Atalho(G.Camadas, "Componentes", contagens?.componentes?.toString()) { vm.ir(Tela.Componentes(pacote)) }
                    Atalho(G.Chave, "Certificado", null) { vm.ir(Tela.Certificado(pacote)) }
                    Atalho(G.Codigo, "Manifesto", null) { vm.ir(Tela.Manifesto(pacote)) }
                }
            }
            item {
                Bloco("Informações") {
                    Campo("Tipo de app", if (a.splits == 0) "APK único" else "Split APK · base + ${a.splits}")
                    Campo("Origem", if (a.sistema) (if (a.sistemaAtualizado) "Sistema, atualizado" else "Sistema") else "Instalado por você")
                    Campo("Local de instalação", local(a.local))
                    Campo("Categoria", categoria(a.categoria))
                    Campo("Estado", if (a.ativado) "Ativado" else "Desativado")
                    Campo("Android mínimo", android(a.minimo))
                    Campo("Android alvo", android(a.alvo))
                    Campo("UID", a.uid.toString())
                    Campo("País do certificado", contagens?.paisCert?.let { pais(it) } ?: "Não informado")
                    Campo("Instalado em", dataHora(a.instalado))
                    Campo("Atualizado em", dataHora(a.atualizado))
                    Campo("Fonte de instalação", instalador ?: "Não informada")
                }
            }
            item {
                Bloco("Uso", Modifier.padding(top = 12.dp)) {
                    val u = uso
                    if (u == null) PedirAcesso(acesso) { abrirAcessoUso(ctx) }
                    else Campo("Tempo de tela nos últimos 7 dias", minutos(u.minutosSemana))
                }
            }
            item {
                Bloco("Espaço utilizado", Modifier.padding(top = 12.dp)) {
                    val u = uso
                    Campo("Aplicativo", tamanho(ctx, a.tamanho))
                    if (u != null) {
                        Campo("Dados", tamanho(ctx, u.dados))
                        Campo("Cache", tamanho(ctx, u.cache))
                        Campo("Total", tamanho(ctx, a.tamanho + u.dados + u.cache))
                    } else if (!acesso) {
                        Text("Dados e cache aparecem com o acesso a uso liberado.", Modifier.padding(horizontal = 20.dp, vertical = 6.dp), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().sombraDoTopo().statusBarsPadding().height(56.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BotaoIcone(G.Back, { vm.voltar() })
            Spacer(Modifier.weight(1f))
            Box {
                BotaoIcone(G.More, { menu = true })
                Menu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Informações do app no sistema") }, { menu = false; infoDoSistema(ctx, pacote) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.Acao(g: G, t: String, cor: Color = MaterialTheme.colorScheme.primary, ativa: Boolean = true, aoTocar: () -> Unit) {
    val c = if (ativa) cor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable(enabled = ativa, onClick = aoTocar).padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Glyph(g, c, size = 24.dp)
        Spacer(Modifier.height(6.dp))
        Text(t, fontSize = 13.sp, color = c, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RowScope.Atalho(g: G, t: String, n: String?, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable(onClick = aoTocar).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
            Glyph(g, cs.onPrimaryContainer, size = 26.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(t, fontSize = 12.5.sp, color = cs.onBackground, maxLines = 1)
        Text(n ?: " ", fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

/** Bloco de foco com título na cor de destaque, como nas Configurações da One UI. */
@Composable
fun Bloco(titulo: String, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Cartao(modifier) {
        Column(Modifier.padding(top = 18.dp, bottom = 10.dp)) {
            Text(titulo, Modifier.padding(horizontal = 20.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            conteudo()
        }
    }
}

/** Rótulo pequeno em cima e o valor embaixo. Segurar copia o valor. */
@Composable
fun Campo(rotulo: String, valor: String, mono: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxWidth().clickable {
            val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText(rotulo, valor))
        }.padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(rotulo, fontSize = 13.sp, color = cs.onSurfaceVariant)
        Text(valor, fontSize = if (mono) 14.sp else 16.sp, color = cs.onBackground,
            fontFamily = if (mono) androidx.compose.ui.text.font.FontFamily.Monospace else null)
    }
}

@Composable
private fun PedirAcesso(liberado: Boolean, aoTocar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Glyph(G.Grafico, cs.onSurfaceVariant, size = 28.dp)
        Spacer(Modifier.height(8.dp))
        Text(if (liberado) "Sem uso registrado para este app" else "Tempo de tela e dados usados", fontSize = 15.sp, color = cs.onBackground, textAlign = TextAlign.Center)
        if (!liberado) {
            Text("Libere o acesso a uso uma vez para ver.", fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text("Conceder acesso", Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = aoTocar).padding(horizontal = 12.dp, vertical = 6.dp),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
        }
    }
}

private fun local(v: Int) = when (v) {
    PackageInfo.INSTALL_LOCATION_INTERNAL_ONLY -> "Só memória interna"
    PackageInfo.INSTALL_LOCATION_PREFER_EXTERNAL -> "Prefere cartão de memória"
    else -> "Automático"
}

private fun categoria(v: Int) = when (v) {
    ApplicationInfo.CATEGORY_GAME -> "Jogo"
    ApplicationInfo.CATEGORY_AUDIO -> "Áudio"
    ApplicationInfo.CATEGORY_VIDEO -> "Vídeo"
    ApplicationInfo.CATEGORY_IMAGE -> "Imagem"
    ApplicationInfo.CATEGORY_SOCIAL -> "Social"
    ApplicationInfo.CATEGORY_NEWS -> "Notícias"
    ApplicationInfo.CATEGORY_MAPS -> "Mapas"
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Produtividade"
    ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Acessibilidade"
    else -> "Não definida"
}

private fun pais(codigo: String): String {
    val nome = runCatching { Locale.Builder().setRegion(codigo).build().getDisplayCountry(Locale.getDefault()) }.getOrDefault("")
    return if (nome.isBlank() || nome == codigo) codigo else "$nome ($codigo)"
}

private fun minutos(m: Long) = when {
    m < 1 -> "Menos de 1 minuto"
    m < 60 -> "$m min"
    else -> "${m / 60} h ${m % 60} min"
}
