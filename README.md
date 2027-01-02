# Gerenciador de Aplicativos

![Licença Apache 2.0](https://img.shields.io/badge/licen%C3%A7a-Apache%202.0-blue)
![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84)
![Kotlin e Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF)

App para Android que mostra o que cada app instalado tem por dentro, o que ele pode fazer e quanto ocupa.
Visual inspirado na One UI e cores dinâmicas do sistema, sem root, Shizuku ou ADB, sem anúncios e sem acesso à internet.
Projeto independente: veja o [aviso legal](#aviso-legal).

<p align="center">
  <img src="docs/prints/telas.webp" alt="Cinco telas do app no celular: lista, detalhes, permissões, memória e uso" width="860">
</p>
<p align="center">
  <img src="docs/prints/telas-grandes.webp" alt="O app num tablet deitado e num dobrável aberto" width="860">
</p>

## O que faz

- **Lista:** apps do usuário, do sistema, todos ou desativados, em lista ou grade, com pesquisa e ordem por nome,
  instalação, atualização ou tamanho.
- **Detalhes:** versão, tipo (APK único ou dividido), origem, Android mínimo e alvo, UID, país do certificado, datas,
  fonte de instalação, tempo de tela, dados e cache.
- **Por dentro:** permissões, componentes, manifesto legível e certificado com os hashes.
- **Ações:** abrir, extrair o APK ou o APKS para uma pasta, compartilhar, desinstalar e seleção de vários apps.

### Ferramentas

- **Permissões:** quais apps usam câmera, microfone, localização e outros acessos, inclusive os especiais, como
  acessibilidade, notificações e aparecer sobre outros apps.
- **Memória:** o que ocupa o armazenamento, os apps maiores, os de maior cache, os que estão sem uso e o total da RAM.
- **Uso dos apps:** tempo de tela por dia e internet de cada app nos últimos sete dias.
- **Estatísticas:** apps por Android alvo, Android mínimo, origem e tipo.
- **Analisar e instalar:** abre APK, APKS, APKM e XAPK, compara com o que está instalado (versão, assinatura e
  permissões novas), avisa o que impede a instalação e escolhe só as partes deste aparelho.
- **Lista de apps em texto:** nome, pacote e versão.

### Telas grandes

No tablet, a lista fica à esquerda e os detalhes ao lado. No dobrável aberto, cada tela ocupa uma página; meio aberto, os
detalhes ficam na parte de pé. No celular deitado, os ícones viram uma coluna. Dobrar ou girar não perde a tela.

## O que o Android não deixa fazer sem root

- Mudar a permissão de outro app: o botão leva à tela do app nas configurações do sistema.
- Limpar o cache de outro app: também é feito nas configurações.
- Ver a RAM usada por cada app: o Android só informa o total.
- Instalar ou desinstalar sem confirmar: o sistema sempre pergunta.
- Copiar o arquivo OBB de um XAPK: o app instala os APKs e avisa que os dados ficam de fora.

## Privacidade

O app não tem permissão de internet, e a CI confere isso em cada APK. Tudo o que ele lê fica no aparelho. Ele pede:

| Permissão | Para quê |
|---|---|
| Ver todos os apps (`QUERY_ALL_PACKAGES`) | Montar a lista |
| Acesso a uso (`PACKAGE_USAGE_STATS`) | Tempo de tela, internet, dados e cache. É opcional e liberado por você nas configurações |
| Instalar apps (`REQUEST_INSTALL_PACKAGES`) | Instalar o arquivo que você abriu, com a confirmação do sistema |
| Desinstalar (`REQUEST_DELETE_PACKAGES`) | Pedir a desinstalação, com a confirmação do sistema |

## Instalar

1. Baixe o APK da versão mais recente na aba [Releases](../../releases).
2. Abra o arquivo no celular e permita a instalação pelo navegador ou pelo app de arquivos, se o Android pedir.

Requer Android 12 ou mais novo. As versões são assinadas sempre com a mesma chave, então cada versão nova instala por
cima da anterior.

## Compilar

Com o JDK 17 ou mais novo e o Android SDK. O tema comum dos apps fica no submódulo `tema/`
([Tema](https://github.com/Yago-Roberto/Tema)), então clone com `git clone --recursive` ou rode
`git submodule update --init` depois:

```sh
./gradlew :app:testDebugUnitTest  # testes do manifesto, das partes do APK, do uso e da arrumação das telas
./gradlew :app:assembleDebug      # APK de teste
```

O APK de release assinado sai do GitHub Actions: ao publicar uma versão na aba Releases, ele é gerado e anexado a ela. A
chave fica fora do repositório, nos secrets `ASSINATURA_BASE64` (o arquivo `.jks` em base64), `ASSINATURA_SENHA`,
`ASSINATURA_ALIAS` e, se for diferente da senha do arquivo, `ASSINATURA_SENHA_CHAVE`.

A CI também roda os testes em emuladores com o Android 12 e o 15, com prints no branch `prints-ci`.

## Estrutura

- `app/src/main/java/com/appmanager/yrrc/data/`: leitura dos pacotes, do manifesto, dos certificados, das permissões, do uso e
  da memória; análise e instalação de arquivos.
- `app/src/main/java/com/appmanager/yrrc/ui/`: telas em Compose; `Arranjo.kt` escolhe a arrumação pelo tamanho e pela dobra da
  tela; `ui/common/` tem os ícones do app e a ponte com o tema.
- `tema/`: submódulo com o tema comum dos apps (valores, tema Compose, componentes, vidro e ícones comuns). Para trazer
  uma versão nova: `git submodule update --remote tema` e commit.
- `scripts/icones.py`: gera os ícones da interface; `scripts/icone_frente.svg` é o desenho do ícone do app.

## Aviso legal

Este é um projeto independente e não possui afiliação, patrocínio ou endosso da Samsung ou da Google. **One UI** é marca
da Samsung Electronics e **Android** é marca da Google LLC. Esses nomes aparecem só para descrever o funcionamento e o
estilo; o ícone do app e os ícones da interface são desenho próprio.

## Licença

Copyright (C) 2026 Yago Roberto Reis Costa. Apache License 2.0 ([`LICENSE`](LICENSE) e [`NOTICE`](NOTICE)). Até a versão 1.3.0, o app saiu sob a GPL-3.0 ou posterior, e essas versões continuam sob ela. Avisos de terceiros em
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
