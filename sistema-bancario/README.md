# 🏦 Sistema Bancário com Transações Concorrentes

Sistema bancário em **Java** onde várias operações (depósitos, saques e transferências) acontecem ao mesmo tempo sobre as mesmas contas, simuladas por threads concorrentes. O projeto expõe a *race condition* clássica do saldo perdido, corrige-a com sincronização e garante que o saldo final bata exatamente com a soma esperada das operações, mesmo sob carga pesada.

---

## 🔒 Concorrência: regras do jogo

1. **Depósito e saque** usam `synchronized` (ou lock equivalente) no objeto `Conta`.
2. **Transferência** envolve duas contas, então as duas são bloqueadas sempre na mesma ordem (por exemplo, pelo menor ID primeiro). Assim, duas transferências em sentidos opostos nunca se travam uma à outra.
3. **Nenhum lock é mantido enquanto se espera o usuário** (confirmação, senha). Operações que dependem de confirmação ficam pendentes e só entram na seção crítica depois de confirmadas.
4. **Persistência atômica:** débito e crédito de uma transferência são gravados na mesma transação JDBC. Ou os dois persistem, ou nenhum.
5. **O saldo final de uma simulação é sempre verificável:** `saldo inicial + depósitos − saques ± transferências`.

---

## ✨ Funcionalidades

### 👤 Contas e clientes

- **Tipos de conta:** `ContaCorrente` e `ContaPoupanca` estendem `Conta`, cada uma com regras próprias (herança e polimorfismo).
- **Cheque especial:** a conta corrente pode ficar negativa até um limite configurável.
- **Cliente com várias contas:** um cliente pode ter N contas, com consulta de saldo consolidado.
- **Bloqueio e encerramento de conta:** conta bloqueada recusa operações; o encerramento só é permitido com saldo zerado.

### 💸 Operações e regras de negócio

- **Tarifa por operação de crédito:** cobra uma taxa em operações que usam crédito (como o uso do limite do cheque especial), registrada como uma `Transacao` própria.
- **Rendimento da poupança:** um agendador aplica juros periodicamente, concorrendo com as demais operações.
- **Limite diário de saque:** soma os saques do dia e recusa o que ultrapassar o limite.
- **Estorno de transação:** reverte uma operação mantendo o histórico, sem apagar o registro original.
- **Transferência agendada:** programa uma transferência para um horário futuro, executada em thread separada.
- **Protocolo único por operação:** cada transação recebe um identificador único (UUID), usado em comprovantes e na detecção de duplicidade.

### 🛡️ Segurança

- **Limite de tentativas de login:** após um número de erros seguidos, a conta é bloqueada. A senha/PIN é armazenada como hash com salt.
- **Autenticação reforçada para valores altos:** operações acima de um limite configurável exigem uma senha de transação adicional. Sem ela, a operação é recusada. O comportamento é definido por uma política (`PoliticaDeValorAlto`, padrão *Strategy*), que pode apenas avisar ou exigir senha.
- **Detecção de fraude:** sinaliza padrões suspeitos, como muitas operações em poucos segundos ou valores fora do comum.
- **Alerta de duplicidade de operações:** identifica a mesma operação enviada mais de uma vez e evita aplicá-la duas vezes.

### 🧵 Concorrência e desempenho

- **Relatório de desempenho da simulação:** mede tempo total, operações por segundo e quantidade de falhas (por exemplo, saldo insuficiente).
- **Demonstração controlada de deadlock:** provoca o deadlock de propósito (ordem de bloqueio invertida), detecta-o e depois mostra a versão corrigida. Serve de base para o relatório "antes e depois".
- **Transferência atômica no banco:** `commit`/`rollback` JDBC garantem que débito e crédito persistam juntos.

### 📄 Extrato e arquivos

- **Filtro de extrato:** consulta por período, tipo de transação ou faixa de valor.
- **Exportação em outros formatos:** além de `.txt`, o extrato pode ser exportado em CSV e JSON.
- **Importação de operações via arquivo:** lê um CSV com operações, executa em lote e gera um relatório de sucessos e falhas.

### 🗓️ Planejamento financeiro e avisos

- **Lembrete de pagamento mensal:** cadastra pagamentos recorrentes e avisa quando estiverem próximos.
- **Planejamento de gastos:** define limites por categoria de transação e compara com o que foi gasto.
- **Definir objetivos:** metas de economia (por exemplo, juntar um valor até uma data), com acompanhamento do progresso.
- **Sistema de notificações:** alertas (console e/ou arquivo de log) para saldo baixo, valor alto, fraude suspeita, lembretes e metas atingidas (padrão *Observer*).

