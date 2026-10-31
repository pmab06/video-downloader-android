# Video Downloader para Android

Versão Android do [Video Downloader](https://github.com/pmab06/video-downloader) de Windows: baixa vídeos do YouTube, Twitter/X e Instagram em MP4 ou MP3, usando o [yt-dlp](https://github.com/yt-dlp/yt-dlp) com Python e ffmpeg embutidos (via [youtubedl-android](https://github.com/JunkFood02/youtubedl-android)). Interface em Jetpack Compose, com tema claro e escuro.

## Recursos

- **MP4 ou MP3:** escolha da qualidade do vídeo (melhor, 1080p, 720p, 480p) ou conversão para MP3 a 192 kbps.
- **Colagem automática:** ao abrir o app, um link de vídeo copiado aparece sozinho no campo. O download só começa quando você toca em MP4 ou MP3.
- **Pastas por formato:** vídeos em `Movies/Video Downloader` e áudios em `Music/Video Downloader` por padrão. Dá para trocar a pasta raiz (Movies, Download, DCIM / Music, Download) e o nome da subpasta.
- **Sem abrir o app:**
  - **Compartilhar:** no YouTube, Instagram ou X, toque em Compartilhar → *Baixar vídeo*.
  - **Atalho na notificação:** uma notificação fixa com os botões *Baixar MP4* e *Baixar MP3*. Copie o link, puxe a barra e toque.
  - **Bloco nas configurações rápidas:** *Baixar link*, que abre uma folha com o link copiado.
- **Downloads em segundo plano** com progresso e botão de cancelar na notificação, em fila, um por vez.
- **yt-dlp sempre atualizado:** o que vem embutido na biblioteca envelhece rápido e o YouTube responde com 403. Antes de baixar, o app troca pela versão mais recente (no máximo uma vez por dia) e, se o YouTube recusar, atualiza e tenta mais uma vez. Também há o botão "Atualizar yt-dlp" nas configurações.
- **Login no Instagram:** muitos reels pedem login. Em Configurações → Contas, você entra na sua conta pela própria página do Instagram; o app guarda só os cookies da sessão (em `cookies.txt`, na pasta privada dele) e os passa ao yt-dlp.

### Sobre o "segundo plano"

Desde o Android 10, só o app que está na tela (ou o teclado) pode ler a área de transferência. Um serviço vigiando cópias em segundo plano, como no Windows, não recebe nada. Por isso o app troca o monitor por pontos de entrada que leem o link na hora certa: ao abrir o app, ao tocar no atalho da notificação ou no bloco, e pelo Compartilhar.

O resultado é que, sem downloads, **nenhum processo fica rodando**. A notificação fixa e o bloco não consomem bateria nem memória. O serviço de download só existe enquanto há algo baixando e se encerra quando a fila esvazia.

## Instalar

Na página de [Releases](https://github.com/pmab06/video-downloader-android/releases), baixe da release mais recente:

- **`VideoDownloader-arm64-v8a.apk`:** quase todos os celulares dos últimos anos.
- **`VideoDownloader-armeabi-v7a.apk`:** celulares de 32 bits mais antigos.
- **`VideoDownloader-universal.apk`:** funciona em qualquer um, mas é cerca de 3 vezes maior.

É preciso permitir a instalação de apps de fontes desconhecidas. Requer Android 10 ou mais recente.

## Compilar

A action `.github/workflows/build.yml` compila os APKs e publica uma release `build-N` a cada push na `main`.

Para que cada APK novo instale por cima do anterior, ele precisa ser assinado sempre com a mesma chave. Gere uma uma vez:

```bash
keytool -genkeypair -v -keystore release.jks -alias videodownloader -keyalg RSA -keysize 2048 -validity 10000
```

E cadastre em **Settings → Secrets and variables → Actions**:

| Secret | Valor |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | o conteúdo de `base64 -w0 release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | a senha do keystore |
| `ANDROID_KEY_ALIAS` | `videodownloader` |
| `ANDROID_KEY_PASSWORD` | a senha da chave |

Sem esses secrets, o APK sai assinado com uma chave de debug que muda a cada build.

Localmente, com JDK 17 e o Android SDK (`ANDROID_HOME`):

```bash
./gradlew assembleDebug
```

Os APKs ficam em `app/build/outputs/apk/debug/`.

## Aviso

Use apenas para baixar conteúdo que você tem direito de baixar, respeitando os termos de uso de cada plataforma.
