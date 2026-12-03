# DevModeToggle

## Contexto (de onde veio o projeto)

O usuário é dev e deixa o modo desenvolvedor ligado no Android. Uma vez por mês precisa
abrir o app **gov.br** para aprovar login/assinatura de documento no computador, e o app
se recusa a rodar com o modo desenvolvedor ligado. Desligar pela tela de configurações
é chato e pode resetar opções de desenvolvedor.

Alternativas avaliadas e descartadas:
- **Root/Magisk/LSPosed para esconder:** piora, o gov.br também detecta root e usa Play Integrity.
- **Tasker/MacroDroid** (macro ao abrir/fechar o gov.br): funcionam, mas são proprietários e não estão no F-Droid.
- **Easer** (open source, F-Droid): praticamente abandonado.

Toggle automático ao abrir apps selecionados foi considerado: testado com MacroDroid
(gatilho "app aberto" + escrita em Settings.Global) e não funcionou com o gov.br. Ficou de fora;
não reabrir sem nova evidência. Engenharia reversa do Tasker/MacroDroid também descartada:
eles só usam as APIs públicas (Acessibilidade ou UsageStats), e copiar o código violaria a licença.

Decisão: app próprio, mínimo, com um **Quick Settings tile** manual (desliga → abre o gov.br → religa).
Distribuição via GitHub Releases + **Obtainium**.

## Como funciona

- O gov.br (e apps parecidos) checa `Settings.Global.development_settings_enabled` e `adb_enabled`.
- O tile escreve essas chaves direto (mais `adb_wifi_enabled`, Android 11+), o que exige
  `WRITE_SECURE_SETTINGS`, concedida via `adb shell pm grant io.github.higorhgon.devmodetoggle android.permission.WRITE_SECURE_SETTINGS`.
- Ao desligar, salva o estado de `adb_enabled`/`adb_wifi_enabled` em SharedPreferences e restaura ao religar.
- Escrever direto nas chaves não reseta as outras opções de desenvolvedor (diferente do botão da tela de Configurações).
- `adb_wifi_enabled` é chave oculta: leitura/escrita pode falhar em algumas versões; o código ignora essa falha.

## Estrutura

- `app/src/main/java/io/github/higorhgon/devmodetoggle/`
  - `DevModeToggle.kt`: a lógica (pura, testável)
  - `IntStore.kt`: interface + implementações (Settings.Global e SharedPreferences)
  - `DevModeTileService.kt`: o tile
- `app/src/test/...DevModeToggleTest.kt`: testes JUnit da lógica
- `.github/workflows/`: copiados do repositório do usuário `higorhgon/Tuner` (build em todo push; release assinado em tag `v*`)

## Build

- AGP 9.4 (Kotlin embutido, sem plugin kotlin-android), Gradle 9.6, compileSdk/targetSdk 37, minSdk 26.
- Precisa de **JDK 21**. O Java padrão da máquina é o 27, que o Gradle/AGP não suportam:
  `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew test assembleDebug`
  (`mise.local.toml`, fora do git, já define isso para quem usa mise).
- Android SDK em `/opt/android-sdk` (`local.properties`, fora do git).
- `versionCode`/`versionName` vêm de `-PversionCode`/`-PversionName` no CI de release.

## Pendências

- Criar o repositório no GitHub e o primeiro push.
- Gerar a keystore de release e cadastrar os secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
- Testar no aparelho real com o gov.br (confirmar que ele só checa essas chaves).
