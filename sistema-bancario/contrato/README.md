# Contrato entre as partes — versão 0.2.0

Só o gerente (Opus) edita esta pasta. Se algo aqui não fecha, **não improvise uma API diferente**: mande mensagem
ao gerente dizendo o que falta e uma proposta; enquanto isso, trabalhe em outra parte.

| Arquivo | Conteúdo |
|---|---|
| [01-arquivos.md](01-arquivos.md) | Quem edita cada arquivo, regras de compilação e testes |
| [02-back.md](02-back.md) | Entidades, serviços e tabelas novas (Pix, cartões, dashboard, comprovante, sessão) |
| [03-design.md](03-design.md) | Pacote `gui.ds`: tokens, tema, ícones e componentes |
| [04-telas.md](04-telas.md) | Telas do desktop, "Ver como app" e telas do app celular |

Decisões de negócio: [`../DECISOES.md`](../DECISOES.md) (Q1…Q12).

## Ordem de trabalho
1. **Fase 1 — esqueletos (primeiro de tudo).** Back e Design criam, já compilando, todas as classes e assinaturas
   públicas deste contrato (o corpo pode começar simples). Ao terminar, cada um cria o arquivo
   `fase1-<agente>.ok` na pasta de notas compartilhada (caminho no seu briefing) e segue implementando.
2. Front e App começam lendo o código e montando o que não depende das APIs novas. Antes de usar uma classe nova,
   confiram se ela já existe; se ainda não existe, façam outra parte primeiro. **Nunca criem a classe de outro
   agente.**
3. Cada agente termina com: compilação ok, testes do próprio pacote passando, suíte completa passando, e um
   relatório curto (o que fez, arquivos, testes, o que falta).

## Histórico
- 0.1.0 (11/12/2026) — primeira versão.
- 0.1.1 (11/12/2026) — ajustes aceitos do Back: `GastoCategoria`, `SaldoDoDia` e `ResumoMes` são records de nível
  superior em `servico` (não aninhados); `Aplicacao` expõe também `chavesPix` e `cartoesRepo`; a compra guarda
  "Cartão #id" na descrição e o repositório preenche `transacao.cartao_id` a partir dela. Back do lote 1 commitado.
- 0.1.2 (18/12/2026) — aceitos: acréscimos em `gui.ds` (`Tema.definirSilencioso/registrarGravador/ouvirAntes/instalarVisual`,
  `Tokens.misturar/comAlfa/escuroOuClaro`, `Botao.sucesso`, `Cartao.comGradiente`, `BarraFinaUI`); `JanelaCelular`
  estende `JFrame` sem decoração; o app usa componentes locais de toque em `gui.mobile`; Front criou
  `DialogoSessao`, `PainelMenuLateral`, `PainelPagina`, `PainelFluxo`, `PainelTabelas`. Lote 1 completo.
- 0.2.0 (18/12/2026) — paleta sóbria (Q15): tokens novos, sem degradês; `Tokens.corDestaque()`; nomes roxos
  viram aliases depreciados; ícones gerados por `scripts/GerarIcones.java`.
