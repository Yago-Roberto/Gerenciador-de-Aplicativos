// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Yago Roberto Reis Costa
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.appmanager.yrrc"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.appmanager.yrrc"
        minSdk = 31
        targetSdk = 37
        versionCode = 110
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Chave fixa do release: o CI monta o arquivo a partir dos secrets ASSINATURA_* do GitHub (ver o README).
    // Sem eles, o APK de release sai sem assinatura.
    val chave = System.getenv("ASSINATURA_ARQUIVO")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (chave != null) {
            create("release") {
                storeFile = chave
                storePassword = System.getenv("ASSINATURA_SENHA")
                keyAlias = System.getenv("ASSINATURA_ALIAS")
                // o CI passa a variável vazia quando o secret não existe; aí vale a senha do arquivo
                keyPassword = System.getenv("ASSINATURA_SENHA_CHAVE")?.takeIf { it.isNotEmpty() } ?: System.getenv("ASSINATURA_SENHA")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            // É este o APK instalado no celular: em modo de depuração o Android roda o código bem mais devagar.
            isDebuggable = false
            // Os testes do aparelho mexem por dentro do app, então rodam sem o R8: -PsemR8
            isMinifyEnabled = !providers.gradleProperty("semR8").isPresent
            isShrinkResources = isMinifyEnabled
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (chave != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":tema-ui"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.window)
    implementation(libs.haze)
    implementation(libs.haze.blur)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
}
