// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.appmanager.yrrc

import android.app.Application
import com.appmanager.yrrc.data.Ajustes

class AppApps : Application() {
    override fun onCreate() {
        super.onCreate()
        Ajustes.abrir(this)
    }
}
