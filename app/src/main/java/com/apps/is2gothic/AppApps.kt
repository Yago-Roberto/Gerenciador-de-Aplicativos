// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.apps.is2gothic

import android.app.Application
import com.apps.is2gothic.data.Ajustes

class AppApps : Application() {
    override fun onCreate() {
        super.onCreate()
        Ajustes.abrir(this)
    }
}