### 💠 Pix, cartões virtuais e painel
- **Pix:** chaves CPF, e-mail, celular e aleatória (até 5 por conta); envio por chave com confirmação do destinatário (nome mascarado).
- **Cartões virtuais:** criar, bloquear/desbloquear, limite mensal, ver dados com a senha de transação, cancelar e compra simulada.
- **Início (dashboard):** gastos do mês por categoria, saldo dos últimos 30 dias, entradas x saídas e últimas transações.
- **Comprovante** de qualquer transação, exportável em **TXT e PDF**.
- **Sessão por inatividade:** 5 min sem uso encerram a sessão (aviso 30 s antes, com "Continuar conectado").

### 🖥️ Interface

- **"Ver como app":** botão no cabeçalho que abre uma janela em formato de celular (390×844) com as telas do app do cliente — Início, Pix, Cartões, Extrato e Perfil — funcionando com os mesmos dados do desktop.
- **Menu interativo no console:** criar conta, operar, consultar extrato, exportar, agendar e rodar a simulação sem mexer no código.

---

## ▶️ Como executar

O sistema tem **interface gráfica** (janelas, botões, tabelas e gráfico). Requisito: **JDK 17 ou mais novo**. O banco (H2) é embutido: não há nada para instalar.
Os dados (contas, extratos, log de notificações) ficam em `<sua pasta de usuário>/SistemaBancario`.

### Opção A: gerar o `.exe` (Windows)

1. Dê dois cliques em **`gerar-exe.bat`** (usa o JDK que você já tem; baixa o H2 só na primeira vez).
2. Quando terminar, abra **`dist\SistemaBancario\SistemaBancario.exe`**.
3. Para levar para outro computador, copie a pasta inteira `dist\SistemaBancario` (o Java vai junto: não precisa estar instalado lá).

### Opção B: pelo VS Code

Abra `src/main/java/app/Main.java` e use **Run** (ou F5). A janela do sistema abre sozinha.

### Opção C: com Maven (se tiver instalado)

```bash
mvn test                              # roda os testes (inclui os de concorrência)
mvn package                           # gera target/sistema-bancario.jar
java -jar target/sistema-bancario.jar # abre a interface gráfica
```

### Outros modos

```bash
java -jar sistema-bancario.jar --console     # menu de texto, no terminal
java -jar sistema-bancario.jar --relatorio   # gera o relatório "antes e depois" em docs/
```

## 🎨 Identidade visual (JY Bank)

Visual **sóbrio, em cores sólidas** (sem degradês e sem cores vivas), igual no desktop e no "Ver como app":

| | Claro | Escuro |
|---|---|---|
| Fundo / superfície | `#F4F3F0` / `#FFFFFF` | `#16181A` / `#202326` |
| Texto / secundário | `#1E2124` / `#5F6368` | `#ECEBE8` / `#A7ABAD` |
| Borda | `#DAD8D2` | `#33373B` |
| Destaque (verde-escuro) | `#2F5D4E` | `#3B6A5A` (texto `#8FB8A8`) |
| Cabeçalho, cartão virtual | grafite `#23272A` | grafite `#23272A` |
| Sucesso · erro · alerta | `#356B4C` · `#A23B33` · `#94512A` | `#86BC97` · `#E3928A` · `#D9A27A` |

Gráficos usam só verdes e cinzas. Todo texto tem contraste **AA (4,5:1)** nos dois temas, conferido por teste automático.
O **monograma JY** (quadrado grafite, letras claras e traço verde) é gerado por código em `scripts/GerarIcones.java`
(ícones da janela, logo e `assets/icone.ico` do `.exe`). Fonte **Roboto** embutida (licença Apache 2.0).
Os tokens de design ficam em `src/main/java/gui/ds/Tokens.java`; as decisões estão em `DECISOES.md` (Q15).

## 🖼️ Telas e perfis

Ao abrir o programa aparece a **tela inicial**, onde se escolhe o perfil:

| Perfil | O que faz |
|---|---|
| **Cliente** | Vê uma **introdução** de como funcionam conta corrente, poupança e segurança; depois escolhe **abrir uma conta** (nome, tipo, saldo inicial, PIN e senha de transação) ou **entrar** com número da conta e PIN. Só consegue criar e acessar contas. |
| **Administrador** | Exige **senha**. No primeiro acesso o sistema pede para definir a senha (mínimo 6 caracteres, guardada só como hash com salt). Depois do erro 5 vezes seguidas o acesso fica bloqueado por 30 s. |

