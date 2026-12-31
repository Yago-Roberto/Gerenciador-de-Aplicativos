// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.appmanager.yrrc.ui.App
import com.appmanager.yrrc.ui.AppsVM
import com.appmanager.yrrc.ui.common.AtrasDoVidro
import com.appmanager.yrrc.ui.theme.AppsTheme

class MainActivity : ComponentActivity() {
    internal val vm: AppsVM by viewModels()
    private var primeira = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppsTheme { AtrasDoVidro { App(vm) } } }
        // Quando o Android recria a tela, o arquivo já está aberto
        if (savedInstanceState == null) abrirArquivo(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        abrirArquivo(intent)
    }

    /** "Abrir com" num APK, no gerenciador de arquivos ou no navegador. */
    private fun abrirArquivo(i: Intent?) {
        if (i?.action == Intent.ACTION_VIEW) i.data?.let { vm.analisar(it, deFora = true) }
    }

    /** A tela não é recriada quando o tema muda; sem isto os ícones da barra de status ficam na cor antiga. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }

    /** Ao voltar do instalador ou da desinstalação do sistema, a lista é lida de novo. */
    override fun onResume() {
        super.onResume()
        if (primeira) primeira = false else vm.recarregar()
    }
}
