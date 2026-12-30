// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext

/** Por que o app não instala neste aparelho. */
sealed interface Recusa {
    /** Pede um Android mais novo. */
    data class AndroidMinimo(val api: Int) : Recusa
    /** Feito para um Android tão antigo que o sistema não deixa mais instalar. */
    data class AndroidAlvo(val api: Int) : Recusa
    data object Processador : Recusa
}

/** Um arquivo aberto em Analisar e instalar, já comparado com o app instalado. */
class ArquivoApk(
    /** Nome do arquivo, como a pessoa o vê. */
    val nome: String,
    val bytes: Long,
    val app: App,
    /** O que vai para o instalador: o APK principal e as partes escolhidas. */
    val arquivos: List<File>,
    /** Partes do pacote que não são deste aparelho e ficaram de fora. */
    val deFora: Int,
    /** O XAPK traz um arquivo de dados à parte, que só o próprio Android pode pôr no lugar. */
    val temObb: Boolean,
    val instalado: App?,
    /** O instalado tem a mesma chave; nulo se o app não está instalado. */
    val mesmaChave: Boolean?,
    val recusa: Recusa?,
    /** Permissões que o app instalado não pede. Vazia se ele não está instalado. */
    val novas: List<Permissao>,
) {
    val maisAntigo get() = instalado != null && app.codigo < instalado.codigo
    val mesmaVersao get() = instalado != null && app.codigo == instalado.codigo
}

class ArquivoInvalido(mensagem: String) : Exception(mensagem)

object Analise {
    private fun pasta(ctx: Context) = File(ctx.cacheDir, "analise")

    /** Um arquivo por vez: quem limpa não pode apagar o que o próximo já está copiando. */
    private val vez = Mutex()

    suspend fun limpar(ctx: Context) = vez.withLock { pasta(ctx).deleteRecursively() }

