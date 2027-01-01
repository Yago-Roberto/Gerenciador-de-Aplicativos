// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
plugins {
    alias(libs.plugins.android.application) apply false
    // O tema comum (submódulo em tema/) entra como biblioteca Android
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