**Área do administrador** (menu lateral, uma seção por assunto): Visão geral · Clientes e contas · Alertas e segurança · Simulação concorrente · Importar operações · Rendimento da poupança · Configurações.

**Conta do cliente** (menu lateral): Início · Pix · Cartões · Operações · Extrato (filtros, estorno, exportação) · Agendamentos · Planejamento (lembretes, limites, objetivos) · Minhas contas · Notificações. Dá para **abrir a mesma conta em duas janelas** e operar nas duas ao mesmo tempo.

**Tema claro e escuro:** botão no cabeçalho de qualquer janela (e em Configurações). A escolha fica salva para a próxima abertura.

**Mensagens:** todas dizem o que aconteceu com números e o próximo passo (ex.: saldo insuficiente informa saldo, cheque especial, quanto falta e o maior valor possível; limite diário informa quanto já foi sacado e quanto resta; duplicidade informa em quantos segundos repetir).

Os avisos do sistema (fraude, saldo baixo, meta atingida…) aparecem como cartões no canto da tela. Capturas em `docs/telas/`.

## 🗂️ Estrutura

| Pacote | O que tem |
|---|---|
| `domain` | `Conta`, `ContaCorrente`, `ContaPoupanca`, `Cliente`, `Transacao` (imutável), `BancoException` — sem threads e sem SQL |
| `persistence` | `ContaRepository`, `TransacaoRepository`, `ClienteRepository` (JDBC), `RegistroOperacoesJdbc` (commit/rollback) |
| `servico` | `BancoService` (casos de uso), `PixService`, `CartaoService`, `DashboardService`, `ComprovanteService`, `SessaoCliente`, `AgendadorDeTarefas` (transferências agendadas e rendimento) |
| `seguranca` | `Credencial` (hash + salt), `PoliticaDeValorAlto` (*Strategy*), detectores de fraude e duplicidade |
| `notificacao` | `Notificador` + observadores de console, arquivo e histórico (*Observer*) |
| `planejamento` | limites de gasto, objetivos, lembretes mensais |
| `arquivo` | exportação (TXT/CSV/JSON) e importação de operações |
| `simulacao` | `OperacaoBancariaThread`, `SimulacaoConcorrente`, `ContaInsegura` (race condition de propósito), `DemonstracaoDeadlock` |
| `gui.ds` | sistema de design: tokens, tema, ícones vetoriais, cartões, botões, campos e gráficos |
| `gui.mobile` | janela "Ver como app" (celular) e as telas do app |
| `gui` | interface gráfica (Swing): `JanelaPrincipal`, `TelaInicio`, `TelaUsuario`, `TelaAdmin` (+ seções), `PainelConta`, `PainelExtrato`, tema claro/escuro em `Ui`… |
| `app` | `Main`, `MenuPrincipal` (modo texto), `Aplicacao` (liga as peças) |

## 📦 Entregáveis da disciplina

- **Código-fonte** organizado em `domain`, `persistence`, `simulacao` e `app` (mais os pacotes de apoio acima): `src/main/java`
- **Script de criação das tabelas:** `src/main/resources/schema.sql` (também executado automaticamente na inicialização)
- **Relatório "antes e depois":** `docs/RELATORIO.md` (log completo em `docs/relatorio_antes_depois.txt`)
- **Extrato exportado de exemplo:** `docs/extrato_exemplo.txt`
- **Capturas das telas:** `docs/telas/`
- **Relatório do que falta fazer:** `docs/RELATORIO_PENDENCIAS.md`
- **Testes JUnit:** `src/test/java` (110 testes, incluindo concorrência, Pix, cartões, comprovante, sessão, contraste do tema e montagem das telas do desktop e do app nos dois temas). Sem Maven: `scripts\testar.ps1` (Windows) ou `bash scripts/testar.sh` (Linux)

## 📥 Formato do CSV de importação

```
chave;tipo;conta;destino;valor[;senhaTransacao]
op-001;DEPOSITO;1;;150,00
op-002;TRANSFERENCIA;1;2;100,00
```

A `chave` identifica a operação: importar o mesmo arquivo de novo não aplica nada duas vezes (as linhas já processadas aparecem como duplicadas no relatório). Veja `operacoes_exemplo.csv`.

## ⚠️ Limites conhecidos

- Limites de gasto, objetivos, lembretes e agendamentos ficam **em memória** (valem enquanto o programa está aberto). Contas, clientes e transações são persistidos.
- A detecção de duplicidade também é em memória: ela protege contra reenvio durante a execução, não entre execuções.
