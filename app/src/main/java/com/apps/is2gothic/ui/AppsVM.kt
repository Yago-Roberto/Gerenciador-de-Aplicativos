// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apps.is2gothic.data.Ajustes
import com.apps.is2gothic.data.App
import com.apps.is2gothic.data.Filtro
import com.apps.is2gothic.data.Ordem
import com.apps.is2gothic.data.Pacotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.text.Normalizer

sealed interface Tela {
    data object Inicio : Tela
    data object Pesquisa : Tela
    data class Detalhes(val pacote: String) : Tela
    data class Permissoes(val pacote: String) : Tela
    data class Componentes(val pacote: String) : Tela
    data class Manifesto(val pacote: String) : Tela
    data class Certificado(val pacote: String) : Tela
    data object Licencas : Tela
}

class AppsVM(app: Application) : AndroidViewModel(app) {
    private val ctx: Context get() = getApplication()

    val pilha = mutableStateListOf<Tela>(Tela.Inicio)
    /** Aba da barra de baixo: Apps, Ferramentas e Ajustes. */
    var aba by mutableIntStateOf(0)
    var apps by mutableStateOf(emptyList<App>()); private set
    var carregando by mutableStateOf(true); private set
    val selecao = mutableStateListOf<String>()
    val selecionando get() = selecao.isNotEmpty()
    private var leitura: Job? = null

    init { recarregar() }

    /** Lê de novo os apps instalados: ao abrir e quando o app volta para a tela, depois de instalar ou desinstalar algo. */
    fun recarregar() {
        if (leitura?.isActive == true) return
        leitura = viewModelScope.launch {
            val l = withContext(Dispatchers.IO) { Pacotes.todos(ctx) }
            apps = l
            carregando = false
            selecao.retainAll(l.map { it.pacote }.toSet())
        }
    }

    fun app(pacote: String): App? = apps.firstOrNull { it.pacote == pacote }

    fun ir(t: Tela) { pilha.add(t) }

    fun voltar() {
        when {
            selecionando -> selecao.clear()
            pilha.size > 1 -> pilha.removeAt(pilha.lastIndex)
            aba != 0 -> aba = 0
        }
    }

    fun selecionados(): List<App> { val s = selecao.toSet(); return apps.filter { it.pacote in s } }

    private val colador = Collator.getInstance().apply { strength = Collator.PRIMARY }

    /** Apps do filtro escolhido, na ordem escolhida. */
    fun visiveis(lista: List<App> = apps, filtro: Filtro = Ajustes.filtro, ordem: Ordem = Ajustes.ordem, decrescente: Boolean = Ajustes.decrescente): List<App> {
        val f = when (filtro) {
            Filtro.Usuario -> lista.filter { !it.sistema }
            Filtro.Sistema -> lista.filter { it.sistema }
            Filtro.Todos -> lista
            Filtro.Desativados -> lista.filter { !it.ativado }
        }
        val c: Comparator<App> = when (ordem) {
            Ordem.Nome -> Comparator { a, b -> colador.compare(a.nome, b.nome) }
            Ordem.Instalacao -> compareBy { it.instalado }
            Ordem.Atualizacao -> compareBy { it.atualizado }
            Ordem.Tamanho -> compareBy { it.tamanho }
        }
        return f.sortedWith(if (decrescente) c.reversed() else c)
    }

    fun procurar(q: String): List<App> {
        val s = simples(q.trim())
        if (s.isEmpty()) return emptyList()
        return apps.filter { simples(it.nome).contains(s) || it.pacote.lowercase().contains(s) }
            .sortedWith { a, b -> colador.compare(a.nome, b.nome) }
    }
}

/** Sem acentos e em minúsculas, para a pesquisa achar "musica" em "Música". */
fun simples(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
