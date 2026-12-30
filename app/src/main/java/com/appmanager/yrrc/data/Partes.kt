// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

/** Um APK de dentro de um pacote. [split] é nulo no principal; [entrada] é o lugar dele no arquivo. */
data class ParteApk(val entrada: String, val split: String?)

/** O que este aparelho usa de um pacote dividido. [serve] é falso se nenhuma parte é do processador dele. */
class Escolha(val partes: List<ParteApk>, val serve: Boolean)

/** Escolhe, entre as partes de um APKS, APKM ou XAPK, as que combinam com o aparelho, como a loja faz. */
object Partes {
    private val DENSIDADES = mapOf("ldpi" to 120, "mdpi" to 160, "tvdpi" to 213, "hdpi" to 240, "xhdpi" to 320, "xxhdpi" to 480, "xxxhdpi" to 640)
    private val PROCESSADORES = setOf("arm64_v8a", "armeabi_v7a", "armeabi", "x86", "x86_64", "riscv64", "mips", "mips64")
    private val IDIOMA = Regex("[a-z]{2,3}([_-].+)?")
    // O Android ainda usa os códigos antigos de três idiomas
    private val ANTIGOS = mapOf("iw" to "he", "in" to "id", "ji" to "yi")

    private fun idioma(t: String) = t.substringBefore('_').substringBefore('-').let { ANTIGOS[it] ?: it }

    /** Escolhas como "config.arm64_v8a" ou "camera.config.xxhdpi": o que vem depois de "config." e o módulo, antes. */
    private fun alvo(split: String): Pair<String, String>? {
        val i = split.lastIndexOf("config.")
        return if (i < 0) null else split.substring(0, i) to split.substring(i + 7)
    }

    fun escolher(partes: List<ParteApk>, processadores: List<String>, densidade: Int, idiomas: List<String>): Escolha {
        val base = partes.filter { it.split.isNullOrEmpty() }
        val meus = processadores.map { it.replace('-', '_') }
        val falo = idiomas.map(::idioma).toSet()
        var serve = true
        val saida = ArrayList<ParteApk>()
        // Um pacote pode trazer mais de um APK inteiro, um para cada tipo de aparelho
        saida += base.firstOrNull { b -> b.entrada.substringAfterLast('/').startsWith("base") }
            ?: meus.firstNotNullOfOrNull { a -> base.firstOrNull { it.entrada.contains(a) } } ?: base.firstOrNull() ?: return Escolha(emptyList(), false)
        val (config, modulos) = partes.filter { !it.split.isNullOrEmpty() }.partition { alvo(it.split!!) != null }
        saida += modulos
        config.groupBy { alvo(it.split!!)!!.first }.values.forEach { doModulo ->
            val por = doModulo.groupBy { p ->
                val t = alvo(p.split!!)!!.second
                when { t in PROCESSADORES -> 'p'; t in DENSIDADES -> 'd'; IDIOMA.matches(t) -> 'i'; else -> 'o' }
            }
            por['p']?.let { l ->
                val p = meus.firstNotNullOfOrNull { a -> l.firstOrNull { alvo(it.split!!)!!.second == a } }
                if (p == null) serve = false else saida += p
            }
            // A densidade igual ou a primeira acima; sem nenhuma acima, a maior
            por['d']?.let { l ->
                val ordem = l.sortedBy { DENSIDADES.getValue(alvo(it.split!!)!!.second) }
                saida += ordem.firstOrNull { DENSIDADES.getValue(alvo(it.split!!)!!.second) >= densidade } ?: ordem.last()
            }
            por['i']?.let { l -> saida += l.filter { idioma(alvo(it.split!!)!!.second) in falo } }
            por['o']?.let { saida += it }
        }
        return Escolha(saida.distinct(), serve)
    }

    /** Nome da parte pelo nome do arquivo, para quando não dá para ler o manifesto dela. */
    fun peloNome(entrada: String): String? {
        val n = entrada.substringAfterLast('/').removeSuffix(".apk").removePrefix("split_")
        return if (alvo(n) != null) n else null
    }
}
