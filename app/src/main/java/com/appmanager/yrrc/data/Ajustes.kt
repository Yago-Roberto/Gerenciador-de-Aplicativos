// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

// Nesta ordem na tela; o app continua abrindo em Usuário
enum class Filtro(val rotulo: String) { Todos("Todos"), Usuario("Usuário"), Sistema("Sistema"), Desativados("Desativados") }

enum class Ordem(val rotulo: String) { Nome("Nome"), Instalacao("Instalação"), Atualizacao("Atualização"), Tamanho("Tamanho") }

/** Escolhas da pessoa que ficam guardadas entre uma abertura e outra. */
object Ajustes {
    private lateinit var p: SharedPreferences

    var filtro by mutableStateOf(Filtro.Usuario); private set
    var ordem by mutableStateOf(Ordem.Atualizacao); private set
    var decrescente by mutableStateOf(true); private set
    var grade by mutableStateOf(false); private set
    var mostrarPacote by mutableStateOf(false); private set
    /** Pasta escolhida para os APKs extraídos, como endereço do seletor de pastas do sistema. */
    var pasta by mutableStateOf<String?>(null); private set

    fun abrir(ctx: Context) {
        p = ctx.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
        filtro = runCatching { Filtro.valueOf(p.getString("filtro", null)!!) }.getOrDefault(Filtro.Usuario)
        ordem = runCatching { Ordem.valueOf(p.getString("ordem", null)!!) }.getOrDefault(Ordem.Atualizacao)
        decrescente = p.getBoolean("decrescente", true)
        grade = p.getBoolean("grade", false)
        mostrarPacote = p.getBoolean("mostrarPacote", false)
        pasta = p.getString("pasta", null)
    }

    fun filtro(v: Filtro) { filtro = v; p.edit { putString("filtro", v.name) } }
    fun ordem(v: Ordem) { ordem = v; p.edit { putString("ordem", v.name) } }
    fun decrescente(v: Boolean) { decrescente = v; p.edit { putBoolean("decrescente", v) } }
    fun grade(v: Boolean) { grade = v; p.edit { putBoolean("grade", v) } }
    fun mostrarPacote(v: Boolean) { mostrarPacote = v; p.edit { putBoolean("mostrarPacote", v) } }
    fun pasta(v: String?) { pasta = v; p.edit { putString("pasta", v) } }
}