    /** Copia o arquivo para dentro do app, porque o Android só lê um APK pelo caminho, e o analisa. */
    suspend fun ler(ctx: Context, uri: Uri): ArquivoApk = vez.withLock {
        pasta(ctx).deleteRecursively()
        // Cada arquivo na sua pasta: o caminho é a chave do ícone guardado na memória
        val dir = File(pasta(ctx), System.currentTimeMillis().toString()).apply { mkdirs() }
        try {
            val nome = nome(ctx, uri)
            val copia = File(dir, "arquivo")
            (ctx.contentResolver.openInputStream(uri) ?: throw ArquivoInvalido("O arquivo não abriu.")).use { e -> copia.outputStream().use { copiar(e, it) } }
            val zip = runCatching { ZipFile(copia) }.getOrElse { throw ArquivoInvalido("Este arquivo não é um APK, APKS, APKM ou XAPK.") }
            zip.use { z -> if (z.getEntry("AndroidManifest.xml") != null) unico(ctx, z, copia, nome) else pacote(ctx, z, copia, dir, nome) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ArquivoInvalido) {
            dir.deleteRecursively(); throw e
        } catch (e: Exception) {
            val cheio = dir.usableSpace < 50L * 1024 * 1024
            dir.deleteRecursively()
            throw ArquivoInvalido(if (cheio) "Falta espaço no aparelho para abrir o arquivo." else "Não deu para ler o arquivo. Ele pode estar incompleto.")
        }
    }

    private fun nome(ctx: Context, uri: Uri): String =
        runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Arquivo"

    private fun unico(ctx: Context, z: ZipFile, copia: File, nome: String): ArquivoApk {
        // O Android só reconhece o APK, e mostra o ícone dele, com o nome terminado em .apk
        val apk = File(copia.parentFile, "base.apk")
        if (!copia.renameTo(apk)) throw ArquivoInvalido("Não deu para ler o arquivo.")
        val processadores = z.entries().asSequence().mapNotNull { processador(it.name) }.toSet()
        return montar(ctx, nome, apk.length(), listOf(apk), 0, false, processadores.isEmpty() || processadores.any { it in Build.SUPPORTED_ABIS })
    }

    /** "arm64-v8a" de "lib/arm64-v8a/libx.so". */
    fun processador(entrada: String): String? =
        if (entrada.startsWith("lib/") && entrada.endsWith(".so")) entrada.substring(4).substringBefore('/', "").ifEmpty { null } else null

    private suspend fun pacote(ctx: Context, z: ZipFile, copia: File, dir: File, nome: String): ArquivoApk {
        val entradas = z.entries().asSequence().filter { !it.isDirectory }.toList()
        // Num .apks do bundletool, "standalones" e "instant" repetem o que está em "splits"
        val apks = entradas.filter { it.name.endsWith(".apk", true) && !it.name.startsWith("instant/") }
            .let { l -> l.filter { it.name.startsWith("splits/") }.ifEmpty { l } }
        if (apks.isEmpty()) throw ArquivoInvalido("Este arquivo não traz nenhum APK dentro.")
        val partes = apks.map { e ->
            coroutineContext.ensureActive()
            val raiz = runCatching { z.getInputStream(e).use(::raizDoApk) }.getOrNull()
            ParteApk(e.name, if (raiz != null) raiz["split"] else Partes.peloNome(e.name))
        }
        val c = ctx.resources.configuration
        val e = Partes.escolher(partes, Build.SUPPORTED_ABIS.toList(), c.densityDpi, (0 until c.locales.size()).map { c.locales[it].language })
        if (e.partes.isEmpty()) throw ArquivoInvalido("O APK principal não está neste arquivo.")
        // Os nomes de dentro do pacote não viram nome de arquivo: um deles poderia apontar para fora da pasta
        val arquivos = e.partes.mapIndexed { i, p ->
            File(dir, if (i == 0) "base.apk" else "parte$i.apk").also { f -> z.getInputStream(z.getEntry(p.entrada)).use { ent -> f.outputStream().use { copiar(ent, it) } } }
        }
        val processadores = arquivos.flatMap { f -> ZipFile(f).use { a -> a.entries().asSequence().mapNotNull { processador(it.name) }.toList() } }.toSet()
        val a = montar(ctx, nome, copia.length(), arquivos, partes.size - arquivos.size, entradas.any { it.name.endsWith(".obb", true) },
            e.serve && (processadores.isEmpty() || processadores.any { it in Build.SUPPORTED_ABIS }))
        copia.delete()
        return a
    }

    /** Atributos do primeiro elemento do manifesto, sem descompactar o APK de dentro do pacote. */
    private fun raizDoApk(e: InputStream): Map<String, String>? {
        val z = ZipInputStream(e)
        while (true) {
            val x = z.nextEntry ?: return null
            if (x.name == "AndroidManifest.xml") return Manifesto().raiz(Manifesto.ler(z))
        }
    }

    /** O mesmo arquivo, comparado outra vez depois de uma instalação ou desinstalação. */
    fun comparar(ctx: Context, a: ArquivoApk): ArquivoApk = montar(ctx, a.nome, a.bytes, a.arquivos, a.deFora, a.temObb, a.recusa != Recusa.Processador)

    private fun montar(ctx: Context, nome: String, bytes: Long, arquivos: List<File>, deFora: Int, temObb: Boolean, processador: Boolean): ArquivoApk {
        val base = arquivos[0].path
        val lido = Pacotes.um(ctx, base) ?: throw ArquivoInvalido("O Android não reconheceu o APK. Ele pode estar incompleto.")
        val app = lido.copy(splits = arquivos.size - 1, partes = arquivos.drop(1).map { it.path }, tamanho = arquivos.sumOf { it.length() })
        val instalado = Pacotes.um(ctx, app.pacote)
        val minhas = instalado?.let { i -> Pacotes.permissoes(ctx, i.pacote).map { it.nome }.toSet() }
        return ArquivoApk(
            nome, bytes, app, arquivos, deFora, temObb, instalado,
            // Uma chave trocada vale se o arquivo traz a do instalado no histórico dele
            instalado?.let { i -> Certificados.chaves(ctx, i.pacote).lastOrNull() in Certificados.chaves(ctx, base) },
            recusa(app, processador, Build.VERSION.SDK_INT),
            if (minhas == null) emptyList() else Pacotes.permissoes(ctx, base).filter { it.nome !in minhas },
        )
    }

    /** O Android 14 deixou de instalar apps feitos para o 5.1 ou anterior; o 15, também os do 6. */
    fun recusa(app: App, processador: Boolean, sdk: Int): Recusa? {
        val alvoMinimo = when { sdk >= 35 -> 24; sdk == 34 -> 23; else -> 0 }
        return when {
            app.minimo > sdk -> Recusa.AndroidMinimo(app.minimo)
            !processador -> Recusa.Processador
            app.alvo < alvoMinimo -> Recusa.AndroidAlvo(app.alvo)
            else -> null
        }
    }

    /** Copia em pedaços e pára quando a pessoa sai da tela. */
    suspend fun copiar(e: InputStream, s: java.io.OutputStream, aoAndar: (Long) -> Unit = {}) {
        val b = ByteArray(256 * 1024)
        while (true) {
            coroutineContext.ensureActive()
            val n = e.read(b)
            if (n < 0) return
            s.write(b, 0, n)
            aoAndar(n.toLong())
        }
    }
}
