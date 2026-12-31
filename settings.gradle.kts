// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "GerenciadorDeAplicativos"
include(":app")
// Tema comum dos apps (valores, tema Compose, componentes, vidro e ícones), no submódulo tema/
apply(from = "tema/incluir.gradle.kts")
