# 04 — Telas: desktop, "Ver como app" e app celular (contrato 0.1.0)

## Ponto de encontro Front ↔ App
```java
package gui.mobile;
public final class JanelaCelular extends JWindow /* ou JFrame sem decoração */ {
    /** Abre (ou traz para frente) a janela do app. conta == null abre na tela de acesso do app. */
    public static JanelaCelular abrir(app.Aplicacao app, domain.Conta contaOuNull);
    public static boolean aberta();
    public static void fechar();
}
```
```java
package gui;
public final class MonitorInatividade {            // dono: Front; usado também pelo App
    /** Observa mouse/teclado dentro de 'raiz' (Toolkit AWTEventListener filtrado pela janela da raiz). */
    public MonitorInatividade(java.awt.Component raiz, servico.SessaoCliente sessao,
                              Runnable aoAvisar /* faltam 30 s */, Runnable aoExpirar);
    public void iniciar();                         // Swing Timer de 1 s
    public void parar();                           // obrigatório ao sair/fechar (sem vazamento de listener)
    public void continuar();                       // "Continuar conectado": registra atividade e some com o aviso
}
```

## Desktop (dono: jybank-front)
- **Cabeçalho** (`JanelaPrincipal`): logo, perfil atual, botão **"Ver como app"** (ícone `CELULAR`) sempre
  visível, botão de tema (ícone `SOL`/`LUA`) e sair. Dentro da conta, "Ver como app" chama
  `JanelaCelular.abrir(app, contaAtual)`; fora, `JanelaCelular.abrir(app, null)`.
- **Conta do cliente** (`PainelConta`): trocar as abas por **menu lateral** com ícones: Início, Pix, Cartões,
  Operações, Extrato, Agendamentos, Planejamento, Minhas contas, Notificações.
  - **Início** (`PainelInicio`): cartão de saldo em cor sólida de destaque (Q15) e botão olho para ocultar; ações rápidas;
    rosca de gastos por categoria do mês + legenda; linha da evolução do saldo (30 dias); entradas x saídas;
    últimas 5 transações (clicar abre o comprovante).
  - **Pix** (`PainelPix`): enviar (chave → consultar → confirmar destinatário → valor/mensagem → senha se
    preciso → comprovante); minhas chaves (cadastrar por tipo, copiar, remover com confirmação).
  - **Cartões** (`PainelCartoes`): `CartaoVisual` de cada cartão, criar (apelido + limite), bloquear/desbloquear
    (`Alternador`), alterar limite, ver dados (pede senha de transação), cancelar (confirmação dizendo que é
    definitivo), compra simulada, barra de uso do limite do mês.
  - **Comprovante** (`DialogoComprovante`): abre após toda operação bem-sucedida e pelo extrato (duplo clique ou
    botão); mostra o comprovante e exporta TXT/PDF dizendo o caminho do arquivo gravado.
  - **Sessão**: `MonitorInatividade` no painel da conta e na área do admin (Q7); ao expirar volta à tela de acesso
    com a mensagem de `SessaoCliente.mensagemExpirada()`.
- **Todas as telas** com o visual novo (`gui.ds`), inclusive Início, cliente, admin e as janelas.
- **Pendência 6:** Configurações sem cortar "Para que serve" e sem vão entre os cartões; Simulação com botões que
  quebram linha em janela menor; dica (tooltip) com a mensagem inteira nas tabelas de alertas; logo grande na
  tela inicial.
- Teclado: Enter confirma nos formulários; foco inicial no primeiro campo.

## App celular (dono: jybank-app, pacote `gui.mobile`)
- `JanelaCelular`: moldura desenhada de smartphone (cantos ~48 px, borda escura, ilha/notch, barra de status com
  hora real e bateria), área útil **390 × 844**, arrastável pela moldura, botão fechar discreto fora da tela.
  Reduz proporcionalmente se a tela do PC for baixa (Q9). Segue `Tema` (ouvir/pararDeOuvir).
- Navegação: pilha de telas com animação curta de deslizar (≤ 200 ms) e **barra de abas inferior** com 5 abas:
  Início, Pix, Cartões, Extrato, Perfil (ícones de `Icones`).
- Telas mínimas:
  1. **Acesso**: número da conta + PIN com teclado numérico na tela; mensagens do `BancoService` (tentativas etc.).
  2. **Início**: saudação com nome, saldo (ocultável), ações rápidas (Pix, Transferir, Depositar, Cartões),
     mini-gráfico de gastos do mês, últimas transações.
  3. **Pix**: enviar por chave (fluxo em passos: chave → confirmar destinatário → valor → senha se preciso →
     comprovante), minhas chaves (cadastrar/copiar/remover).
  4. **Transferir** e **Depositar** (a partir das ações rápidas), com comprovante.
  5. **Cartões**: carrossel de `CartaoVisual`, bloquear (`Alternador`), limite, ver dados (senha), criar cartão.
  6. **Extrato**: lista agrupada por dia, chips de filtro (Tudo, Entradas, Saídas, Pix, Cartão), toque abre
     comprovante.
  7. **Comprovante**: dados + exportar PDF (mostra onde gravou).
  8. **Perfil**: dados da conta, tema claro/escuro (`Alternador` → `Tema.alternar()`), sair.
- Diálogos dentro da moldura (folha inferior / "bottom sheet"), nunca `JOptionPane` solto na tela do PC.
- Sessão: `MonitorInatividade` com aviso em folha inferior; ao expirar volta para Acesso com a mensagem.
- Teste (**T** `gui/mobile`): montar `JanelaCelular` com conta e sem conta, nos dois temas, e navegar pelas 5 abas.
