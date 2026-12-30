// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

/**
 * Lê o AndroidManifest.xml de dentro do APK, que vem no formato binário do Android (AXML), e devolve o
 * texto XML com recuo. [nomeAtributo] traduz o número de um atributo do sistema no nome dele, para os
 * APKs que tiram os nomes dos atributos do arquivo.
 */
class Manifesto(private val nomeAtributo: (Int) -> String? = { null }) {

    fun doApk(apk: String): String = ZipFile(File(apk)).use { z ->
        val e = z.getEntry("AndroidManifest.xml") ?: error("O APK não tem AndroidManifest.xml")
        decodificar(z.getInputStream(e).use(::ler))
    }

    /** Atributos do primeiro elemento, como o pacote e o nome da parte. */
    fun raiz(bytes: ByteArray): Map<String, String> =
        // Os valores vêm escapados, então o primeiro ">" é o fim do elemento
        Regex("""(\S+)="([^"]*)"""").findAll(decodificar(bytes).substringBefore('>')).associate { it.groupValues[1] to it.groupValues[2] }

    fun decodificar(bytes: ByteArray): String {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(bytes.size >= 8 && b.getShort(0).toInt() and 0xffff == RES_XML_TYPE) { "Não é um XML binário do Android" }
        val total = minOf(b.getInt(4), bytes.size)
        var textos = emptyList<String>()
        var mapa = IntArray(0)
        val prefixos = LinkedHashMap<String, String>()
        val pendentes = ArrayList<Pair<String, String>>()
        val saida = StringBuilder()
        var nivel = 0
        var abertoSemFilhos = false
        var pos = b.getShort(2).toInt() and 0xffff

        fun txt(i: Int) = if (i < 0 || i >= textos.size) "" else textos[i]
        fun recuo(n: Int) = "  ".repeat(n)

        while (pos + 8 <= total) {
            val tipo = b.getShort(pos).toInt() and 0xffff
            val cabecalho = b.getShort(pos + 2).toInt() and 0xffff
            val tamanho = b.getInt(pos + 4)
            if (tamanho < 8 || pos + tamanho > total) break
            val ext = pos + cabecalho
            when (tipo) {
                RES_STRING_POOL_TYPE -> textos = lerTextos(b, pos)
                RES_XML_RESOURCE_MAP_TYPE -> mapa = IntArray((tamanho - cabecalho) / 4) { b.getInt(ext + it * 4) }
                RES_XML_START_NAMESPACE_TYPE -> {
                    val prefixo = txt(b.getInt(ext)); val uri = txt(b.getInt(ext + 4))
                    prefixos[uri] = prefixo
                    pendentes += prefixo to uri
                }
                RES_XML_START_ELEMENT_TYPE -> {
                    if (abertoSemFilhos) saida.append(">\n")
                    val nome = txt(b.getInt(ext + 4))
                    val inicioAttr = b.getShort(ext + 8).toInt() and 0xffff
                    val tamAttr = b.getShort(ext + 10).toInt() and 0xffff
                    val nAttr = b.getShort(ext + 12).toInt() and 0xffff
                    saida.append(recuo(nivel)).append('<').append(nome)
                    val linhas = ArrayList<String>()
                    pendentes.forEach { (p, u) -> linhas += "xmlns:$p=\"${escapar(u)}\"" }
                    pendentes.clear()
                    for (i in 0 until nAttr) {
                        val a = ext + inicioAttr + i * tamAttr
                        val ns = txt(b.getInt(a))
                        val idNome = b.getInt(a + 4)
                        var n = txt(idNome)
                        if (n.isEmpty() && idNome in mapa.indices) n = nomeAtributo(mapa[idNome]) ?: "attr_%08x".format(mapa[idNome])
                        val prefixo = prefixos[ns]?.let { "$it:" } ?: ""
                        val bruto = b.getInt(a + 8)
                        val tipoValor = b.get(a + 15).toInt() and 0xff
                        val dado = b.getInt(a + 16)
                        val valor = if (bruto >= 0 && tipoValor == TYPE_STRING) txt(bruto) else valor(tipoValor, dado, ::txt)
                        linhas += "$prefixo$n=\"${escapar(valor)}\""
                    }
                    linhas.forEach { saida.append('\n').append(recuo(nivel + 2)).append(it) }
                    nivel++
                    abertoSemFilhos = true
                }
                RES_XML_END_ELEMENT_TYPE -> {
                    nivel--
                    if (abertoSemFilhos) saida.append(" />\n")
                    else saida.append(recuo(nivel)).append("</").append(txt(b.getInt(ext + 4))).append(">\n")
                    abertoSemFilhos = false
                }
                RES_XML_CDATA_TYPE -> {
                    if (abertoSemFilhos) { saida.append(">\n"); abertoSemFilhos = false }
                    saida.append(recuo(nivel)).append(escapar(txt(b.getInt(ext)))).append('\n')
                }
            }
            pos += tamanho
        }
        return saida.toString()
    }

    private fun lerTextos(b: ByteBuffer, inicio: Int): List<String> {
        // Num arquivo com defeito o número pode ser absurdo; cada texto ocupa ao menos quatro bytes na tabela
        val n = b.getInt(inicio + 8).coerceIn(0, b.limit() / 4)
        val flags = b.getInt(inicio + 16)
        val comecoTextos = inicio + b.getInt(inicio + 20)
        val utf8 = flags and UTF8_FLAG != 0
        val cab = b.getShort(inicio + 2).toInt() and 0xffff
        return List(n) { i ->
            runCatching {
                var p = comecoTextos + b.getInt(inicio + cab + i * 4)
                if (utf8) {
                    // Primeiro o tamanho em UTF-16 (ignorado), depois o tamanho em bytes
                    p += if (b.get(p).toInt() and 0x80 != 0) 2 else 1
                    var len = b.get(p).toInt() and 0xff
                    if (len and 0x80 != 0) { len = (len and 0x7f shl 8) or (b.get(p + 1).toInt() and 0xff); p += 2 } else p += 1
                    String(b.array(), p, len, Charsets.UTF_8)
                } else {
                    var len = b.getShort(p).toInt() and 0xffff
                    if (len and 0x8000 != 0) { len = (len and 0x7fff shl 16) or (b.getShort(p + 2).toInt() and 0xffff); p += 4 } else p += 2
                    String(b.array(), p, len * 2, Charsets.UTF_16LE)
                }
            }.getOrDefault("")
        }
    }

    companion object {
        /** Nenhum manifesto de verdade chega perto disto; um arquivo malicioso poderia encher a memória. */
        private const val LIMITE = 32 * 1024 * 1024

        fun ler(e: InputStream): ByteArray {
            val s = ByteArrayOutputStream()
            val b = ByteArray(64 * 1024)
            while (true) {
                val n = e.read(b)
                if (n < 0) return s.toByteArray()
                s.write(b, 0, n)
                check(s.size() <= LIMITE) { "O manifesto é grande demais" }
            }
        }

        const val RES_STRING_POOL_TYPE = 0x0001
        const val RES_XML_TYPE = 0x0003
        const val RES_XML_START_NAMESPACE_TYPE = 0x0100
        const val RES_XML_END_NAMESPACE_TYPE = 0x0101
        const val RES_XML_START_ELEMENT_TYPE = 0x0102
        const val RES_XML_END_ELEMENT_TYPE = 0x0103
        const val RES_XML_CDATA_TYPE = 0x0104
        const val RES_XML_RESOURCE_MAP_TYPE = 0x0180
        const val UTF8_FLAG = 0x100

        const val TYPE_NULL = 0x00
        const val TYPE_REFERENCE = 0x01
        const val TYPE_ATTRIBUTE = 0x02
        const val TYPE_STRING = 0x03
        const val TYPE_FLOAT = 0x04
        const val TYPE_DIMENSION = 0x05
        const val TYPE_FRACTION = 0x06
        const val TYPE_INT_DEC = 0x10
        const val TYPE_INT_HEX = 0x11
        const val TYPE_INT_BOOLEAN = 0x12

        private val UNIDADES = arrayOf("px", "dp", "sp", "pt", "in", "mm")
        private val RADIX = floatArrayOf(1f / (1 shl 8), 1f / (1 shl 15), 1f / (1 shl 23), 1f / (1L shl 31).toFloat())

        private fun complexo(d: Int): Float = (d and 0xffffff00.toInt()) * RADIX[(d shr 4) and 3]

        private fun num(f: Float): String = if (f == f.toLong().toFloat()) f.toLong().toString() else f.toString()

        fun valor(tipo: Int, d: Int, txt: (Int) -> String): String = when (tipo) {
            TYPE_NULL -> ""
            TYPE_REFERENCE -> if (d == 0) "@null" else "@0x%08x".format(d)
            TYPE_ATTRIBUTE -> "?0x%08x".format(d)
            TYPE_STRING -> txt(d)
            TYPE_FLOAT -> num(Float.fromBits(d))
            TYPE_DIMENSION -> num(complexo(d)) + UNIDADES.getOrElse(d and 0xf) { "" }
            TYPE_FRACTION -> num(complexo(d) * 100) + if (d and 0xf == 0) "%" else "%p"
            TYPE_INT_DEC -> d.toString()
            TYPE_INT_HEX -> "0x%x".format(d)
            TYPE_INT_BOOLEAN -> if (d != 0) "true" else "false"
            in 0x1c..0x1f -> "#%08x".format(d)
            else -> "0x%08x".format(d)
        }

        fun escapar(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    }
}
