# Decisões do projeto JY Bank (rodada "visual novo + app")

Registro das decisões tomadas pelo gerente (Opus) com o Juan. Cada decisão tem número fixo (Q1, Q2…); quando mudar, a
antiga fica riscada e a nova ganha número novo. O detalhe técnico (assinaturas, arquivos de cada agente) está em
[`contrato/`](contrato/README.md).

## Q1. Escopo desta rodada (aprovado pelo Juan em 11/12/2026)
- **Visual novo** do app desktop nos dois temas (claro e escuro), mantendo Java + Swing, sem navegador.
- **"Ver como app"**: janela em formato de celular, funcionando de verdade com os mesmos serviços.
- **Pix**: chaves e transferência por chave, com comprovante.
- **Cartões virtuais**: criar, bloquear/desbloquear, limite, cancelar, compra simulada.
- **Dashboard** (gastos por categoria, evolução do saldo, entradas x saídas), **expiração de sessão por inatividade**
  e **comprovante exportável** (TXT e PDF), mais o acabamento visual da pendência 6.
- **Fora desta rodada:** persistir no banco lembretes, limites, objetivos, agendamentos e duplicidade (continua
  pendência 5 do `docs/RELATORIO_PENDENCIAS.md`).

## Q2. Tecnologia
- Código compatível com **Java 17** (nada de recursos de versões mais novas, mesmo compilando no JDK 26).
- **Nenhuma dependência nova**: só H2 e JUnit, que já estão no `pom.xml`. Gráficos, ícones, cartões e PDF são
  desenhados/escritos à mão (Graphics2D e PDF simples).
- Base Nimbus continua; os componentes novos se desenham sozinhos (antialias ligado).

## Q3. Pacotes
- `gui.ds` (**novo, público**): sistema de design — tokens, tema, ícones, componentes, gráficos.
- `gui.mobile` (**novo, público só no necessário**): o app em formato de celular.
- `gui` continua package-private, exceto `gui.MonitorInatividade` (público, usado pelo app).
- Serviços novos em `servico`, entidades em `domain`, repositórios em `persistence`, exportação em `arquivo`.

## Q4. Pix
- Tipos de chave: **CPF, e-mail, celular e aleatória**. Máximo de **5 chaves por conta**; cada chave é única no banco.
- Validação: CPF com dígitos verificadores; e-mail com `@` e domínio; celular brasileiro com DDD (11 dígitos,
  gravado como `+55DDDNNNNNNNNN`); aleatória gerada pelo sistema (UUID).
- Antes de enviar, o app **consulta a chave** e mostra o destinatário com nome mascarado (ex.: "Maria S. ••••")
  e o número da conta, para o cliente confirmar.
- Envio: mesmas regras da transferência (saldo + cheque especial, senha de transação a partir de R$ 5.000,00,
  anti-duplicidade e análise de fraude). Sem tarifa. Não é permitido Pix para a própria conta de origem.
  Mensagem opcional de até 140 caracteres.
- No extrato aparecem como **"Pix enviado"/"Pix recebido"** (tipos novos), estornáveis pelo administrador como uma
  transferência.

## Q5. Cartões virtuais
- Só para **conta corrente ativa**; até **5 cartões não cancelados** por conta.
- Número fictício de 16 dígitos válido no algoritmo de Luhn, prefixo `5399` (não é um BIN real), validade de
  5 anos, CVV de 3 dígitos. A tela mostra `•••• 1234`; ver número completo e CVV **exige a senha de transação**.
- Limite mensal entre **R$ 50,00 e R$ 10.000,00** (padrão R$ 1.000,00), alterável a qualquer momento.
- Situações: ATIVO, BLOQUEADO (temporário, reversível) e CANCELADO (definitivo).
- **Compra simulada** (para demonstrar e alimentar o dashboard): debita a conta como "Compra no cartão",
  respeita saldo + cheque especial e o limite mensal do cartão; não conta no limite diário de saque.

## Q6. Dashboard
- Gastos do mês por categoria: Pix enviado, Transferência enviada, Saque, Compra no cartão, Tarifa.
- Evolução do saldo dos últimos 30 dias, entradas x saídas do mês, últimas transações.
- Desktop: nova aba inicial "Início" na conta do cliente. App: tela "Início".

## Q7. Sessão por inatividade
- **5 minutos sem mouse/teclado** encerram a sessão do cliente (desktop e app) e a do administrador.
- Aviso **30 s antes** com botão "Continuar conectado". Ao expirar, volta para a tela de acesso com mensagem
  específica: "Sua sessão foi encerrada após 5 min sem uso. Entre de novo com o número da conta e o PIN."

## Q8. Comprovante
- Disponível para **qualquer transação** (depósito, saque, transferência, Pix, compra, estorno).
- Mostra protocolo, data/hora, valor, tarifa (se houve), origem/destino, saldo após e um código de
  autenticação (16 primeiros caracteres hex do SHA-256 dos dados).
- Exporta em **TXT e PDF** para a pasta `exportacoes/`, arquivo `comprovante_<8 primeiros do protocolo>.<ext>`.

## Q9. "Ver como app"
- Botão **"Ver como app"** no cabeçalho do desktop (sempre visível). Dentro da conta do cliente, abre o app já
  logado nessa conta; fora dela, abre na tela de acesso do app.
