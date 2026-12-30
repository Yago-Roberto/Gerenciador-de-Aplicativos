// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc.data

import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import android.provider.Settings

private const val P = "android.permission."

/**
 * Um assunto do painel de permissões. O Android 10 deixou de informar o grupo de cada permissão, então a divisão fica
 * aqui, igual à das configurações do sistema. [de] e [ate] são as versões em que o grupo faz sentido: no 13, "Arquivos
 * e mídia" virou três permissões, e as notificações passaram a ter pergunta.
 */
enum class Grupo(val rotulo: String, val permissoes: List<String>, val de: Int = 0, val ate: Int = Int.MAX_VALUE) {
    Localizacao("Localização", listOf("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION")),
    Camera("Câmera", listOf("CAMERA")),
    Microfone("Microfone", listOf("RECORD_AUDIO")),
    Contatos("Contatos", listOf("READ_CONTACTS", "WRITE_CONTACTS", "GET_ACCOUNTS")),
    Fotos("Fotos e vídeos", listOf("READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_VISUAL_USER_SELECTED"), de = 33),
    Audio("Músicas e áudios", listOf("READ_MEDIA_AUDIO"), de = 33),
    Arquivos("Arquivos e mídia", listOf("READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE"), ate = 32),
    Calendario("Calendário", listOf("READ_CALENDAR", "WRITE_CALENDAR")),
    Telefone("Telefone", listOf("READ_PHONE_STATE", "READ_PHONE_NUMBERS", "CALL_PHONE", "ANSWER_PHONE_CALLS", "ADD_VOICEMAIL", "USE_SIP", "ACCEPT_HANDOVER")),
    Chamadas("Registro de chamadas", listOf("READ_CALL_LOG", "WRITE_CALL_LOG", "PROCESS_OUTGOING_CALLS")),
    Sms("SMS", listOf("SEND_SMS", "RECEIVE_SMS", "READ_SMS", "RECEIVE_WAP_PUSH", "RECEIVE_MMS")),
    Notificacoes("Notificações", listOf("POST_NOTIFICATIONS"), de = 33),
    Perto("Dispositivos por perto", listOf("BLUETOOTH_SCAN", "BLUETOOTH_CONNECT", "BLUETOOTH_ADVERTISE", "NEARBY_WIFI_DEVICES", "UWB_RANGING", "RANGING", "ACCESS_LOCAL_NETWORK")),
    Movimento("Atividade física", listOf("ACTIVITY_RECOGNITION")),
    Corpo("Sensores corporais", listOf("BODY_SENSORS", "BODY_SENSORS_BACKGROUND"));

    val completas = permissoes.map { P + it }
}

/**
 * Acessos que o Android não pergunta: a pessoa libera numa tela própria das configurações. Os três últimos não são
 * permissões pedidas, e sim serviços que o app oferece e a pessoa liga.
 */
enum class Especial(val rotulo: String, val permissao: String? = null, val servico: String? = null) {
    TodosArquivos("Todos os arquivos", P + "MANAGE_EXTERNAL_STORAGE"),
    Sobrepor("Aparecer sobre outros apps", P + "SYSTEM_ALERT_WINDOW"),
    InstalarApps("Instalar apps", P + "REQUEST_INSTALL_PACKAGES"),
    MudarAjustes("Mudar configurações do sistema", P + "WRITE_SETTINGS"),
    VerUso("Acesso a uso", P + "PACKAGE_USAGE_STATS"),
    LerNotificacoes("Ler notificações", servico = P + "BIND_NOTIFICATION_LISTENER_SERVICE"),
    Acessibilidade("Acessibilidade", servico = P + "BIND_ACCESSIBILITY_SERVICE"),
    Administrador("Administrador do aparelho", servico = P + "BIND_DEVICE_ADMIN"),
}

/** Um app dentro de uma permissão. [sempre]: vale também com o app fechado, só para a localização. */
data class Acesso(val pacote: String, val permitido: Boolean, val sempre: Boolean = false)

/** O que o painel mostra: em cada assunto, os apps que pedem e quais deles podem. */
class Painel(val grupos: Map<Grupo, List<Acesso>>, val especiais: Map<Especial, List<Acesso>>)

