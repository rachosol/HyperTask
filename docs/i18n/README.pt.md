<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="Logo do HyperTask" />

# HyperTask

**Motor visual de automação 100% local `SE → ENTÃO → AO SAIR` criado para Xiaomi HyperOS e Android**

[![Plataforma](https://img.shields.io/badge/Plataforma-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![SDK Mínimo](https://img.shields.io/badge/SDK%20M%C3%ADnimo-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![Licença](https://img.shields.io/badge/Licen%C3%A7a-MIT-00C853?style=flat-square)](#autor-e-licença)
[![Último Release](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md"><strong>Português</strong></a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## Capturas de tela

<div align="center">

| Rotinas e Modelos Rápidos | Estúdio de Blocos (`SE → ENTÃO → AO SAIR`) | Monitor, Sensores e Modo ADB |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask Início - Rotinas e Modelos" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask Estúdio - Editor visual de blocos" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask Monitor - Sensores ao vivo e Modo ADB" /> |

</div>

---

## Principais recursos

- **45 blocos modulares de automação (19 Condições + 26 Ações):** Combine Hora e Dias (incluindo faixas noturnas que cruzam a meia-noite), Cercas GPS, SSID Wi-Fi, Ponto de Acesso, Dados Móveis 4G/5G, Modo Avião, VPN, NFC, dispositivos Bluetooth, Fone com fio, Reprodução de mídia, Bateria, tipo de Carregamento, Tela/Orientação/Brilho, App em primeiro plano (`UsageStats`) e palavras-chave em Notificações com ações de sistema, áudio, tela, mídia, voz TTS e controle de fluxo.
- **Estúdio visual Drag & Drop:** Monte rotinas arrastando blocos de uma paleta compacta e expansível em 2 colunas com busca instantânea e filtros por categoria, lógica **E / OU** e etiquetas coloridas.
- **Ações inversas e de saída automáticas (`AO SAIR`):** Ative **Reverter ao finalizar** para desfazer automaticamente alterações reversíveis (Hotspot, Wi-Fi, Bluetooth, Som, Volume, Brilho, Modo Escuro, Não Perturbe, Rotação) assim que as condições deixarem de ser atendidas, ou encadeie ações de saída personalizadas — com simulação ao vivo de **Testar entrada** e **Simular saída**.
- **Integração nativa com HyperOS, Modo ADB opcional e Acessibilidade autorreparável:** Funciona imediatamente no Modo Padrão usando painéis rápidos do sistema como alternativa segura. Libere alternâncias silenciosas em segundo plano — incluindo um Serviço de Acessibilidade nativo autônomo para o Ponto de Acesso (entrada e reversão `AO SAIR`) sem dependências externas, autorreparação `AccessibilityWatchdog` após atualizar o APK e cartão de status/reinício no **Monitor** — usando os scripts para Windows/macOS em [`adb-unlocker/`](../../adb-unlocker/).
- **10 idiomas e Idioma por Aplicativo (Android 13+):** Localização completa em português, inglês, espanhol, francês, alemão, italiano, chinês simplificado, japonês, coreano e russo, com plurais gramaticais e recarga instantânea ao alterar o idioma.
- **100% local, privado e portátil:** Sem contas, sem nuvem e sem telemetria. Exporte e importe todas as suas rotinas em JSON portátil diretamente na aba **Monitor**.

---

## Permissões e Privacidade

**Todo o processamento ocorre 100% localmente no seu dispositivo.** O HyperTask não contém SDKs de rastreamento, não envia dados de análise e nunca se conecta a servidores externos. Permissões sensíveis são solicitadas apenas sob demanda quando você adiciona um bloco que precisa delas.

| Permissão | Finalidade | É opcional? |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | Mantém o motor local 24/7 ativo com notificação persistente em segundo plano e o restaura após reiniciar o aparelho. | Opcional (apenas se o Motor 24/7 estiver ativado) |
| `POST_NOTIFICATIONS` | Exibe o status persistente do motor e alertas personalizados gerados pelas suas rotinas. | Opcional |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Avalia cercas geográficas GPS e lê o SSID da rede Wi-Fi conectada, inclusive com a tela desligada (requisito do Android). | Opcional |
| `BLUETOOTH_CONNECT` | Lista dispositivos Bluetooth pareados e detecta eventos de conexão/desconexão. | Opcional |
| `READ_PHONE_STATE` | Detecta se a rede celular ativa é 4G/LTE ou 5G NR. | Opcional |
| `ACCESS_NOTIFICATION_POLICY` | Permite alternar o modo Não Perturbe e o Silêncio total. | Opcional |
| `WRITE_SETTINGS` | Ajusta o brilho da tela, o tempo de espera e o bloqueio de rotação. | Opcional |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Aciona rotinas ao receber notificações de apps específicos ou com palavras-chave. | Opcional |
| `PACKAGE_USAGE_STATS` | Detecta abertura e fechamento de aplicativos sem exigir Acessibilidade para rastreamento de apps. | Opcional |
| `WRITE_SECURE_SETTINGS` e `DUMP` *(ADB)* | Libera alternâncias silenciosas em segundo plano (Modo Avião, Dados Móveis, GPS, Hotspot, Modo Escuro, Modo Leitura) e ativa o auxiliar nativo de Hotspot. | Opcional (Modo Avançado ADB) |
| `BIND_ACCESSIBILITY_SERVICE` | Usado exclusivamente para automatizar interruptores protegidos do HyperOS, como o Ponto de Acesso Wi-Fi. | Opcional |

> **Segurança da Depuração USB e Aviso de responsabilidade:** Ao ativar o **Modo Avançado ADB** opcional, assim que o selo verde **Modo ADB Ativo** aparecer na aba **Monitor**, você pode desativar a **Depuração USB** no telefone com segurança; as permissões permanecem ativas mesmo após reinicializações ou atualizações do app. O HyperTask e os scripts em `adb-unlocker/` são fornecidos **«no estado em que se encontram» (*as-is*)**, sem garantias; o Modo Avançado ADB e as automações do sistema são ferramentas opcionais de responsabilidade exclusiva do usuário.

---

## Instalação e Requisitos

- **Versão mínima do Android:** Android 7.0 Nougat (**API 24+**)
- **Ambiente recomendado:** **Xiaomi HyperOS 4.0+** / Android 13+ (Idioma por Aplicativo)
- **Download do APK:** Baixe a versão assinada mais recente em [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases).

### Configuração recomendada em segundo plano no HyperOS
1. Pressione e segure o ícone do **HyperTask** → **Informações do app**.
2. Ative **Início automático em segundo plano**.
3. Em **Economia de bateria**, selecione **Sem restrições**.
4. *(Recomendado)* Bloqueie o HyperTask com o cadeado na tela de apps recentes.
5. *(Opcional)* Execute o script autônomo para Windows ou macOS em [`adb-unlocker/`](../../adb-unlocker/) para ativar o modo ADB silencioso e toque em **Verificar** em **Monitor → Modo Avançado (ADB)**.

---

## Arquitetura e Stack Técnico

- **Linguagem e concorrência:** Kotlin 2.4, Kotlin Coroutines e fluxos reativos `StateFlow` / `Flow`.
- **UI e Design System:** 100% Jetpack Compose com Material Design 3, layouts adaptativos (`NavigationBar` / `NavigationRail`), recursos `<plurals>` e atualização imediata via `localeConfig`.
- **Arquitetura:** MVVM limpo (`MainViewModel` + DI manual no `AppContainer`) com motor modular (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **Persistência:** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, migrações explícitas), Jetpack DataStore Preferences e Moshi codegen para backup/restauração JSON.
- **APIs do sistema:** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager` (lanterna), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService` e `AccessibilityService` nativo.

---

## Autor e Licença

Criado e mantido por **Ramiro Choperena** — [github.com/rachosol](https://github.com/rachosol).

Distribuído sob a **Licença MIT**. Consulte os termos de licença do repositório para mais detalhes.
