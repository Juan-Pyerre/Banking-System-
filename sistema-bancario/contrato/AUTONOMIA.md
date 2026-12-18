# Protocolo do ciclo autônomo (Q14)

Vale para o gerente (Opus) rodando sozinho — no PC do Juan ou numa tarefa agendada na nuvem (Linux, a partir do
`main` do GitHub). Responder e escrever sempre em **português do Brasil**.

## 0. Antes de começar
1. `git pull` no `main`. Se houver mudanças não commitadas que não são suas, **não as descarte**: pare e anote no
   ROADMAP.
2. Ler, nesta ordem: `sistema-bancario/ROADMAP.md`, `DECISOES.md`, `contrato/README.md`, `contrato/01-arquivos.md`
   e os demais arquivos do contrato.
3. Conferir que a base está verde: `bash scripts/testar.sh --saida build/gerente` (Linux) ou
   `powershell -ExecutionPolicy Bypass -File scripts\testar.ps1 -Saida build\gerente` (Windows).
   Se a base já estiver vermelha, o ciclo é só para consertá-la.

## 1. Escolher o lote
- O primeiro lote 🔄 (terminar) ou, se não houver, o primeiro ⏳ do ROADMAP.
- Lote grande demais para um ciclo? Divida em "Lote N.a / N.b" no ROADMAP e faça só a primeira parte.
- Marque o lote como 🔄 no ROADMAP.

## 2. Atualizar decisões e contrato
- Novas regras de negócio viram decisões numeradas no `DECISOES.md` (próximo Q livre), com números concretos
  (limites, prazos, taxas) — nada de "a definir".
- Atualize o contrato e **suba a versão** (0.2.0, 0.3.0…) no `contrato/README.md` (seção Histórico):
  - `02-back.md`: entidades, métodos públicos, tabelas (`CREATE … IF NOT EXISTS` / `ADD COLUMN IF NOT EXISTS`),
    testes obrigatórios;
  - `03-design.md`: componentes novos de `gui.ds`;
  - `04-telas.md`: telas do desktop e do app celular.
- A divisão de arquivos de `01-arquivos.md` não muda sem motivo forte.
- Identidade: Q15 (paleta sóbria, cores sólidas) e Q13 (nada de marca, cores ou textos de bancos reais).

## 3. Rodar os 4 agentes (Sonnet)
- No PC: sessões `jybank-design`, `jybank-front`, `jybank-app`, `jybank-back` na mesma pasta, sem worktree.
  Na nuvem: 4 subagentes (ferramenta Agent, modelo Sonnet) na mesma checkout.
- Cada briefing diz: ler DECISOES + contrato; **só editar os próprios arquivos**; nada de commit/push/branch/
  checkout/stash; manter compilando a cada passo; testar na própria pasta (`--saida build/<agente>`);
  Back e Design fazem primeiro a **fase 1** (assinaturas públicas compilando) e avisam; Front e App não criam
  classes alheias; gerar prévias PNG em `build/<agente>/previas/` e olhar as imagens; relatório final curto
  (arquivos, testes, desvios, pendências).
- Ordem prática na nuvem (subagentes não conversam entre si): rodar **Back e Design juntos primeiro**, depois
  **Front e App juntos**, passando a cada um o relatório dos anteriores.

## 4. Revisar (o gerente, pessoalmente)
1. `git status` + `git diff --stat`: cada arquivo alterado pertence ao agente certo (`01-arquivos.md`)?
   Arquivo fora da área = devolver.
2. Ler o diff de cada agente contra o contrato: assinaturas iguais, regras das decisões, mensagens específicas
   com números (Q12), nada de dados reais/segredos, Java 17, sem bibliotecas novas.
3. Rodar a **suíte completa** (`bash scripts/testar.sh --saida build/gerente`). Tudo verde é obrigatório.
4. Abrir/gerar prévias das telas novas e olhar (cortes, contraste, tema escuro).
5. Problema encontrado → devolver ao agente com o defeito exato (arquivo, linha, o que esperar) e revisar de novo.
   No máximo 2 voltas por agente por ciclo.

## 5. Fechar o ciclo
- **Tudo verde:** atualizar ROADMAP (lote ✅, linha no Histórico com data, commit e nº de testes), README se o
  uso mudou, e então:
  ```
  git add -A sistema-bancario
  git commit -m "Lote N: <resumo>"      # mensagem em português, termina com a linha Co-Authored-By
  git push origin main
  ```
  (Q14: commit e push no `main` autorizados pelo Juan para ciclos aprovados.)
- **Parte verde, parte não:** commitar só o que passou e compila sozinho; deixar o resto fora do commit
  (`git stash` não — use `git add` seletivo e mantenha a árvore compilando) e anotar no ROADMAP o que ficou ⚠️ e por quê.
- **Nada verde:** não commitar; anotar o motivo no ROADMAP (commit só do ROADMAP é permitido) e parar.
- Nunca: `push --force`, reescrever histórico, apagar branches, commitar `dados/`, `build/`, `exportacoes/`, `*.exe`.

## 6. Se o ciclo for interrompido
Tokens ou tempo acabaram: o próximo ciclo começa no passo 0 e continua do lote 🔄. Por isso, **atualize o ROADMAP
cedo** (passo 1) e mantenha anotações curtas do andamento na seção do lote.

## Compilar e testar
| Ambiente | Comando (de dentro de `sistema-bancario/`) |
|---|---|
| Windows (PowerShell) | `powershell -ExecutionPolicy Bypass -File scripts\testar.ps1 -Saida build\gerente` |
| Linux / nuvem / Git Bash | `bash scripts/testar.sh --saida build/gerente` |
| Com Maven instalado | `mvn -q test` |

- `testar.sh` usa os jars de `~/.m2` e baixa do Maven Central o que faltar (`build/libs/`). Precisa de JDK 17+
  (`JAVA_HOME` ou `javac` no PATH) e `curl`.
- Testes de tela precisam de display: na nuvem instale `xvfb` (`apt-get install -y xvfb`); o script usa
  `xvfb-run` sozinho quando não há `$DISPLAY`.
- Opções: `--so-compilar`, `--pacote servico`, `--saida build/<agente>`, `--abrir [--classe pacote.Classe]`.
