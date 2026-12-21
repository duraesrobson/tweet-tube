<p align="center">
  <img src="assets/banner.svg" alt="tweet-tube — baixe vídeos do X no Android" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.2">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202025.09-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 7.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-00FFFF?style=flat-square" alt="Licença MIT"></a>
</p>

**tweet-tube** é um app Android para baixar vídeos de tweets (X). Compartilhe o tweet pelo menu **Compartilhar** do X, escolha o **tweet-tube**, e o app abre com o link já colado, mostra a prévia e salva o MP4 em `Download/tweet-tube`. Sem login, sem Python, sem ffmpeg: o vídeo é baixado direto do CDN do X.

---

## O que ele faz

| | |
|---|---|
| 📤 **Compartilhar do X** | Aparece no menu Compartilhar como "Baixar vídeo (tweet-tube)"; o link chega no campo já preenchido |
| 🔗 **Colar e buscar** | Aceita `x.com`, `twitter.com`, `mobile.twitter.com`, `fxtwitter`, `vxtwitter` e `t.co`; também funciona colando o link na mão |
| 🔎 **Prévia do tweet** | Mostra autor, texto, thumbnail, duração e resolução antes de baixar |
| 🎚️ **Qualidades reais** | Lista os MP4s que o tweet realmente oferece (Melhor, 720p, 480p…) a partir do bitrate, sem HLS |
| 🎬 **Vídeos e GIFs** | Um tweet com vários clipes mostra cada um; dá para baixar um por um ou todos de uma vez |
| 📥 **Segundo plano** | Foreground service baixa com a tela apagada, com progresso e ação **Cancelar** na notificação |
| 🧵 **Fila** | Até dois downloads simultâneos; o resto espera na fila |
| 📂 **Destino fixo** | Salva em `Download/tweet-tube` via MediaStore (Android 10+) ou pasta pública (Android 7–9) |
| 🕘 **Histórico** | Itens concluídos, falhos e cancelados sobrevivem a fechar o app, com **Abrir**, **Compartilhar**, **Remover** e **Tentar de novo** |
| 🔁 **Resolvedor com fallback** | Tenta o `fxtwitter` e, se falhar, o `vxtwitter`; erros viram mensagens em português |
| 🌆 **Interface retrô-futurista** | Neon 80s, CRT, monospace e tema escuro, com JetBrains Mono embarcada |

---

## Como funciona

```
X (Compartilhar)
      │  ACTION_SEND (text/plain)
      ▼
MainActivity ──► ShareIntake ──► TweetLinkParser
      │                               │  x.com/<user>/status/<id>
      │                               ▼
      │                        TweetResolver
      │                     fxtwitter ──► vxtwitter
      │                               │  MP4s progressivos + metadados
      ▼                               ▼
  HomeScreen (Compose) ◄──── prévia, qualidades, histórico
      │  Baixar
      ▼
DownloadService (foreground, dataSync) ──OkHttp──► video.twimg.com
      │  cacheDir/<id>.part
      ▼
MediaStoreSaver ──► Download/tweet-tube ──► histórico (history.json)
```

### Resolução do tweet

