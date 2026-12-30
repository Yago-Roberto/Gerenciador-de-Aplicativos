// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.content.Context
import android.content.pm.PackageManager
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.util.Date

data class Certificado(
    val algoritmo: String,
    val criado: Date,
    val validoAte: Date,
    val serie: String,
    val chave: String,
    val md5: String,
    val sha1: String,
    val sha256: String,
    val publicador: Nome,
    val assunto: Nome,
    /** Mais de um certificado no histórico: a chave do app já foi trocada (rotação). */
    val trocas: Int,
) {
    /** Chave de teste do Android Studio: serve para testar, não para distribuir. */
    val depuracao: Boolean get() = assunto.nome == "Android Debug"
}

object Certificados {
    /** As chaves que o Android aceita como sendo do mesmo dono: a atual e as que ela já substituiu. */
    fun chaves(ctx: Context, alvo: String): List<String> {
        val si = Pacotes.info(ctx, alvo, PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo ?: return emptyList()
        val todas = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
        return todas.orEmpty().map { hash("SHA-256", it.toByteArray()) }
    }

    fun de(ctx: Context, alvo: String): List<Certificado> {
        val si = Pacotes.info(ctx, alvo, PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo ?: return emptyList()
        val assinaturas = (if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory).orEmpty()
        val trocas = if (si.hasMultipleSigners()) 0 else (si.signingCertificateHistory?.size ?: 1) - 1
        val fabrica = CertificateFactory.getInstance("X.509")
        // No histórico, a última é a chave atual
        val atuais = if (si.hasMultipleSigners()) assinaturas.toList() else listOfNotNull(assinaturas.lastOrNull())
        return atuais.mapNotNull { s ->
            runCatching {
                val bytes = s.toByteArray()
                ler(fabrica.generateCertificate(ByteArrayInputStream(bytes)) as X509Certificate, bytes, trocas)
            }.getOrNull()
        }
    }

    fun ler(c: X509Certificate, bytes: ByteArray, trocas: Int = 0): Certificado {
        val chave = when (val k = c.publicKey) {
            is RSAPublicKey -> "RSA ${k.modulus.bitLength()} bits"
            is ECPublicKey -> "EC ${k.params.order.bitLength()} bits"
            else -> k.algorithm
        }
        return Certificado(
            algoritmo = c.sigAlgName,
            criado = c.notBefore,
            validoAte = c.notAfter,
            serie = c.serialNumber.toString(16),
            chave = chave,
            md5 = hash("MD5", bytes),
            sha1 = hash("SHA-1", bytes),
            sha256 = hash("SHA-256", bytes),
            publicador = Dn.nome(c.issuerX500Principal.getName("RFC2253")),
            assunto = Dn.nome(c.subjectX500Principal.getName("RFC2253")),
            trocas = trocas,
        )
    }

    fun hash(algoritmo: String, bytes: ByteArray): String =
        MessageDigest.getInstance(algoritmo).digest(bytes).joinToString("") { "%02x".format(it) }
}
