# Apps

Gerenciador de pacotes para Android, no visual da One UI, sem root, Shizuku ou ADB.

- **Lista:** apps do usuário, do sistema, todos ou desativados, em lista ou grade, com pesquisa e ordem por nome, instalação, atualização ou tamanho.
- **Detalhes:** versão, tipo (APK único ou split), origem, Android mínimo e alvo, UID, país do certificado, datas, fonte de instalação, tempo de tela, dados e cache.
- **Por dentro:** permissões (concedidas, negadas e outras), componentes (atividades, serviços, receptores e provedores, com abrir atividade exportada), manifesto legível com salvar e copiar, e certificado (geral, hashes, publicador e assunto).
- **Ações:** abrir, extrair APK ou APKS para uma pasta, compartilhar, desinstalar (pela confirmação do sistema), seleção em lote e lista de apps em texto.

Tudo usa a API normal do Android. Tempo de tela, dados e cache pedem o **Acesso a uso**, liberado uma vez nas configurações.
O app não pede acesso à internet.

## Build

O APK de teste sai no GitHub Actions, em *Artifacts* (`Apps-debug-apk`). Os prints das telas ficam no branch `prints-ci`.

```
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

## Licença

Copyright (C) 2026 Yago Roberto Reis Costa. GPL-3.0 ou posterior (`LICENSE`). Avisos de terceiros em `THIRD_PARTY_NOTICES.md`.
