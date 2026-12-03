# Modo dev (DevModeToggle)

Um botão nas Configurações rápidas do Android que liga/desliga o **modo desenvolvedor**
e a **depuração USB/Wi-Fi** com um toque.

Feito para apps que se recusam a abrir com o modo desenvolvedor ligado (ex.: gov.br):
desliga, usa o app, religa. As demais opções de desenvolvedor não são mexidas.

Na tela do app você escolhe o que ligar junto com o modo desenvolvedor:

- Depuração USB (padrão)
- Depuração por Wi-Fi
- Desativar restrição de processos secundários (o "phantom process killer" do Android 12+)

Sem rede e sem permissões além de `WRITE_SECURE_SETTINGS`.

## Instalar

1. Instale o APK (Releases deste repositório, ou pelo [Obtainium](https://github.com/ImranR98/Obtainium)
   apontando para a URL do repositório).
2. Conceda a permissão `WRITE_SECURE_SETTINGS` (uma vez só), de um dos jeitos:
   - **Pelo [Shizuku](https://shizuku.rikka.app/)**, no próprio celular: com o Shizuku rodando,
     abra o app (ou toque no botão) e aceite o pedido do Shizuku. Depois disso o Shizuku não é mais necessário.
   - **Pelo computador**, com o celular conectado por ADB:
     ```bash
     adb shell pm grant io.github.higorhgon.devmodetoggle android.permission.WRITE_SECURE_SETTINGS
     ```
3. Edite as Configurações rápidas e arraste o botão **Modo dev** para a barra.

Sem a permissão, o botão mostra "Sem permissão" e, ao tocar, abre a tela que pede a permissão.

## Compilar localmente

Requisitos: JDK 21 e Android SDK (o AGP baixa a plataforma e o build-tools sozinho).

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew test assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Releases

Os workflows em `.github/workflows/` seguem o mesmo modelo do repositório Tuner:

- **Build APK**: em todo push/PR roda os testes, gera o APK debug (artefato) e um release sem assinatura.
- **Release**: em tag `v*` (ou manualmente) gera o APK assinado e publica um GitHub Release,
  que é o que o Obtainium lê.

Secrets necessários no repositório: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Use sempre a mesma keystore, senão o Android recusa a atualização.

```bash
git tag v0.1.0 && git push origin v0.1.0
```