- Janela própria, sem a moldura do Windows, área útil **390 × 844** dentro de um desenho de celular; arrastável,
  com botão de fechar. Uma janela por vez (clicar de novo traz para frente).
- Usa a **mesma `Aplicacao`** (mesmo banco): o que se faz no celular aparece no desktop e vice-versa.
- Navegação por **abas inferiores**: Início, Pix, Cartões, Extrato, Perfil. Segue o tema claro/escuro.
- Em telas baixas (altura útil < 940 px) a janela é reduzida proporcionalmente para caber.

## Q10. Visual  — ~~paleta roxa substituída pela Q15~~
- Identidade JY Bank: `#97DFFC #858AE3 #613DC1 #4E148C #2C0735`, fonte Roboto.
- Tokens únicos (cores por tema, espaçamento em múltiplos de 4, raios 8/12/16/24, tipografia em 6 níveis).
- Contraste mínimo **4,5:1** para texto normal nos dois temas (teste automatizado).
- Cartões com cantos arredondados e sombra suave, ícones vetoriais desenhados em código (sem imagens externas).
- Entra o acabamento da pendência 6 (Configurações, Simulação, dica nas mensagens longas, logo grande no início).

## Q11. Forma de trabalho
- Gerente Opus + 4 agentes Sonnet (Design, Front, App, Back). Cada agente só edita os arquivos dele
  (`contrato/01-arquivos.md`). Só o gerente edita `contrato/` e este arquivo.
- **Nenhum agente faz commit.** O gerente só faz commit/push quando o Juan pedir.
- Testes: `powershell -ExecutionPolicy Bypass -File scripts\testar.ps1 -Saida build\<agente>`.

## Q12. Mensagens
- Continua o padrão do projeto: mensagem específica, com números e o próximo passo. Nada de "Erro ao processar".

## Q13. Referência de funcionalidades: apps de grandes bancos brasileiros (pedido do Juan, 11/12/2026)
- As próximas funções seguem o que um app completo de banco brasileiro oferece (o Juan citou o app do Itaú como
  referência de **escopo**): Pix completo, fatura e parcelamento de cartão, investimentos com simulador, boletos,
  recarga de celular, crédito, extrato inteligente, metas, notificações e segurança.
- **Nada de marca de terceiros**: não usar nome, logo, cores, ícones, textos ou telas copiadas de nenhum banco real.
  O repositório é público e o produto é o **JY Bank**, com a identidade própria (Q10). Em código, documentação e
  commits, a referência aparece só como "app de banco de referência" — nunca o nome do banco.
- Dados de exemplo (códigos de barras, operadoras, taxas) são fictícios e marcados como simulação.

## Q14. Ciclo autônomo (pedido do Juan, 11/12/2026)
- O gerente trabalha sozinho em ciclos: escolhe o próximo lote do [`ROADMAP.md`](ROADMAP.md), atualiza o contrato,
  roda 4 agentes Sonnet (Design, Front, App, Back), revisa diff + suíte completa e, se tudo estiver verde,
  faz **commit e push no `main`** (autorizado pelo Juan para ciclos aprovados) e marca o ROADMAP.
- Se algo falhar na revisão, devolve ao agente; se não der para corrigir no ciclo, **não commita** a parte
  quebrada e anota o motivo no ROADMAP.
- Protocolo completo em [`contrato/AUTONOMIA.md`](contrato/AUTONOMIA.md) (funciona também na nuvem, em Linux).

## Q15. Paleta sóbria (pedido do Juan, 18/12/2026) — substitui a paleta roxa da Q10
- Nada muito colorido: **sem roxo, azul, amarelo nem cores vivas**. Cores sólidas: **sem degradês, ondas ou brilhos**
  em cabeçalhos, cartão de saldo, avatar, cartões virtuais e gráficos.
- Claro: fundo `#F4F3F0`, superfície `#FFFFFF`, borda `#DAD8D2`, texto `#1E2124`, texto secundário `#5F6368`.
- Escuro: fundo `#16181A`, superfície `#202326`, borda `#33373B`, texto `#ECEBE8`, texto secundário `#A7ABAD`.
- Destaque: verde-escuro `#2F5D4E` (hover `#264C40`); no escuro, botão `#3B6A5A` e texto de destaque `#8FB8A8`.
  Cartão de saldo/avatar em verde sólido (`#2F5D4E` claro, `#2C4A40` escuro). Grafite `#23272A` para cabeçalhos e
  cartão virtual.
- Estados em tons fechados: sucesso `#356B4C`, erro `#A23B33`, alerta em terracota `#94512A` (no lugar do amarelo);
  informação em cinza-esverdeado `#4D5A56`.
- Gráficos só em verdes e cinzas (`Tokens.categorias()`).
- Monograma: quadrado grafite, "JY" claro e traço verde, gerado por `scripts/GerarIcones.java` (PNGs, logo e `.ico`).
- Contraste AA (4,5:1) continua obrigatório nos dois temas. Vale para o desktop e o "Ver como app".
- Os nomes antigos `Tokens.ROXO`, `NOITE` etc. ficam como aliases depreciados que apontam para a paleta nova.
