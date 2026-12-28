// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.apps.is2gothic.ui.App
import com.apps.is2gothic.ui.AppsVM
import com.apps.is2gothic.ui.theme.AppsTheme

class MainActivity : ComponentActivity() {
    internal val vm: AppsVM by viewModels()
    private var primeira = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppsTheme { App(vm) } }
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
