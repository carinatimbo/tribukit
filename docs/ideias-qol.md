# Ideias de QoL de Survival (Vanilla+) — TribuKit

Backlog de ideias de **Quality of Life (QoL)** para o plugin **TribuKit** do servidor **Tribu Ki**.

> **Princípio do projeto:** melhorar a experiência do Survival em grupo **sem quebrar o equilíbrio vanilla** do Minecraft, mantendo o plugin leve para o Xiaomi 13 (`-Xmx1536M`), compatível com crossplay (Java + Bedrock) e **modular** (cada recurso poderá ser ativado ou desativado no `config.yml`).
>
> **Voz no chat:** todas as mensagens, avisos e interações no chat dos módulos são entregues pelo **[iBuKi](ibuki.md)** (personalidade cearense, brincalhona/irônica e configurável em `ibuki.yml`).

*Status possíveis:* `Ideia` · `Aprovada` · `Em desenvolvimento` · `Implementada` · `Descartada`

---

## 1. Aviso de Durabilidade Baixa
- **Status:** `Em desenvolvimento`
- **O que faz:** Quando uma ferramenta, arma ou peça de armadura estiver quase quebrando (ex.: abaixo de 10% de durabilidade), exibe um alerta discreto na *action bar* acompanhado de um som suave para evitar quebrar um item encantado por distração.
- **Impacto no Vanilla:** Nenhum — não altera durabilidade nem impede a quebra; é apenas informativo.
- **Crossplay:** 100% compatível (Action Bar e som funcionam bem em Java e Bedrock).
- **Configuração sugerida:** percentual limite, ativar/desativar som, filtrar apenas itens encantados ou todos.

## 2. Colheita Rápida com Botão Direito
- **Status:** `Ideia`
- **O que faz:** Clicar com o botão direito em plantações maduras (trigo, cenoura, batata, beterraba, fungo do Nether) colhe o drop normalmente e replanta na hora consumindo 1 semente/item.
- **Impacto no Vanilla:** Muito baixo — economiza cliques repetitivos sem gerar itens extras (respeita encantamento de Fortuna se estiver segurando ferramenta apropriada, ou comportamento padrão).
- **Crossplay:** 100% compatível (interação normal no bloco).
- **Configuração sugerida:** lista de plantações permitidas, exigir ou não segurar enxada.

## 3. Portas Duplas Sincronizadas
- **Status:** `Implementada` *(portas duplas sincronizadas com suporte a Shift e filtro de material no `config.yml`)*
- **O que faz:** Ao abrir ou fechar uma porta que forma par com outra adjacente, ambas abrem/fecham juntas. Segurar *Shift* (agachar) permite interagir com apenas uma porta.
- **Impacto no Vanilla:** Puramente conveniência visual/mecânica; não afeta portas de ferro controladas por redstone.
- **Crossplay:** 100% compatível.
- **Configuração sugerida:** habilitar/desabilitar, opção de incluir alçapões ou cercas (opcional).

## 4. Compartilhar Coordenadas (`/coords`)
- **Status:** `Implementada` *(entregue na `v0.1` com envio global, privado e falas do iBuKi)*
- **O que faz:** Comando `/coords` (para o chat global) ou `/coords <jogador>` (mensagem privada) que envia automaticamente sua posição `X, Y, Z` e dimensão (Overworld, Nether, The End) formatadas no chat.
- **Impacto no Vanilla:** Nenhum — apenas evita digitar coordenadas na mão (especialmente útil para quem joga no celular/console via Bedrock).
- **Crossplay:** 100% compatível e muito útil para jogadores Bedrock.
- **Configuração sugerida:** cooldown curto anti-spam, mostrar ou não a dimensão.

## 5. Aviso Limpo de Sono
- **Status:** `Ideia`
- **O que faz:** Exibe uma mensagem amigável no chat/action bar quando um jogador deita para dormir, mostrando quantos estão dormindo vs. quantos faltam para passar a noite, respeitando a regra vanilla (`playersSleepingPercentage`) do servidor.
- **Impacto no Vanilla:** Nenhum — não força o pulo da noite se não atingir a regra configurada no mundo; apenas melhora a comunicação do grupo.
- **Crossplay:** 100% compatível.
- **Configuração sugerida:** formato da mensagem, cooldown para evitar spam se alguém entrar e sair da cama repetidamente.

## 6. Armadura Invisível (Estético)
- **Status:** `Ideia`
- **O que faz:** Comando opcional por jogador (ex.: `/armadura`) que oculta visualmente a armadura equipada para que a skin fique à mostra, mantendo 100% da proteção, encantamentos e visualização normal nos slots do inventário.
- **Impacto no Vanilla:** Puramente estético — não altera atributos de defesa nem os itens equipados.
- **Crossplay:** Compatível com Java e Bedrock (via interceptação do pacote `EntityEquipment`, traduzido normalmente pelo Geyser).
- **Nota técnica:** Requer manipulação de pacotes (ex.: integração opcional com `PacketEvents`, já presente no servidor de produção) para evitar que a armadura "pisque" ao trocar de item, tomar dano ou entrar no campo de visão de outros jogadores.
- **Configuração sugerida:** habilitar/desabilitar módulo, esconder conjunto completo ou por peça, persistir preferência por `UUID`.

---

## Espaço para Novas Ideias dos Fundadores

*Anote aqui novas sugestões para avaliarmos juntas:*

- **Exemplo:** *(nome da ideia — breve descrição — status `Ideia`)*