object Permissoes {
    /** As permissões de um grupo que o app pede, com a resposta de cada uma. Nulo se ele não pede nenhuma. */
    fun noGrupo(pacote: String, grupo: Grupo, pedidas: Map<String, Boolean>): Acesso? {
        val minhas = grupo.completas.filter { it in pedidas }
        if (minhas.isEmpty()) return null
        return Acesso(pacote, minhas.any { pedidas.getValue(it) }, pedidas[P + "ACCESS_BACKGROUND_LOCATION"] == true && grupo == Grupo.Localizacao)
    }

    /** Lê todos os apps de uma vez. Lento: chame fora da linha principal. */
    fun painel(ctx: Context): Painel {
        val pm = ctx.packageManager
        val sdk = Build.VERSION.SDK_INT
        // Só entra a permissão que este Android conhece e pergunta
        val existe = HashMap<String, Boolean>()
        fun perguntada(nome: String) = existe.getOrPut(nome) {
            runCatching { pm.getPermissionInfo(nome, 0).protection == PermissionInfo.PROTECTION_DANGEROUS }.getOrDefault(false)
        }
        val pacotes = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS or PackageManager.MATCH_DISABLED_COMPONENTS)
        val pedidos = pacotes.associate { p ->
            val estados = p.requestedPermissionsFlags
            p.packageName to p.requestedPermissions.orEmpty().withIndex().associate { (i, n) ->
                n to (estados != null && i < estados.size && estados[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0)
            }
        }
        val grupos = Grupo.entries.filter { sdk in it.de..it.ate }.associateWith { g ->
            pedidos.mapNotNull { (pacote, todas) -> noGrupo(pacote, g, todas.filterKeys { it in g.completas && perguntada(it) }) }
        }
        val uids = pacotes.associate { it.packageName to (it.applicationInfo?.uid ?: -1) }
        val especiais = Especial.entries.associateWith { e ->
            if (e.permissao != null) pedidos.filterValues { e.permissao in it }.map { (pacote, todas) ->
                Acesso(pacote, liberado(ctx, e.permissao, uids.getValue(pacote), pacote, todas.getValue(e.permissao)))
            } else servicos(ctx, e)
        }
        return Painel(grupos.filterValues { it.isNotEmpty() }, especiais.filterValues { it.isNotEmpty() })
    }

    /** Estado de um acesso especial. Quando a pessoa nunca mexeu nele, vale o que o sistema deu na instalação. */
    private fun liberado(ctx: Context, permissao: String, uid: Int, pacote: String, dada: Boolean): Boolean {
        // O Android 12 não informa o controle do acesso a uso
        val op = AppOpsManager.permissionToOp(permissao) ?: AppOpsManager.OPSTR_GET_USAGE_STATS.takeIf { permissao == Especial.VerUso.permissao } ?: return dada
        val modo = runCatching { ctx.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(op, uid, pacote) }.getOrNull() ?: return dada
        return when (modo) {
            AppOpsManager.MODE_ALLOWED, AppOpsManager.MODE_FOREGROUND -> true
            AppOpsManager.MODE_DEFAULT -> dada
            else -> false
        }
    }

    /** Apps que oferecem o serviço, e se a pessoa ligou: leitor de notificações, acessibilidade e administrador. */
    private fun servicos(ctx: Context, e: Especial): List<Acesso> {
        val pm = ctx.packageManager
        val ligados: Set<String> = when (e) {
            Especial.LerNotificacoes -> componentes(runCatching { Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") }.getOrNull())
            Especial.Acessibilidade -> componentes(Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES))
            else -> ctx.getSystemService(DevicePolicyManager::class.java).activeAdmins.orEmpty().map { it.packageName }.toSet()
        }
        val acao = when (e) {
            Especial.LerNotificacoes -> "android.service.notification.NotificationListenerService"
            Especial.Acessibilidade -> "android.accessibilityservice.AccessibilityService"
            else -> "android.app.action.DEVICE_ADMIN_ENABLED"
        }
        val i = android.content.Intent(acao)
        val f = PackageManager.MATCH_DISABLED_COMPONENTS
        val oferecem = if (e == Especial.Administrador) pm.queryBroadcastReceivers(i, f).mapNotNull { it.activityInfo } else pm.queryIntentServices(i, f).mapNotNull { it.serviceInfo }
        return oferecem.map { it.packageName }.distinct().map { Acesso(it, it in ligados) }
    }

    /** Pacotes de uma lista de componentes separada por dois-pontos, como o sistema guarda. */
    fun componentes(lista: String?): Set<String> =
        lista.orEmpty().split(':').mapNotNull { c -> c.substringBefore('/', "").trim().ifEmpty { null } }.toSet()
}
