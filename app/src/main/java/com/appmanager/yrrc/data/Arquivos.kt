// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream
import java.text.Normalizer
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Extrair, compartilhar e listar apps em arquivos. */
object Arquivos {
    /** Nome do arquivo: "Nome 1.2.apk", ou .apks quando o app vem em partes. */
    fun nomeArquivo(a: App): String {
        val limpo = Normalizer.normalize("${a.nome} ${a.versao}", Normalizer.Form.NFC)
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().take(120)
        return limpo + if (a.partes.isEmpty()) ".apk" else ".apks"
    }

    fun tipo(a: App) = if (a.partes.isEmpty()) "application/vnd.android.package-archive" else "application/octet-stream"

    /** Escreve o app: o APK como está ou, com partes, um .apks (zip com o base.apk e as partes). */
    fun escrever(a: App, saida: OutputStream) {
        if (a.partes.isEmpty()) { File(a.apk).inputStream().use { it.copyTo(saida) }; return }
        ZipOutputStream(saida).use { z ->
            (listOf(a.apk) + a.partes).forEach { caminho ->
                val f = File(caminho)
                z.putNextEntry(ZipEntry(f.name))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
    }

    /** Extrai os apps para a pasta escolhida. Devolve quantos foram salvos. */
    fun extrair(ctx: Context, pasta: Uri, apps: List<App>): Int {
        val raiz = DocumentsContract.buildDocumentUriUsingTree(pasta, DocumentsContract.getTreeDocumentId(pasta))
        var n = 0
        apps.forEach { a ->
            runCatching {
                val doc = DocumentsContract.createDocument(ctx.contentResolver, raiz, tipo(a), nomeArquivo(a)) ?: return@runCatching
                try {
                    (ctx.contentResolver.openOutputStream(doc) ?: error("A pasta não abriu o arquivo")).use { escrever(a, it) }
                    n++
                } catch (e: Exception) {
                    // Um APK pela metade não serve para nada: sai da pasta
                    runCatching { DocumentsContract.deleteDocument(ctx.contentResolver, doc) }
                    throw e
                }
            }
        }
        return n
    }

    /** Copia os apps para a pasta temporária e abre a folha de compartilhar do sistema. */
    fun compartilhar(ctx: Context, apps: List<App>) {
        val pasta = File(ctx.cacheDir, "compartilhar").apply { deleteRecursively(); mkdirs() }
        val uris = apps.map { a ->
            val f = File(pasta, nomeArquivo(a))
            f.outputStream().use { escrever(a, it) }
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.arquivos", f)
        }
        if (uris.isEmpty()) return
        val i = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        i.type = if (apps.size == 1) tipo(apps[0]) else "application/octet-stream"
        i.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Lista em texto, uma linha por app: nome, pacote e versão separados por tabulação. */
    fun listaTexto(apps: List<App>): String = buildString {
        append("Nome\tPacote\tVersão\n")
        apps.forEach { append(it.nome).append('\t').append(it.pacote).append('\t').append(it.versao).append('\n') }
    }
}