O X não entrega vídeos para clientes sem login, então o app usa a API pública do [FxTwitter](https://github.com/FxEmbed/FxEmbed) (`api.fxtwitter.com/status/<id>`), que devolve os MP4s progressivos com áudio em várias resoluções — não precisa de ffmpeg nem de merge. Se ela falhar, o [vxTwitter](https://api.vxtwitter.com) entra como fallback. Toda a lógica de resolução fica isolada em `TweetResolver` + `TweetJsonParser`, então trocar de fonte no futuro não mexe no download nem na UI.

---

## Instalação

### APK pronto

Baixe o APK mais recente na página de [**Releases**](https://github.com/duraesrobson/tweet-tube/releases/latest) e instale no celular (é preciso permitir "instalar apps desconhecidos" para o app de onde o APK foi aberto). Android 7.0 (API 24) ou superior.

### Compilando do zero

Requisitos: JDK 17+ (recomendado JDK 21) e Android SDK com `platforms;android-36` e `build-tools;36.0.0`.

```bash
git clone https://github.com/duraesrobson/tweet-tube.git
cd tweet-tube

# aponte o SDK se não estiver em ~/Android/Sdk
echo "sdk.dir=$HOME/Android/Sdk" > local.properties

# 1. testes unitários
./gradlew test

# 2. APK release assinado
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk

# 3. instalar com o celular no USB (depuração ativada)
adb install -r app/build/outputs/apk/release/app-release.apk
```

Assinatura: crie `keystore/release.keystore` + `keystore.properties` na raiz (ambos fora do git):

```properties
storeFile=keystore/release.keystore
storePassword=SUA_SENHA
keyAlias=tweetube
keyPassword=SUA_SENHA
```

```bash
keytool -genkeypair -v -keystore keystore/release.keystore \
  -alias tweetube -keyalg RSA -keysize 2048 -validity 10000
```

Sem o `keystore.properties`, o Gradle gera um APK release **sem assinatura** (`app-release-unsigned.apk`).

---

## Design

A interface segue o template **Retro-Futurism** (80s sci-fi, neon, CRT): fundo `#1A1A2E`, superfícies roxas escuras, texto `#E8ECFF` e neon (`#0080FF`, `#00FFFF`, `#FF006E`, `#5D34D0`, `#FFD700`) só em acento, foco, progresso e detalhes. JetBrains Mono embarcada em todos os textos, scanlines com opacidade de 5%, brilho animado apenas no logo, skeletons no carregamento, botões de canto 8dp e ícones vetoriais (sem emojis na UI). O logo é uma TV de tubo retrô com play neon; os vetores-fonte estão em `assets/` e os ícones adaptativos em `res/drawable/ic_launcher_*`.

---

## Estrutura

```
app/src/main/java/com/tweetube/app/
  TweetTubeApp.kt                 # Application (histórico + ImageLoader)
  MainActivity.kt                 # Compose + recepção do ACTION_SEND
  share/ShareIntake.kt            # lê o link do texto compartilhado
  data/
    TweetLinkParser.kt            # parse/normalização de links
    TweetResolver.kt              # fxtwitter → vxtwitter + mensagens de erro
    TweetJsonParser.kt            # parsing das respostas JSON
    TweetModels.kt                # modelos + qualidades disponíveis
    FileNames.kt                  # nome de arquivo sanitizado
    HistoryStore.kt               # histórico em JSON
  download/
    DownloadService.kt            # foreground service + fila
    DownloadState.kt              # estado observável (StateFlow)
    DownloadNotifier.kt           # notificações de progresso e conclusão
    MediaStoreSaver.kt            # cacheDir → Download/tweet-tube
    FileActions.kt                # abrir, compartilhar, pasta Downloads
  ui/
    TweetTubeViewModel.kt         # estado da tela e ações
    HomeScreen.kt                 # tela principal
    Components.kt                 # componentes e tema visual
    theme/Theme.kt                # cores e tipografia
app/src/test/java/...             # testes unitários (JUnit)
assets/                           # banner.svg, icon.svg, icon-round.svg, logo-mark.svg
```

---

## Testes

```bash
./gradlew test
```

Cobrem o parser de links (x.com, twitter, mobile, fxtwitter, vxtwitter, t.co, links inválidos, texto compartilhado com vários links), o parsing das respostas do fxtwitter/vxtwitter (vídeo único, múltiplos, GIF, foto, erro, HTML), a escolha de qualidades (m3u8 ignorado, ordenação por bitrate, deduplicação, resolução pela URL, fallback) e a geração de nomes de arquivo.

---

## Limitações conhecidas

- **Sem login/cookies**: tweets de contas protegidas, suspensas, removidos ou com conteúdo sensível não são resolvidos; o app explica o motivo.
- **Só vídeo e GIF**: fotos de tweets não são baixadas.
- **Depende de API pública de terceiros**: `fxtwitter` (primário) e `vxtwitter` (fallback). Se ambas mudarem ou saírem do ar, o app mostra erro amigável até o resolvedor ser atualizado.
- **Aparece no Compartilhar para qualquer texto**: o Android não filtra `ACTION_SEND` por conteúdo; se o compartilhamento não tiver link do X, o app avisa que o link não é de um tweet.
- **Não vira o app padrão para links do X**: o app não registra `ACTION_VIEW` em `x.com`.
- **Sem download retomável**: se a conexão cair no meio, o item falha e pode ser baixado de novo pelo histórico.

---

## Privacidade

O app não pede login, não usa cookies, não tem telemetria nem analytics e não envia dados para servidores próprios. As únicas conexões são: a API pública de resolução do tweet (`api.fxtwitter.com` / `api.vxtwitter.com`), o CDN do X (`video.twimg.com`, `pbs.twimg.com`) e, se você usar **Compartilhar**, o app escolhido por você.

---

## Aviso legal

Baixe apenas conteúdo que você tem direito de acessar e respeite os direitos autorais e os termos das plataformas envolvidas. Este projeto não é afiliado, patrocinado ou endossado pelo X Corp. "X" e "Twitter" são marcas de seus respectivos donos.

---

## Licença e créditos

Código sob [MIT](LICENSE).

- Resolução de tweets: [FxTwitter / FxEmbed](https://github.com/FxEmbed/FxEmbed) e [vxTwitter](https://api.vxtwitter.com)
- Ícones vetoriais: [Lucide](https://lucide.dev) (ISC)
- Fonte: [JetBrains Mono](https://www.jetbrains.com/lp/mono/) (SIL Open Font License 1.1 — texto em `LICENSES/JetBrainsMono-OFL.txt`)
- Bibliotecas: Jetpack Compose, OkHttp, Coil, kotlinx.coroutines

<p align="center"><sub>Feito para uso pessoal — compartilhe o tweet, o resto é com o tweet-tube.</sub></p>
