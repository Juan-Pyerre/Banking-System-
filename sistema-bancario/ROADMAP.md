# ROADMAP do JY Bank

Backlog priorizado. Visual: paleta sóbria da Q15 (cores sólidas, sem roxo/azul/amarelo). Referência de **escopo**: um app completo de banco brasileiro de grande porte (Q13). A
identidade continua 100% JY Bank: sem nome, logo, cores ou textos de outros bancos.

Status: ✅ feito · 🔄 em andamento · ⏳ pendente · ⚠️ bloqueado (motivo ao lado)

Cada ciclo pega **o primeiro lote ⏳** (ou termina um 🔄), segue [`contrato/AUTONOMIA.md`](contrato/AUTONOMIA.md)
e, no fim, atualiza esta página (status, commit, data e o que ficou pendente).

---

## Lote 1 — Visual novo, "Ver como app", Pix, cartões virtuais, dashboard  ✅
Contrato 0.1.0. Decisões Q1–Q12.
- Design system `gui.ds` (tokens, tema claro/escuro com contraste AA, ícones vetoriais, componentes, gráficos).
- Telas do desktop com visual novo + pendência 6 (acabamento visual).
- "Ver como app": janela de celular 390×844 com abas Início, Pix, Cartões, Extrato, Perfil.
- Pix: chaves (CPF, e-mail, celular, aleatória), envio por chave com confirmação do destinatário.
- Cartões virtuais: criar, bloquear, limite, ver dados com senha, cancelar, compra simulada.
- Dashboard de gastos por categoria, evolução do saldo, entradas x saídas.
- Sessão expira por inatividade (5 min, aviso aos 30 s).
- Comprovante de qualquer transação, exportável em TXT e PDF.
- Resultado: Back em `d86a419`; telas (gui.ds, desktop, app celular) no commit seguinte. 110 testes verdes.
- Não verificado em janela aberta: arrastar/teclado do celular, hover/animações, expiração real de 5 min.
- Conhecido: `TelasTest` falhou de forma intermitente (ClassCastException no Nimbus) em 12/12; 18/12 passou.

## Lote 1.1 — Paleta sóbria  ✅
- Q15: tokens novos (grafite, verde-escuro, neutros), sem degradês/ondas, gráficos em verde e cinza, monograma JY
  regerado por código, capturas e README atualizados. Corrigido: cabeçalho não repintava ao trocar o tema.

## Lote 2 — Pix completo  ⏳
- Pix agendado (data futura e recorrente mensal), com lista e cancelamento.
- Pix Cobrança: gerar cobrança com valor e "copia e cola" (payload estilo BR Code, fictício) e QR code desenhado
  em Swing; pagar colando o código.
- Limites Pix ajustáveis: diurno e noturno (20h–6h, padrão R$ 1.000,00), aumento só vale após 24 h, redução imediata.
- Contatos favoritos de Pix e "Pix de novo" a partir do extrato.
- Devolução de Pix recebido (parcial ou total).

## Lote 3 — Cartão de crédito com fatura  ⏳
- Cartão de crédito (limite de crédito separado do saldo), compras à vista e **parceladas** (2 a 12x, com juros
  simulados exibidos antes de confirmar).
- **Fatura** mensal: fechamento e vencimento, fatura aberta/fechada/paga, pagamento total, mínimo ou parcial,
  rotativo simulado.
- Cartão virtual **temporário** (vale para 1 compra ou 24 h).
- Ajuste de limite do cartão e bloqueio por tipo de uso (on-line, internacional).

## Lote 4 — Pagamentos  ⏳
- Pagamento de **boleto** com linha digitável (validação dos dígitos verificadores, leitura de valor e vencimento,
  juros/multa simulados se vencido) e agendamento.
- **Recarga de celular** (operadoras fictícias, valores fixos, comprovante).
- Pagamento de contas de consumo (água/luz fictícias) por código de barras.
- Débito automático simples.

## Lote 5 — Investimentos  ⏳
- Produtos fictícios: CDB liquidez diária, CDB prefixado, LCI/LCA, Tesouro simulado, poupança.
- **Simulador**: valor, prazo, taxa → bruto, IR regressivo, líquido; comparação lado a lado.
- Aplicar e resgatar (com D+0/D+1 simulado), carteira com rendimento acumulado e gráfico.
- Perfil de investidor (questionário curto).

## Lote 6 — Crédito  ⏳
- Simulação de empréstimo pessoal (Price), com CET, parcelas e tabela de amortização.
- Contratação simulada (crédito na conta + parcelas no débito), antecipação de parcelas.
- Score interno simples (histórico da conta) definindo limite pré-aprovado.

## Lote 7 — Extrato inteligente e metas  ⏳
- Categorias automáticas (mercado, transporte, contas…) por regras na descrição, com recategorização manual.
- Busca no extrato, filtros combinados, exportação CSV/PDF.
- **Persistir no banco** lembretes, limites de gasto, objetivos, agendamentos e duplicidade (pendência 5 antiga).
- Metas com "guardar dinheiro" (cofrinho) separado do saldo.

## Lote 8 — Notificações e segurança  ⏳
- Central de notificações com lidas/não lidas e preferências por tipo.
- Token de segurança simulado (código de 6 dígitos que muda a cada 30 s, TOTP) para operações sensíveis.
- Dispositivos confiáveis (desktop × app), encerrar sessões.
- Limites ajustáveis por canal (saque, transferência, Pix, cartão) e modo "viagem".
- Recuperação da senha do administrador (pendência 4 antiga) e decisão sobre o modo `--console` (pendência 3).

## Lote 9 — Qualidade  ⏳
- Gerar e testar o `.exe` (pendência 1), testes de interação de tela, acessibilidade/teclado (pendência 11).

---

## Histórico de ciclos
| Ciclo | Data | Lote | Commit | Resultado |
|---|---|---|---|---|
| 1 | 11–18/12/2026 | Lote 1 | d86a419, 43222db | ✅ 110 testes |
| 2 | 18/12/2026 | Lote 1.1 (paleta sóbria) | _este commit_ | ✅ 110 testes, conferido na janela real |
