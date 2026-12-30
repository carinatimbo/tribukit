# TribuKit

Plugin modular de **QoL de Survival (Vanilla+)** em **Java** para o servidor de Minecraft **Tribu Ki** (PaperMC, crossplay Java/Bedrock), tendo o **iBuKi** como voz oficial dos avisos e interações no chat.

## Documentação

Toda a documentação de apoio ao projeto fica centralizada na pasta [`docs/`](docs/):

- [iBuKi — A Voz Oficial do TribuKit](docs/ibuki.md) — lore, personalidade cearense, identidade visual e arquitetura de mensagens do iBuKi (`ibuki.yml`).
- [Ambientação do Servidor (Tribu Ki + BotKi)](docs/ambientacao-servidor.md) — detalhes do hardware, serviços, limitações e peculiaridades do ambiente de produção.
- [Ideias de QoL de Survival (Vanilla+)](docs/ideias-qol.md) — backlog de funcionalidades planejadas e em avaliação para o plugin.

---

## Ambientação do Plugin (Desenvolvimento)

| Item | Configuração |
| :--- | :--- |
| **Plugin** | `TribuKit` (QoL de Survival — Vanilla+, modular via `config.yml`) |
| **Linguagem** | Java 25 (JDK 25 — ex.: Eclipse Temurin) |
| **Servidor alvo** | PaperMC `26.4.1` |
| **API** | `io.papermc.paper:paper-api:26.4.1.build.+` |
| **Build system** | Gradle (Kotlin DSL) |
| **IDE recomendada** | IntelliJ IDEA Community Edition (+ plugin *Minecraft Development*) ou VS Code |
| **Ambiente de desenvolvimento** | Windows (PC local) com servidor Paper `26.4.1` de testes |
| **Deploy em produção** | Copiar o `.jar` compilado (`build/libs/`) para `~/servidor/plugins/` no Xiaomi 13 (Termux/ARM64) e reiniciar o servidor |

> Como Java compila para bytecode da JVM, o `.jar` gerado no Windows (x64) executa diretamente no Termux/Android (ARM64) sem necessidade de recompilação.

### Subir o servidor local de testes (Docker)

O repositório já conta com [`Dockerfile`](Dockerfile) e [`docker-compose.yml`](docker-compose.yml) configurados com **PaperMC 26.4.1**, **Java 25** e limite de **`1536M` de RAM** (espelhando a produção):

```powershell
# Subir o servidor local (porta localhost:25565)
docker compose up -d --build

# Acompanhar logs do console do Paper
docker compose logs -f

# Reiniciar apos gerar um novo .jar em build/libs/
docker compose restart

# Desligar o servidor com seguranca
docker compose down
```

Os arquivos gerados pelo servidor ficam em `server-local/` (ignorado pelo `.gitignore`), e qualquer `.jar` compilado em `build/libs/` é sincronizado automaticamente para a pasta `plugins/` do container ao iniciar.

---

## Regras Importantes para Funcionar Bem no Servidor

O servidor **Tribu Ki** roda em um smartphone (Xiaomi 13 + Termux) com recursos limitados e gerenciamento agressivo de memória pelo Android. Todo código deste plugin deve seguir rigorosamente as regras abaixo:

1. **Orçamento apertado de RAM (`-Xmx1536M`) e prevenção de OOM**
   - Manter o plugin em **Java puro**, sem empacotar bibliotecas pesadas (*fat jars*) desnecessariamente.
   - **Prevenir *memory leaks*:** nunca armazenar referências diretas a `Player`, `Entity` ou `World` em coleções de longa duração sem limpeza garantida no `PlayerQuitEvent` — armazene sempre o `UUID`.
   - Evitar caches grandes em memória, carregamento forçado de *chunks* ou spawn em massa de entidades.

2. **Desligamento limpo e rápido (`onDisable`)**
   - O `BotKi` desliga o PaperMC diariamente para backup (`tar` + `rclone`) e o próprio Paper já possui esperas internas no `MoonriseCommon`.
   - No `onDisable()`, cancelar imediatamente todas as tasks agendadas (`Scheduler`), encerrar threads/executors próprios e fechar arquivos ou conexões de banco sem travar o shutdown.

3. **Respeito à Thread Principal (20 TPS)**
   - Chamadas à API do Bukkit/Paper devem ocorrer na *main thread*.
   - Operações de I/O (leitura/escrita de disco, SQLite, rede) devem ser executadas de forma assíncrona para evitar lag e aquecimento excessivo do aparelho.

4. **Compatibilidade com Crossplay (Java + Bedrock)**
   - Projetar comandos, mensagens e interfaces (como menus de inventário/baú) pensando também em jogadores Bedrock conectados via crossplay.
   - Evitar mecânicas que dependam exclusivamente de interações do cliente Java (como atalhos específicos de teclado ou hovers/cliques complexos no chat como única forma de uso).

5. **Logs e Portabilidade de Shell**
   - **Console (`getLogger()`):** mensagens curtas, objetivas e **sem acentuação (ASCII puro)**, evitando quebras no terminal estreito do `tmux` e problemas entre shells no Termux.
   - **Chat in-game (`Component` / Adventure API):** acentuação e formatação colorida podem ser usadas normalmente para os jogadores.
   - Qualquer script `.sh` auxiliar deve usar quebras de linha **LF** e shebang `#!/usr/bin/env bash`.

6. **Persistência enxuta (Impacto no Backup Diário)**
   - Salvar configurações e dados do plugin de forma compacta (YAML simples ou SQLite enxuto dentro de `plugins/TribuKit/`) para não inflar o backup `.tar.gz` enviado ao Google Drive.
