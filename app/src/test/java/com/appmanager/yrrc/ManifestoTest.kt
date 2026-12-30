// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import com.appmanager.yrrc.data.Manifesto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Monta um XML binário do Android pequeno, no mesmo formato do aapt2, para conferir a leitura. */
private class Axml(private val utf8: Boolean) {
    private val textos = ArrayList<String>()
    private val nos = ByteArrayOutputStream()
    private val mapa = ArrayList<Int>()

    fun t(s: String): Int { val i = textos.indexOf(s); if (i >= 0) return i; textos += s; return textos.size - 1 }

    /** Nomes de atributos do sistema vão primeiro, alinhados com o mapa de recursos. */
    fun attrSistema(nome: String, id: Int): Int { textos += nome; mapa += id; return textos.size - 1 }

    private fun buf(n: Int) = ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN)

    fun ns(prefixo: String, uri: String) {
        val b = buf(24); b.putShort(0x0100).putShort(16).putInt(24).putInt(1).putInt(-1).putInt(t(prefixo)).putInt(t(uri)); nos.write(b.array())
    }

    class A(val ns: Int, val nome: Int, val bruto: Int, val tipo: Int, val dado: Int)

    fun abre(nome: String, vararg attrs: A) {
        val n = 36 + 20 * attrs.size
        val b = buf(n)
        b.putShort(0x0102).putShort(16).putInt(n).putInt(1).putInt(-1)
        b.putInt(-1).putInt(t(nome)).putShort(20).putShort(20).putShort(attrs.size.toShort()).putShort(0).putShort(0).putShort(0)
        attrs.forEach { a -> b.putInt(a.ns).putInt(a.nome).putInt(a.bruto).putShort(8).put(0).put(a.tipo.toByte()).putInt(a.dado) }
        nos.write(b.array())
    }

    fun fecha(nome: String) {
        val b = buf(24); b.putShort(0x0103).putShort(16).putInt(24).putInt(1).putInt(-1).putInt(-1).putInt(t(nome)); nos.write(b.array())
    }

    fun bytes(): ByteArray {
        val corpo = ByteArrayOutputStream()
        textos.forEach { s ->
            if (utf8) {
                val u = s.toByteArray(Charsets.UTF_8)
                corpo.write(s.length); corpo.write(u.size); corpo.write(u); corpo.write(0)
            } else {
                val u = s.toByteArray(Charsets.UTF_16LE)
                corpo.write(s.length and 0xff); corpo.write(s.length shr 8); corpo.write(u); corpo.write(0); corpo.write(0)
            }
        }
        while (corpo.size() % 4 != 0) corpo.write(0)
        val offsets = buf(textos.size * 4)
        var o = 0
        textos.forEach { s -> offsets.putInt(o); o += if (utf8) 3 + s.toByteArray(Charsets.UTF_8).size else 4 + s.length * 2 }
        val tamPool = 28 + textos.size * 4 + corpo.size()
        val pool = buf(28)
        pool.putShort(0x0001).putShort(28).putInt(tamPool).putInt(textos.size).putInt(0).putInt(if (utf8) 0x100 else 0)
            .putInt(28 + textos.size * 4).putInt(0)
        val tamMapa = 8 + mapa.size * 4
        val m = buf(tamMapa); m.putShort(0x0180).putShort(8).putInt(tamMapa); mapa.forEach { m.putInt(it) }
        val total = 8 + tamPool + tamMapa + nos.size()
        val saida = ByteArrayOutputStream()
        saida.write(buf(8).putShort(0x0003).putShort(8).putInt(total).array())
        saida.write(pool.array()); saida.write(offsets.array()); saida.write(corpo.toByteArray())
        saida.write(m.array()); saida.write(nos.toByteArray())
        return saida.toByteArray()
    }
}

class ManifestoTest {
    private val android = "http://schemas.android.com/apk/res/android"

    private fun exemplo(utf8: Boolean, apagarNomes: Boolean = false): ByteArray {
        val x = Axml(utf8)
        val vc = x.attrSistema(if (apagarNomes) "" else "versionCode", 0x0101021b)
        val ms = x.attrSistema(if (apagarNomes) "" else "minSdkVersion", 0x0101020c)
        val ex = x.attrSistema(if (apagarNomes) "" else "exported", 0x01010010)
        val ns = x.t(android)
        x.ns("android", android)
        x.abre("manifest", Axml.A(ns, vc, -1, 0x10, 5), Axml.A(-1, x.t("package"), x.t("com.exemplo.notas"), 0x03, x.t("com.exemplo.notas")))
        x.abre("uses-sdk", Axml.A(ns, ms, -1, 0x10, 29))
        x.fecha("uses-sdk")
        x.abre("application")
        x.abre("activity", Axml.A(ns, ex, -1, 0x12, -1), Axml.A(-1, x.t("tema"), -1, 0x01, 0x7f0a0002))
        x.fecha("activity")
        x.fecha("application")
        x.fecha("manifest")
        return x.bytes()
    }

    private val esperado = """
        <manifest
            xmlns:android="http://schemas.android.com/apk/res/android"
            android:versionCode="5"
            package="com.exemplo.notas">
          <uses-sdk
              android:minSdkVersion="29" />
          <application>
            <activity
                android:exported="true"
                tema="@0x7f0a0002" />
          </application>
        </manifest>
    """.trimIndent() + "\n"

    @Test fun utf8() = assertEquals(esperado, Manifesto().decodificar(exemplo(true)))

    @Test fun utf16() = assertEquals(esperado, Manifesto().decodificar(exemplo(false)))

    @Test fun nomesApagados() {
        val nomes = mapOf(0x0101021b to "versionCode", 0x0101020c to "minSdkVersion", 0x01010010 to "exported")
        assertEquals(esperado, Manifesto { nomes[it] }.decodificar(exemplo(true, apagarNomes = true)))
    }

    @Test fun semNomeConhecido() {
        val t = Manifesto().decodificar(exemplo(true, apagarNomes = true))
        assertTrue(t, t.contains("android:attr_0101020c=\"29\""))
    }

    @Test fun atributosDaRaiz() {
        val r = Manifesto().raiz(exemplo(true))
        assertEquals("com.exemplo.notas", r["package"])
        assertEquals(null, r["split"])
    }

    @Test fun valores() {
        assertEquals("16dp", Manifesto.valor(0x05, (16 shl 8) or 1) { "" })
        assertEquals("1.5", Manifesto.valor(0x04, 1.5f.toRawBits()) { "" })
        assertEquals("#ff112233", Manifesto.valor(0x1c, 0xff112233.toInt()) { "" })
        assertEquals("@null", Manifesto.valor(0x01, 0) { "" })
    }
}
