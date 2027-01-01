# Avisos de terceiros

O código deste repositório é Copyright (C) 2026 Yago Roberto Reis Costa, sob a GNU GPL versão 3 ou posterior
(GPL-3.0-or-later; ver `LICENSE`). O app usa os componentes abaixo, cada um sob a sua própria licença.

## Bibliotecas do app (Apache License 2.0)

- Kotlin standard library e kotlinx.coroutines — JetBrains s.r.o. e colaboradores
- AndroidX: Core, Activity, Lifecycle, Window — The Android Open Source Project
- Jetpack Compose (UI, Foundation, Material 3) — The Android Open Source Project, com partes da JetBrains
- Haze (vidro fosco das barras) — Chris Banes e colaboradores, https://github.com/chrisbanes/haze
- JSpecify — The JSpecify Authors, https://github.com/jspecify/jspecify

Texto da Apache License 2.0: `app/src/main/assets/licencas/apache-2.0.txt` e https://www.apache.org/licenses/LICENSE-2.0

## Tema comum dos apps (submódulo `tema/`)

- Tema, fonte do sistema, cabeçalho que recolhe, barras de vidro, chaves, diálogos, folhas, pesquisa e ícones comuns
  vêm do Tema (https://github.com/Yago-Roberto/Tema), do mesmo autor, sob a Apache License 2.0.

## Ícones

- Os ícones da interface e o ícone do app são desenho próprio, sob a licença deste projeto. Os da interface são gerados
  por `scripts/icones.py` e o do app em `scripts/icone_frente.svg`.

## Ferramentas de build (não vão dentro do app)

- Gradle Wrapper (`gradle/wrapper/gradle-wrapper.jar`) — Gradle Inc. Apache License 2.0.
- Android Gradle Plugin e plugins do Kotlin — Google e JetBrains. Apache License 2.0.
