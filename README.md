# Urnapad — projeto Android (Capacitor)

Empacota o app web de [`lista-eleitoral`](https://github.com/ramosbiro/urnapad) como aplicativo Android.

- **Pacote:** `br.com.ramos.urnapad` · **Capacitor 8** · `minSdk 24` · `targetSdk 36`
- **Plugins nativos próprios** (`android/app/src/main/java/br/com/ramos/lista/`):
  - `PrintPlugin` — abre o gerenciador de impressão do Android (A4, margens ~10 mm)
  - `AppInfoPlugin` — informações do app e atualização interna por APK
- **Canais de build** (`productFlavors`): `sideload` (APK, com `REQUEST_INSTALL_PACKAGES`) e `play` (AAB, sem essa permissão)
- **Assinatura de release:** lida de `~/.colinha-keystore/key.properties` (fora do repositório; `*.jks` e `key.properties` estão no `.gitignore`)

## Uso
Normalmente via `build.sh` do repositório `lista-eleitoral`. Manualmente:

```bash
npm install
npx cap sync android
cd android && ./gradlew clean assembleSideloadRelease   # APK
cd android && ./gradlew clean bundlePlayRelease         # AAB
```

O conteúdo web vem de `www/index.html` (copiado do repositório `lista-eleitoral`).

`node gerar_icones.js` gera os ícones e a abertura (usa o `sharp`).
