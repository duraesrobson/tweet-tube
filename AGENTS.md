# tweet-tube

App Android (somente Android) para baixar vídeos de tweets (X). Kotlin + Jetpack Compose, sem Python/ffmpeg: o MP4 progressivo é baixado direto do CDN do X.

## Comandos

| Comando | Descrição |
|---------|-----------|
| `./gradlew test` | Roda os testes unitários (JUnit) |
| `./gradlew assembleDebug` | Gera APK debug |
| `./gradlew assembleRelease` | Gera APK release assinado (se `keystore.properties` existir) |
| `adb install -r app/build/outputs/apk/release/app-release.apk` | Instala no aparelho conectado |

Build local: JDK 17+ (a máquina usa JDK 21 em `~/.local/share/jdk-21.0.13+9`, passe via `JAVA_HOME`), Android SDK 36 (`ANDROID_HOME=~/Android/Sdk` ou `local.properties`).

## Estrutura

```
app/src/main/java/com/tweetube/app/
  TweetTubeApp.kt                 # Application: init do DownloadState + ImageLoader (Coil/OkHttp)
  MainActivity.kt                 # Compose + ACTION_SEND (onCreate/onNewIntent)
  share/ShareIntake.kt            # extrai o link do EXTRA_TEXT compartilhado
  data/TweetLinkParser.kt         # parse/normaliza links X (x.com, twitter, fxtwitter, vxtwitter, t.co)
  data/TweetResolver.kt           # fxtwitter (primário) -> vxtwitter (fallback), erros amigáveis
  data/TweetJsonParser.kt         # parse do JSON das APIs + TweetApiException
  data/TweetModels.kt             # TweetMedia, TweetVideo.qualityOptions(), VideoQuality
  data/FileNames.kt               # nome do arquivo sanitizado
  data/HistoryStore.kt            # histórico em JSON (filesDir/history.json)
  download/DownloadService.kt     # foreground service dataSync, fila (até 2), OkHttp, cancelamento
  download/DownloadState.kt       # StateFlow de itens ativos + histórico (object)
  download/DownloadNotifier.kt    # canais: progresso (low) e concluídos (default)
  download/MediaStoreSaver.kt     # cacheDir/<id>.part -> Download/tweet-tube (MediaStore)
  download/FileActions.kt         # abrir, compartilhar, abrir pasta Downloads
  ui/TweetTubeViewModel.kt        # estados do link/prévia/fila/histórico
  ui/HomeScreen.kt, ui/Components.kt, ui/theme/Theme.kt
app/src/test/java/...             # JUnit: parser de links, JSON, qualidades, nomes
assets/                           # icon.svg, icon-round.svg, logo-mark.svg, banner.svg (fontes dos PNGs)
```

## Comportamentos e pegadinhas

- **Share**: `MainActivity` é `singleTask`; `ACTION_SEND` (`text/plain`) chega em `onCreate` (app fechado) ou `onNewIntent` (aberto). O label do filtro é "Baixar vídeo (tweet-tube)". O Android não filtra share por conteúdo, então o app aparece para qualquer texto; links não-X mostram erro amigável.
- **Link**: `TweetLinkParser.findShareableLink` prefere o primeiro link de tweet/t.co dentro do texto compartilhado; `parse` normaliza para `https://x.com/<user|i>/status/<id>`. `t.co` é resolvido seguindo redirect no `TweetResolver`.
- **Resolução**: `api.fxtwitter.com/status/<id>` devolve MP4s progressivos em `tweet.media.videos[].formats` (ignorar `m3u8`); fallback `api.vxtwitter.com/<user|i>/status/<id>`. Sem login/cookies: contas protegidas, conteúdo sensível e tweets removidos não resolvem.
- **Qualidade**: `TweetVideo.qualityOptions()` filtra só MP4, ordena por bitrate, deduplica mesma resolução e usa a resolução da URL (`/vid/avc1/720x1280/`) quando o formato não informa.
- **Download**: `DownloadService` em primeiro plano (`dataSync`, API 34+ exige o tipo) com fila de até 2; grava em `cacheDir/downloads/<id>.part` e publica via `MediaStoreSaver`. Cancelar chama `call.cancel()` + `job.cancel()`; o cancelamento é detectado por `call.isCanceled()` ou coroutine inativa para não marcar FALHOU por engano.
- **Destino**: `Download/tweet-tube`. API 29+ usa `MediaStore.Downloads` com `RELATIVE_PATH` + `IS_PENDING`. API 24–28 grava em pasta pública (precisa de `WRITE_EXTERNAL_STORAGE`) e devolve URI do `FileProvider`; a remoção nesse caso apaga o `File` pelo `savedPath`.
- **Histórico**: só itens encerrados (DONE/FAILED/CANCELED) vão para `filesDir/history.json`, gravado em thread única; ativos ficam só em memória (o serviço em primeiro plano mantém o processo vivo).
- **Permissões**: `POST_NOTIFICATIONS` (API 33+) é opcional; `WRITE_EXTERNAL_STORAGE` (até API 28) é obrigatória para salvar, e a UI só enfileira depois da resposta.
- **UI**: tema Retro-Futurism (design.md): fundo `#1A1A2E`, texto `#E8ECFF`, neon só em acento/foco/progresso; JetBrains Mono embarcada; scanlines `alpha 0.05`; glitch/brilho só no logo; ícones vetoriais (Lucide, sem emoji na UI); skeletons em vez de spinner; `enableEdgeToEdge` + `WindowInsets.safeDrawing` (targetSdk 36).
- **Assinatura**: `keystore/release.keystore` + `keystore.properties` (ambos ignorados no git; alias `tweetube`).
- **Dependências**: Compose BOM 2025.09.01, Activity Compose 1.11.0, Lifecycle 2.9.4, OkHttp 5.1.0, Coil 3.3.0 (com `OkHttpNetworkFetcherFactory` registrado no `TweetTubeApp`), AGP 8.13, Kotlin 2.2.20, Gradle 8.14.3.
