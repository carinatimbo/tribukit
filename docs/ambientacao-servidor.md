# Ambiente de Produção — Servidor Minecraft (Tribu Ki) + BotKi

Este documento descreve o ambiente de produção onde o servidor **Tribu Ki** é executado, servindo como referência técnica para todas as decisões de arquitetura, performance e compatibilidade do plugin **TribuKit**.

## Infraestrutura e Serviços

- **Hardware / SO:** Smartphone **Xiaomi 13** rodando Android (MIUI/HyperOS) + **Termux** (sem `root` nativo e sem `systemd`; tudo roda em userspace em `/data/data/com.termux/files/...`).
- **Armazenamento:** ~66 GB livres (~71%); o servidor compactado em `.tar.gz` ocupa ~2,67 GB.
- **Serviços (rodando em 3 sessões isoladas do `tmux`):**
  1. `minecraft`: **PaperMC 26.4.1** (`~/servidor/paper.jar` via `./start.sh`, crossplay Java/Bedrock, porta `25565`, JVM configurada com `-Xmx1536M`, plugins como `SkinsRestorer`, `Graves`, `packetevents`, `AnvilEnhanced`).
  2. `playit`: túnel **Playit.gg** dentro de **Ubuntu via `proot-distro`** (`proot-distro login ubuntu --shared-tmp -- env HOME=/root /usr/local/bin/playit`, config em `/root/.config/playit_gg/playit.toml`).
  3. `botki`: bot do Discord em Python (`discord.py`, `python-dotenv`, `tzdata`) rodando em `venv` (`~/botki/start.sh`), que gerencia o servidor via `tmux` e executa backup diário via `tar` + `rclone` (Google Drive).
- **Atalhos locais:** existem funções `Bot`/`Pl`/`Mc` no `~/.bashrc` do Termux (com `termux-wake-lock` e locks em `~/.cache/srv_locks/`).

## Limitações e Peculiaridades Críticas do Ambiente

1. **RAM, CPU, calor e Android/HyperOS:** o gerenciamento agressivo de bateria/memória do Android (OOM Killer / Phantom Process Killer) pode encerrar a JVM ou o Python em picos de RAM ou se o `termux-wake-lock` cair. Por isso, durante o backup (`tar` + upload `rclone`), o PaperMC permanece desligado para evitar corrupção de mundo, pico de RAM e aquecimento excessivo.
2. **Playit sob `proot-distro`:**
   - Exige **TTY interativo real** (nunca redirecionar `stdout` para arquivo; o monitoramento é feito por `tmux capture-pane -J`).
   - Encerrar apenas a janela do `tmux` (`tmux kill-session`) pode deixar processos `proot` + `playit` órfãos vivos; o desligamento precisa enviar `C-c` e validar `/proc` (incluindo o `proot` pai).
   - O kernel trunca `/proc/<pid>/comm` em **15 caracteres** (`"/usr/local/bin/"`), então detecção de processo deve ler `/proc/<pid>/cmdline`, não apenas `comm` / `pgrep -x`.
   - Logs como `ERROR ... NetworkUnreachable` (IPv6), `WARN ... reconnecting reason=SessionNotSetup` e `claim_instructions` aparecem em operação normal.
3. **Shutdown do PaperMC (`MoonriseCommon`):** o PaperMC tem esperas internas de até 60s por pool (`worker pool` e `I/O pool`) ao executar `stop`, podendo ultrapassar 60s em travamentos pontuais (timeout de parada configurado em `150s`).
4. **Terminal e portabilidade:** terminal do celular é estreito (quebra linhas no `tmux`, exigindo `capture-pane -J`), arquivos `.sh` devem manter quebras de linha **LF** com `#!/usr/bin/env bash`, e logs evitam acentuação para compatibilidade entre shells.
