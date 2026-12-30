// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/**
 * A última lista de apps, guardada no cache para a próxima abertura mostrá-la na hora. O que o Android demora para
 * dizer (nome, instalador e tamanho) só é lido de novo nos apps que mudaram.
 */
object ListaGuardada {
    private const val FORMATO = 1

    /** [marca]: o idioma e a versão do sistema. Se algum mudou, os nomes podem ter mudado, e a lista não serve. */
    fun gravar(f: File, marca: String, apps: List<App>) {
        val novo = File(f.path + ".novo")
        DataOutputStream(novo.outputStream().buffered()).use { s ->
            s.writeInt(FORMATO); s.writeUTF(marca); s.writeInt(apps.size)
            for (a in apps) {
                s.writeUTF(a.pacote); s.writeUTF(a.nome); s.writeUTF(a.versao); s.writeLong(a.codigo)
                s.writeBoolean(a.sistema); s.writeBoolean(a.sistemaAtualizado); s.writeBoolean(a.ativado)
                s.writeLong(a.instalado); s.writeLong(a.atualizado); s.writeLong(a.tamanho)
                s.writeInt(a.splits); s.writeInt(a.uid); s.writeInt(a.alvo); s.writeInt(a.minimo); s.writeInt(a.categoria); s.writeInt(a.local)
                s.writeBoolean(a.instalador != null); a.instalador?.let(s::writeUTF)
                s.writeUTF(a.apk); s.writeInt(a.partes.size); a.partes.forEach(s::writeUTF)
            }
        }
        // Troca de uma vez: se o app fechar no meio, a lista anterior continua inteira
        novo.renameTo(f)
    }

    /** Nulo se não há lista, se ela é de outro idioma ou versão, ou se está estragada. */
    fun ler(f: File, marca: String): List<App>? = runCatching {
        DataInputStream(f.inputStream().buffered()).use { e ->
            if (e.readInt() != FORMATO || e.readUTF() != marca) return null
            List(e.readInt()) {
                App(
                    pacote = e.readUTF(), nome = e.readUTF(), versao = e.readUTF(), codigo = e.readLong(),
                    sistema = e.readBoolean(), sistemaAtualizado = e.readBoolean(), ativado = e.readBoolean(),
                    instalado = e.readLong(), atualizado = e.readLong(), tamanho = e.readLong(),
                    splits = e.readInt(), uid = e.readInt(), alvo = e.readInt(), minimo = e.readInt(), categoria = e.readInt(), local = e.readInt(),
                    instalador = if (e.readBoolean()) e.readUTF() else null,
                    apk = e.readUTF(), partes = List(e.readInt()) { e.readUTF() },
                )
            }
        }
    }.getOrNull()
}
