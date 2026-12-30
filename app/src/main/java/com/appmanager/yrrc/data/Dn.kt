// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

/** Dados de um nome distinto (DN) do certificado: CN, O, OU, L, ST e C. */
data class Nome(val nome: String?, val organizacao: String?, val unidade: String?, val cidade: String?, val estado: String?, val pais: String?)

object Dn {
    /** Separa um DN no formato RFC 2253, como "CN=Fulano,O=Empresa\, Ltda,C=BR". */
    fun nome(dn: String): Nome {
        val m = partes(dn).associate { it.first.uppercase() to it.second }
        return Nome(m["CN"], m["O"], m["OU"], m["L"], m["ST"], m["C"])
    }

    fun partes(dn: String): List<Pair<String, String>> {
        val saida = ArrayList<Pair<String, String>>()
        val atual = StringBuilder()
        var chave: String? = null
        var i = 0
        var aspas = false
        fun fecha() {
            val k = chave
            if (k != null) saida += k.trim() to atual.toString().trim()
            chave = null; atual.clear()
        }
        while (i < dn.length) {
            val ch = dn[i]
            when {
                ch == '\\' && i + 1 < dn.length -> {
                    val prox = dn[i + 1]
                    // \2C: caractere em hexadecimal
                    if (i + 2 < dn.length && prox.isHex() && dn[i + 2].isHex()) {
                        atual.append(dn.substring(i + 1, i + 3).toInt(16).toChar()); i += 2
                    } else { atual.append(prox); i++ }
                }
                ch == '"' -> aspas = !aspas
                ch == '=' && chave == null && !aspas -> { chave = atual.toString(); atual.clear() }
                (ch == ',' || ch == '+' || ch == ';') && !aspas -> fecha()
                else -> atual.append(ch)
            }
            i++
        }
        fecha()
        return saida
    }

    private fun Char.isHex() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
}
