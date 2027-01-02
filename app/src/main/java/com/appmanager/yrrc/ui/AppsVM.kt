// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.appmanager.yrrc.data.Ajustes
import com.appmanager.yrrc.data.Analise
import com.appmanager.yrrc.data.App
import com.appmanager.yrrc.data.ArquivoApk
import com.appmanager.yrrc.data.ArquivoInvalido
import com.appmanager.yrrc.data.Filtro
import com.appmanager.yrrc.data.Instalacao
import com.appmanager.yrrc.data.Instalador
import com.appmanager.yrrc.data.ListaGuardada
import com.appmanager.yrrc.data.Ordem
import com.appmanager.yrrc.data.Pacotes
import java.io.File
import java.text.Collator
import java.text.Normalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Tela {
    data object Inicio : Tela
    data object Pesquisa : Tela
    data class Detalhes(val pacote: String) : Tela
    /** Nestas quatro o alvo é um app instalado ou o caminho de um arquivo APK. */
    data class Permissoes(val alvo: String) : Tela
    data class Componentes(val alvo: String) : Tela
    data class Manifesto(val alvo: String) : Tela
    data class Certificado(val alvo: String) : Tela
    /** Permissões de todos os apps, e os apps de uma delas. */
    data object Painel : Tela
    data class NoPainel(val chave: String) : Tela
    data object Memoria : Tela
    data object Uso : Tela
    data object Estatisticas : Tela
    /** Analisar e instalar. */
    data object Arquivo : Tela
    data object Ajustes : Tela
    data object Licencas : Tela
    data object Sobre : Tela

    /** Fica no lugar da lista quando a tela está dividida. */
    val naLista get() = this == Inicio || this == Pesquisa

    /** O app instalado que a tela mostra, se for uma tela de app. */
    val doApp: String? get() = when (this) {
        is Detalhes -> pacote
        is Permissoes -> alvo
        is Componentes -> alvo
        is Manifesto -> alvo
        is Certificado -> alvo
        else -> null
    }?.takeIf { !Pacotes.ehArquivo(it) }
}

/** O arquivo aberto em Analisar e instalar. */
sealed interface Aberto {
    data object Nenhum : Aberto
    data object Lendo : Aberto
    class Pronto(val arquivo: ArquivoApk) : Aberto
    class Erro(val mensagem: String) : Aberto
}

class AppsVM(app: Application) : AndroidViewModel(app) {
    private val ctx: Context get() = getApplication()

    val pilha = mutableStateListOf<Tela>(Tela.Inicio)
    /** Com a tela dividida, a tela que aparece ao lado sem ninguém ter aberto. */
    var sozinha by mutableStateOf<Tela?>(null)
    /** Aba da barra de baixo: Apps ou Ferramentas. */
    var aba by mutableIntStateOf(0)
    var apps by mutableStateOf(emptyList<App>()); private set
    private val porPacote by derivedStateOf { apps.associateBy { it.pacote } }
    var carregando by mutableStateOf(true); private set
    val selecao = mutableStateListOf<String>()
    val selecionando get() = selecao.isNotEmpty()
    private var leitura: Job? = null
    private var outraVez = false
    private var icones: Job? = null
    private val arquivoDaLista = File(app.cacheDir, "lista")
    /** O idioma e a versão do sistema em que a lista foi lida. */
    private var marcaDaLista = ""

    /** O painel de permissões e as estatísticas contam também os apps do sistema. */
    var comSistema by mutableStateOf(false)
    /** O que as ferramentas leram por último, para aparecer na hora enquanto leem de novo. */
    val guardado = HashMap<String, Any>()

    var aberto by mutableStateOf<Aberto>(Aberto.Nenhum); private set
    private var analise: Job? = null
    private var instalacao: Job? = null

    init { recarregar() }

