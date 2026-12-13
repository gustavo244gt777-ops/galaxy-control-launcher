# Galaxy Control Launcher

Launcher Android em pt-BR para aparelhos Galaxy (começando pelo Galaxy S20 FE
SM-G781B), feito para o caso em que o **KernelSU oficial não é suportado**:
ele diagnostica a rota de root realista e oferece **controle sem root** via
Acessibilidade.

- Package: `com.gustavo.galaxycontrol`
- Versão: 1.0 (versionCode 1)
- minSdk 26 (Android 8.0) / targetSdk 34 (Android 14)
- Java puro, UI programática, **sem dependências externas** além do Android SDK
- **Sem permissão de internet**, sem coleta e sem envio de dados

## O que ele NÃO faz (honestidade técnica)

- **Não faz root.**
- **Não desbloqueia bootloader.**
- **Não bypassa Knox nem Verified Boot.**
- **Não contém exploit.**
- Nenhum launcher/app comum contorna bootloader bloqueado sem exploit — quem
  promete "root por app" em Galaxy atual está mentindo ou é malware.

## O que ele faz

1. **Status do aparelho**: fabricante, modelo/device, Android/API, kernel
   (`os.version`), fingerprint e bateria (nível + carregando/descarregando).
2. **Verificador root/compatibilidade (somente leitura)**:
   - Lê via `getprop`: `ro.boot.flash.locked`,
     `ro.boot.vbmeta.device_state`, `ro.boot.warranty_bit` (Knox 0x0/0x1),
     `ro.boot.verifiedbootstate`, `sys.oem_unlock_allowed`,
     `ro.oem_unlock_supported`.
   - Detecta binários `su` em caminhos conhecidos e os pacotes Magisk
     (`com.topjohnwu.magisk`), KernelSU (`me.weishu.kernelsu`), APatch
     (`me.bmax.apatch`) e Shizuku (`moe.shizuku.privileged.api`).
     Presença de gerenciador **não** prova root ativo.
   - Botão **"Testar su"**: só ao toque executa `su -c id` com timeout de 8s
     e mostra o resultado (`uid=0` = root ativo; falha/timeout = sem root
     confirmado). Nada é modificado.
   - **Lógica de rota**:
     - Kernel pré-GKI/non-GKI (ex.: 4.19 do S20 FE): KernelSU oficial **não**
       suportado (o oficial é para GKI 5.10+). Rotas reais, **se** o
       bootloader for desbloqueável: Magisk via firmware AP patcheado, ou
       kernel custom compilado para o modelo com KernelSU integrado.
     - Kernel GKI 5.10+: KernelSU oficial possível **se** o kernel for GKI
       compatível **e** o bootloader for desbloqueável (versão sozinha não
       garante GKI).
     - Sem desbloqueio OEM (opção ausente/cinza, modelo de operadora
       travado): **sem root por método normal** — use o controle sem root.
3. **Controle sem root via AccessibilityService próprio**:
   - Botão para abrir as configurações de Acessibilidade e status do serviço.
   - Botões de teste: **Voltar, Home, Recentes** (ações globais) e
     **toque no centro / swipe para cima** (gestos via `dispatchGesture`,
     com atraso de 2s para você trocar para o app alvo antes do gesto).
   - O serviço **não lê o conteúdo da tela**
     (`canRetrieveWindowContent="false"`), não coleta e não envia nada.
4. **Launcher**: grade de apps instalados lançáveis (query `MAIN/LAUNCHER`,
   com `<queries>` no manifest), busca por nome/pacote, toque abre o app.
   A `MainActivity` declara categoria `HOME`, então pode ser o launcher
   padrão (botão "Definir como launcher padrão" no app).

## Como instalar

1. Copie `galaxy-control-launcher.apk` para o celular.
2. Toque no arquivo e permita "instalar apps desconhecidos" para o app que
   abriu o APK (Arquivos/Chrome), se o Android pedir.
3. Instale e abra o **Galaxy Control Launcher**. O diagnóstico já roda na
   tela inicial. Em aparelho stock/bloqueado, "Testar su" falhar é o
   resultado **esperado e correto**.

O APK é assinado com chave **debug** (instalável por sideload, não é build
de loja). Se você recompilar o código, uma nova chave debug será gerada e o
Android pode exigir desinstalar a versão anterior antes de instalar a nova
(assinatura diferente).

## Ativar o controle sem root (Acessibilidade)

