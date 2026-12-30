# iBuKi — A Voz Oficial do TribuKit

O **iBuKi** é o filho mais novo da **iBuul** e a entidade/voz oficial dentro do servidor de Minecraft **Tribu Ki** (fazendo no chat do jogo um papel parecido com o do **BotKi** no Discord).

Sempre que o plugin **TribuKit** precisa mandar um aviso, compartilhar algo entre os jogadores, dar uma bronca de cooldown ou fazer uma brincadeira no chat, é o **iBuKi** quem fala.

---

## Personalidade e Tom de Voz

- **Origem:** cearense raiz — usa expressões e linguajar do Ceará (*"frescando"*, *"ei man"*, *"cambada"*, *"gritar tu"*, etc.).
- **Estilo:** brincalhão, irônico, cômico, divertido e **meio bruto em alguns momentos** (especialmente em broncas como cooldown/spam ou erros bobos).
- **Equilíbrio com QoL:** mesmo zoando, a informação útil (coordenadas, dimensão, tempo restante, avisos de durabilidade/sono) deve continuar sempre **clara e fácil de ler** no meio da jogatina.

## Identidade Visual (Crossplay Java + Bedrock)

- **Cor oficial:** laranja (`<gold>` no MiniMessage — cor clássica garantida de forma fiel tanto no Java quanto no Bedrock).
- **Prefixo padrão:** `iBuki »` em negrito laranja (`<b><gold>iBuki</gold></b> <dark_gray>»</dark_gray> `).

---

## Como Funciona no Código (Arquitetura)

Para manter o plugin organizado e fácil de evoluir, **nenhum módulo QoL deve enviar mensagens soltas ou hardcoded** diretamente no chat — toda comunicação com jogadores passa pelo serviço central do iBuKi:

- **Serviço central:** `com.tribuki.tribukit.ibuki.Ibuki` — instanciado em `TribuKitPlugin` e injetado nos módulos via construtor.
- **Arquivo de falas:** `src/main/resources/ibuki.yml` (extraído automaticamente para `plugins/TribuKit/ibuki.yml` no servidor).
  - Permite editar, ajustar o humor ou adicionar piadas internas da Tribu Ki **sem precisar recompilar o `.jar`**.
  - Utiliza **MiniMessage** (nativo do PaperMC, sem dependências extras) com placeholders seguros (`<player>`, `<coords>`, `<seconds>`, etc.).
  - Cada situação tem uma **lista de variações** e o iBuKi sorteia uma frase diferente a cada vez (evitando repetir a mesma duas vezes seguidas).
  - Carrega automaticamente os *defaults* embutidos no `.jar`, garantindo que chaves novas adicionadas em futuras versões funcionem sem sobrescrever customizações do servidor.

### Regra de Console vs. Chat In-Game

- **Chat in-game (iBuKi):** acentuação, cores e linguajar cearense 100% liberados; mensagens globais são enviadas diretamente aos jogadores online (`getOnlinePlayers()`) para não poluir o console do servidor.
- **Logs de console (`getLogger()`):** continuam técnicos, curtos e em **ASCII puro** (sem acentos), respeitando o `tmux` estreito do Termux no Xiaomi 13.