    /** Lê de novo os apps instalados: ao abrir e quando o app volta para a tela, depois de instalar ou desinstalar algo. */
    fun recarregar() {
        // Um pedido no meio de uma leitura pode vir de algo que mudou depois que ela começou
        if (leitura?.isActive == true) { outraVez = true; return }
        leitura = viewModelScope.launch {
            val marca = "${ctx.resources.configuration.locales.toLanguageTags()} ${Build.FINGERPRINT}"
            // Ao abrir, a lista da última vez aparece na hora, enquanto a de agora é lida
            if (carregando) withContext(Dispatchers.IO) { ListaGuardada.ler(arquivoDaLista, marca) }?.takeIf { it.isNotEmpty() }?.let { mostrar(it, marca) }
            var l: List<App>
            do {
                outraVez = false
                val antes = if (marca == marcaDaLista) porPacote else emptyMap()
                l = withContext(Dispatchers.IO) { emOrdem(Pacotes.todos(ctx, antes)) }
            } while (outraVez)
            if (l != apps || marca != marcaDaLista) withContext(Dispatchers.IO) { runCatching { ListaGuardada.gravar(arquivoDaLista, marca, l) } }
            mostrar(l, marca)
            val nomes = l.map { it.pacote }.toSet()
            selecao.retainAll(nomes)
            // As telas de um app que saiu do aparelho saem junto
            pilha.removeAll { t -> t.doApp.let { it != null && it !in nomes } }
            // O arquivo aberto se compara de novo com o que está instalado agora
            (aberto as? Aberto.Pronto)?.let { antes ->
                val novo = withContext(Dispatchers.IO) { runCatching { Analise.comparar(ctx, antes.arquivo) }.getOrNull() }
                if (novo != null && aberto == antes) aberto = Aberto.Pronto(novo)
            }
        }
    }

    private fun mostrar(l: List<App>, marca: String) {
        apps = l
        marcaDaLista = marca
        carregando = false
    }

    /** Carrega os ícones da lista antes de a pessoa rolar até eles, dois por vez para não atrasar os que estão na tela. */
    fun adiantarIcones(lista: List<App>, px: Int) {
        icones?.cancel()
        val primeiros = lista.take(200).map { it.pacote }
        icones = viewModelScope.launch(FUNDO) { primeiros.forEach { launch { Pacotes.icone(ctx, it, px) } } }
    }

    fun app(pacote: String): App? = porPacote[pacote]

    /** Nome para os títulos: do app instalado ou do que está no arquivo aberto. */
    fun nome(alvo: String): String =
        if (Pacotes.ehArquivo(alvo)) (aberto as? Aberto.Pronto)?.arquivo?.app?.nome ?: "" else app(alvo)?.nome ?: alvo

    /** Abre uma tela a partir da que está em uso. */
    fun ir(t: Tela) {
        // Com a tela dividida, a da direita pode estar lá sem ter sido aberta; agora ela entra no caminho de volta
        val s = sozinha
        if (!t.naLista && s != null && pilha.last().naLista) pilha.add(s)
        pilha.add(t)
    }

    /** Abre uma tela a partir da lista. Com a tela dividida, ela toma o lugar da que estava ao lado. */
    fun abrir(t: Tela) {
        while (!pilha.last().naLista) pilha.removeAt(pilha.lastIndex)
        pilha.add(t)
        fecharArquivo()
    }

    fun mudarAba(i: Int) {
        while (pilha.size > 1) pilha.removeAt(pilha.lastIndex)
        aba = i
        selecao.clear()
        fecharArquivo()
    }

    fun voltar() {
        when {
            selecionando -> selecao.clear()
            pilha.size > 1 -> { pilha.removeAt(pilha.lastIndex); fecharArquivo() }
            aba != 0 -> aba = 0
        }
    }

    /* ---------- arquivo APK ---------- */

