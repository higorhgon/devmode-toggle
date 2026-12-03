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
  `WRITE_SECURE_SETTINGS`. Não tem diálogo de runtime: é concedida via `adb shell pm grant ...` ou pelo
  **Shizuku** (a `MainActivity` pede permissão ao Shizuku e roda `pm grant` com o privilégio de shell dele,
  via `Shizuku.newProcess` por reflexão; regra de keep em `app/proguard-rules.pro`). O tile sem permissão
  abre a `MainActivity` com `EXTRA_AUTO`, que já dispara o pedido ao Shizuku.
- Desligar: zera `adb_wifi_enabled`, `adb_enabled` e `development_settings_enabled`.
- Ligar: liga o modo dev e aplica as opções marcadas na tela (`AutoOptions`, em SharedPreferences "opcoes"):
  depuração USB (padrão), depuração por Wi-Fi e "Desativar restrição de processos secundários".
- Processos secundários (phantom process killer): é a feature flag `settings_enable_monitor_phantom_procs`.
  A tela de Developer options grava em `persist.sys.fflag.override.*` (só shell), mas o `FeatureFlagUtils`
  lê `Settings.Global` primeiro, então gravar `"false"` lá funciona. Testado no Android 17 do usuário:
  o switch nas Opções do desenvolvedor reflete o valor. O app não reverte essa opção ao desligar.
- Escrever direto nas chaves não reseta as outras opções de desenvolvedor (diferente do botão da tela de Configurações).
- `adb_wifi_enabled` é chave oculta: leitura/escrita pode falhar em algumas versões; o código ignora essa falha.

## Estrutura

- `app/src/main/java/io/github/higorhgon/devmodetoggle/`
  - `DevModeToggle.kt`: a lógica (pura, testável)
  - `SettingsStore.kt`: interface + Settings.Global, `AutoOptions` e o store das opções
  - `DevModeTileService.kt`: o tile
  - `MainActivity.kt`: tela de permissão (Shizuku/ADB) e das opções
  - `ShizukuPermission.kt`: estado do Shizuku e o `pm grant`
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

- Primeiro release (`v0.1.0`); secrets de assinatura já cadastrados.