1. No app, toque em **"Abrir configurações de Acessibilidade"**.
2. Vá em **Apps instalados** (ou "Serviços instalados") >
   **Galaxy Control — controle sem root** > ativar > permitir.
3. Volte ao app: o status deve mudar para **ATIVO**.

### "Configurações restritas" (Android 13+, sideload)

Se ao ativar aparecer **"Configuração restrita / Por segurança, esta
configuração está indisponível no momento"**, é a proteção do Android para
apps instalados fora da loja:

1. **Configurações > Apps > Galaxy Control Launcher**.
2. Toque no menu **⋮ (três pontos)** no canto superior.
3. **"Permitir configurações restritas"** e confirme com PIN/biometria.
4. Volte em Acessibilidade e ative o serviço.

Isso é comportamento normal do Android, não erro do app.

## Riscos de root em Samsung (fora deste app — leia antes de qualquer rota)

- Desbloquear o bootloader **apaga todos os dados** do aparelho.
- Em Samsung, desbloquear marca **Knox 0x1 de forma permanente e
  irreversível**: Samsung Pay/Wallet, Pasta Segura e afins podem parar de
  funcionar **para sempre**, mesmo voltando ao firmware stock.
- Pode afetar garantia, apps de banco e Play Integrity.
- Firmware/kernel errado (modelo ou binário diferente) = bootloop/brick.
  Só use arquivos exatos do seu modelo e do binário atual.
- Este app **não executa** nenhuma dessas etapas; ele só mostra em que
  situação o aparelho está e qual rota existe.

## O que foi testado — e o que não foi

Testado nesta build (2026-12-13, VM Linux x86_64):

- Download de fontes oficiais: Temurin JDK 17.0.21.1+2 (Adoptium) e Android
  command-line tools + platform android-34 + build-tools 34.0.0 (Google).
  Obs.: o `sdkmanager` falhou no proxy da VM; platform/build-tools foram
  baixados como ZIPs oficiais direto de `dl.google.com/android/repository/`.
- Compilação completa sem Gradle: `aapt2 compile/link` + `javac` (Java 8) +
  `d8` (min-api 26) + `zipalign` + `apksigner sign` (chave debug RSA 2048).
- `apksigner verify --verbose`: **Verifies** (v2 e v3: true; 1 assinante,
  `CN=Android Debug`). Certificado SHA-256:
  `a152564232d68f3a2a089fd4d6ccae3ff4b3e78ac7c9e4568420c9a28e3ab8d9`.
- `aapt dump badging`: package `com.gustavo.galaxycontrol`, versionCode 1,
  versionName 1.0, sdkVersion 26, targetSdkVersion 34,
  label "Galaxy Control Launcher", componentes `launcher` e `accessibility`.
- `aapt dump permissions`: **nenhuma permissão** (sem internet).
- `aapt dump xmltree` do manifest: categorias `HOME`/`LAUNCHER`, serviço de
  acessibilidade com `BIND_ACCESSIBILITY_SERVICE` e `<queries>` dos quatro
  pacotes (Magisk/KernelSU/APatch/Shizuku).
- APK final: **29.353 bytes**, SHA-256
  `561a21eec9aa1ce4ab67d80ef076acc35b42c3a278b2e76211fb0f671642b6f4`.

**NÃO testado**: instalação e uso no aparelho físico (S20 FE). Nenhuma
afirmação de funcionamento em hardware real foi feita — o primeiro teste é
instalar o APK e conferir diagnóstico, acessibilidade e gestos no aparelho.

## Recompilar a partir do código-fonte

Requer JDK 17 e Android SDK com `platforms;android-34` e
`build-tools;34.0.0`:

```sh
export JAVA_HOME=/caminho/do/jdk-17
export ANDROID_HOME=/caminho/do/android-sdk
./build.sh            # gera build/galaxy-control-launcher.apk
```

Estrutura:

```
app/src/main/AndroidManifest.xml
app/src/main/java/com/gustavo/galaxycontrol/MainActivity.java
app/src/main/java/com/gustavo/galaxycontrol/RootChecker.java
app/src/main/java/com/gustavo/galaxycontrol/ControlAccessibilityService.java
app/src/main/res/xml/accessibility_service_config.xml
app/src/main/res/values/{strings,colors}.xml
app/src/main/res/drawable/ic_launcher_foreground.xml
app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
build.sh
README.md
```