    /** Abre o arquivo que a pessoa escolheu, ou que outro app mandou por "Abrir com". */
    fun analisar(uri: Uri, deFora: Boolean = false) {
        if (deFora) { mudarAba(1); pilha.add(Tela.Arquivo) }
        // Uma tela que lia o arquivo anterior perderia o que está mostrando
        else while (pilha.last() != Tela.Arquivo && pilha.contains(Tela.Arquivo)) pilha.removeAt(pilha.lastIndex)
        analise?.cancel(); instalacao?.cancel()
        Instalador.estado = Instalacao.Parada
        aberto = Aberto.Lendo
        analise = viewModelScope.launch {
            aberto = try { Aberto.Pronto(withContext(Dispatchers.IO) { Analise.ler(ctx, uri) }) } catch (e: ArquivoInvalido) { Aberto.Erro(e.message!!) }
        }
    }

    fun instalar(a: ArquivoApk) {
        if (instalacao?.isActive == true) return
        instalacao = viewModelScope.launch {
            try { withContext(Dispatchers.IO) { Instalador.instalar(ctx, a) } }
            catch (e: CancellationException) { Instalador.estado = Instalacao.Parada; throw e }
            catch (e: Exception) { Instalador.estado = Instalacao.Falhou("Não deu para entregar o arquivo ao Android. Pode faltar espaço no aparelho.") }
        }
    }

    /** Ao sair da tela, a cópia do arquivo sai do aparelho. */
    private fun fecharArquivo() {
        if (Tela.Arquivo in pilha || aberto == Aberto.Nenhum) return
        val antes = analise
        antes?.cancel(); instalacao?.cancel()
        aberto = Aberto.Nenhum
        Instalador.estado = Instalacao.Parada
        analise = viewModelScope.launch { antes?.join(); withContext(Dispatchers.IO) { Analise.limpar(ctx) } }
    }

    fun selecionados(): List<App> { val s = selecao.toSet(); return apps.filter { it.pacote in s } }

    private val colador = Collator.getInstance().apply { strength = Collator.PRIMARY }

    /** Ordem alfabética do idioma do aparelho, sem diferenciar acentos. */
    fun comparar(a: String, b: String) = colador.compare(a, b)

    /** Põe os apps em ordem alfabética, com as chaves de comparação prontas: chame fora da linha principal. */
    private fun emOrdem(l: List<App>): List<App> {
        val c = Collator.getInstance().apply { strength = Collator.PRIMARY }
        return l.map { c.getCollationKey(it.nome) to it }.sortedWith { a, b -> a.first.compareTo(b.first) }.map { it.second }
    }

    /** Apps do filtro escolhido, na ordem escolhida. A [lista] já vem em ordem alfabética. */
    fun visiveis(lista: List<App> = apps, filtro: Filtro = Ajustes.filtro, ordem: Ordem = Ajustes.ordem, decrescente: Boolean = Ajustes.decrescente): List<App> {
        val f = when (filtro) {
            Filtro.Usuario -> lista.filter { !it.sistema }
            Filtro.Sistema -> lista.filter { it.sistema }
            Filtro.Todos -> lista
            Filtro.Desativados -> lista.filter { !it.ativado }
        }
        val c: Comparator<App> = when (ordem) {
            Ordem.Nome -> return if (decrescente) f.asReversed() else f
            Ordem.Instalacao -> compareBy { it.instalado }
            Ordem.Atualizacao -> compareBy { it.atualizado }
            Ordem.Tamanho -> compareBy { it.tamanho }
        }
        return f.sortedWith(if (decrescente) c.reversed() else c)
    }

    /** Pelo nome ou pelo pacote, sem acento, com as palavras em qualquer ordem; o nome inteiro vem primeiro. */
    fun procurar(q: String): List<App> {
        if (q.isBlank()) return emptyList()
        return com.tema.yrrc.Busca.filtrar(q, apps) { "${it.nome} ${it.pacote}" }
    }
}

private val FUNDO = Dispatchers.IO.limitedParallelism(2)

/** Sem acentos e em minúsculas, para a pesquisa achar "musica" em "Música". */
fun simples(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
