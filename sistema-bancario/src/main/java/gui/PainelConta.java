package gui;

import app.Aplicacao;
import arquivo.ExportadorExtrato;
import arquivo.ExportadorExtrato.Formato;
import config.Configuracao;
import domain.BancoException;
import domain.Conta;
import domain.FiltroExtrato;
import domain.TipoTransacao;
import domain.Transacao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import notificacao.Notificacao;
import planejamento.LembretePagamento;
import planejamento.Objetivo;
import planejamento.PlanejamentoService.LinhaGasto;
import servico.AgendadorDeTarefas.TransferenciaAgendada;
import servico.Mensagens;
import util.Dinheiro;

/** Tudo o que se faz dentro de uma conta: operações, extrato, estorno, exportação, agendamentos, planejamento e avisos. */
class PainelConta extends JPanel {
    private final Aplicacao app;
    private final Conta conta;
    private final Timer relogio;
    private final JLabel mensagem = Ui.mensagem();

    // cabeçalho
    private final JLabel titulo = new JLabel();
    private final JLabel saldo = new JLabel();
    private final JLabel detalhes = new JLabel();

    // operações
    private final JTextField depositoValor = new JTextField(10);
    private final JTextField saqueValor = new JTextField(10);
    private final JTextField transfDestino = new JTextField(10);
    private final JTextField transfValor = new JTextField(10);

    // extrato (componente compartilhado)
    private final PainelExtrato extrato;

    // agendamentos
    private final JTextField agendaDestino = new JTextField(10);
    private final JTextField agendaValor = new JTextField(10);
    private final JSpinner agendaQuando = new JSpinner(new SpinnerDateModel(new Date(System.currentTimeMillis() + 30_000), null, null, Calendar.SECOND));
    private final DefaultTableModel modeloAgenda = Ui.modelo("Quando", "Destino", "Valor", "Situação", "Detalhe");
    private String assinaturaAgenda = "";

    // planejamento
    private final JTextField lembreteDescricao = new JTextField(12);
    private final JTextField lembreteValor = new JTextField(8);
    private final JSpinner lembreteDia = new JSpinner(new SpinnerNumberModel(10, 1, 31, 1));
    private final DefaultTableModel modeloLembretes = Ui.modelo("Descrição", "Valor", "Dia do mês", "Próximo vencimento");
    private final JComboBox<TipoTransacao> limiteCategoria = new JComboBox<>(
            new TipoTransacao[] {TipoTransacao.SAQUE, TipoTransacao.TRANSFERENCIA_ENVIADA, TipoTransacao.TARIFA});
    private final JTextField limiteValor = new JTextField(10);
    private final DefaultTableModel modeloLimites = Ui.modelo("Categoria", "Limite do mês", "Gasto no mês", "Uso do limite");
    private final JTextField objetivoNome = new JTextField(12);
    private final JTextField objetivoValor = new JTextField(8);
    private final JSpinner objetivoPrazo = new JSpinner(new SpinnerDateModel(
            Date.from(LocalDate.now().plusMonths(6).atStartOfDay(ZoneId.systemDefault()).toInstant()), null, null, Calendar.DAY_OF_MONTH));
    private final DefaultTableModel modeloObjetivos = Ui.modelo("Objetivo", "Meta", "Prazo", "Juntado", "Progresso");

    // notificações
    private final DefaultTableModel modeloNotificacoes = Ui.modelo("Hora", "Tipo", "Mensagem");
    private int notificacoesVistas = -1;

    private final JTabbedPane abas = new JTabbedPane();
    private final JComponent acoesCabecalho;
    private final DefaultTableModel modeloContas = Ui.modelo("Conta", "Tipo", "Situação", "Saldo");
    private final JLabel consolidado = new JLabel(" ");
    private final JComboBox<String> novaTipo = new JComboBox<>(new String[] {"Conta corrente", "Conta poupança"});
    private final JTextField novaSaldo = new JTextField("0,00", 10);
    private final javax.swing.JPasswordField novaPin = new javax.swing.JPasswordField(10);
    private final javax.swing.JPasswordField novaSenha = new javax.swing.JPasswordField(10);

    PainelConta(Aplicacao app, Conta conta) { this(app, conta, null, 0); }

    /**
     * @param acoesCabecalho botões opcionais mostrados no canto do cabeçalho (ex.: "Abrir em outra janela")
     * @param abaInicial     aba a mostrar (usado ao reconstruir a tela depois de trocar o tema)
     */
    PainelConta(Aplicacao app, Conta conta, JComponent acoesCabecalho, int abaInicial) {
        super(new BorderLayout());
        this.app = app;
        this.conta = conta;
        this.acoesCabecalho = acoesCabecalho;
        setOpaque(false);

        agendaQuando.setEditor(new JSpinner.DateEditor(agendaQuando, "dd/MM/yyyy HH:mm:ss"));
        objetivoPrazo.setEditor(new JSpinner.DateEditor(objetivoPrazo, "dd/MM/yyyy"));
        limiteCategoria.setRenderer(Ui.RENDERIZADOR_TIPO);
        extrato = new PainelExtrato(app, conta, true, this::aposOperacao);

        add(criarCabecalho(), BorderLayout.NORTH);
        abas.addTab("Operações", abaOperacoes());
        abas.addTab("Extrato", extrato);
        abas.addTab("Agendamentos", abaAgendamentos());
        abas.addTab("Planejamento", abaPlanejamento());
        abas.addTab("Minhas contas", abaMinhasContas());
        abas.addTab("Notificações", abaNotificacoes());
        abas.addChangeListener(e -> {
            if (abas.getSelectedIndex() == 3) recarregarLimites();
            if (abas.getSelectedIndex() == 4) recarregarContas();
        });
        abas.setSelectedIndex(Math.max(0, Math.min(abaInicial, abas.getTabCount() - 1)));
        add(abas, BorderLayout.CENTER);
        add(mensagem, BorderLayout.SOUTH);

        atualizarRapido();
        recarregarLembretes();
        relogio = new Timer(1000, e -> atualizarRapido());
        relogio.start();
    }

    /** Índice da aba aberta (para voltar à mesma aba depois de reconstruir a tela). */
    int abaSelecionada() { return abas.getSelectedIndex(); }

    void parar() { relogio.stop(); }

    // ================================================================== cabeçalho

    private JPanel criarCabecalho() {
        PainelGradiente p = new PainelGradiente(new BorderLayout(0, 2), Ui.NOITE, Ui.ROXO_PROFUNDO);
        p.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        titulo.setForeground(Ui.CIANO);
        titulo.setFont(Ui.fonte(Font.BOLD, 14));
        saldo.setFont(Ui.fonte(Font.BOLD, 38));
        detalhes.setForeground(new Color(0xD4D2F5));
        detalhes.setFont(Ui.fonte(Font.PLAIN, 13));
        JPanel linhaTitulo = new JPanel(new BorderLayout());
        linhaTitulo.setOpaque(false);
        linhaTitulo.add(titulo, BorderLayout.CENTER);
        if (acoesCabecalho != null) linhaTitulo.add(acoesCabecalho, BorderLayout.EAST);
        p.add(linhaTitulo, BorderLayout.NORTH);
        p.add(saldo, BorderLayout.CENTER);
        p.add(detalhes, BorderLayout.SOUTH);
        return p;
    }

    /** Atualiza o que vive só em memória (barato): cabeçalho, agendamentos, objetivos e notificações. */
    private void atualizarRapido() {
        BigDecimal s = conta.getSaldo();
        titulo.setText("Conta #" + conta.getId() + "  ·  " + (conta.tipo().equals("POUPANCA") ? "Poupança" : "Corrente")
                + "  ·  " + conta.getStatus());
        saldo.setText(Dinheiro.formatar(s));
        saldo.setForeground(s.signum() < 0 ? new Color(0xFF9DB0) : Color.WHITE);
        detalhes.setText("Disponível para uso: " + Dinheiro.formatar(conta.saldoDisponivel())
                + (conta.limiteChequeEspecial().signum() > 0 ? "  (cheque especial de " + Dinheiro.formatar(conta.limiteChequeEspecial()) + ")" : "")
                + "   ·   Limite diário de saque: " + Dinheiro.formatar(conta.getLimiteDiarioSaque()));
        recarregarAgendamentos();
        recarregarObjetivos();
        recarregarNotificacoes();
    }

    /** Depois de uma operação que mexeu no saldo: recarrega também o que vem do banco. */
    private void aposOperacao() {
        atualizarRapido();
        extrato.recarregar();
        recarregarLimites();
        if (abas.getSelectedIndex() == 4) recarregarContas();
    }

    private void sucesso(String texto) { Ui.definirMensagem(mensagem, texto, true); }

    private void falha(Throwable causa) {
        Ui.definirMensagem(mensagem, Ui.mensagem(causa), false);
        Ui.erro(this, Ui.mensagem(causa));
    }

    /** Valores altos exigem a senha de transação: ela é pedida AQUI, antes de a operação tocar na conta (nenhum lock espera o usuário). */
    private String senhaSeNecessario(BigDecimal valor, boolean[] cancelou) {
        if (!app.banco.exigeSenhaReforcada(valor)) return null;
        String senha = Ui.pedirSenha(this, "Valor alto (" + Dinheiro.formatar(valor) + "). Digite a senha de transação:");
        if (senha == null) cancelou[0] = true;
        return senha;
    }

    // ================================================================== operações

    private JPanel abaOperacoes() {
        JPanel linha = new JPanel(new GridLayout(1, 3, 14, 0));
        linha.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        linha.add(Ui.cartao("Depósito", Ui.formulario("Valor (R$)", depositoValor), Ui.botao("Depositar", this::depositar)));
        linha.add(Ui.cartao("Saque", Ui.formulario("Valor (R$)", saqueValor), Ui.botao("Sacar", this::sacar)));
        linha.add(Ui.cartao("Transferência", Ui.formulario("Conta de destino", transfDestino, "Valor (R$)", transfValor),
                Ui.botao("Transferir", this::transferir)));
        JPanel p = new JPanel(new BorderLayout());
        JPanel topo = new JPanel(new BorderLayout());
        topo.add(linha, BorderLayout.NORTH);
        JLabel dica = new JLabel("<html>Operações a partir de <b>" + Dinheiro.formatar(Configuracao.LIMITE_VALOR_ALTO)
                + "</b> pedem a senha de transação.<br>Abra a mesma conta em duas janelas e opere nas duas ao mesmo tempo: o saldo continua exato.</html>");
        dica.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        dica.setForeground(Ui.TEXTO_SUAVE);
        topo.add(dica, BorderLayout.CENTER);
        p.add(topo, BorderLayout.NORTH);
        return p;
    }

    private void depositar() {
        BigDecimal v = Ui.lerValor(depositoValor, "Valor do depósito");
        Ui.executar(this, () -> Mensagens.deposito(conta, app.banco.depositar(conta.getId(), v)), texto -> {
            depositoValor.setText("");
            sucesso(texto);
            aposOperacao();
        }, this::falha);
    }

    private void sacar() {
        BigDecimal v = Ui.lerValor(saqueValor, "Valor do saque");
        boolean[] cancelou = {false};
        String senha = senhaSeNecessario(v, cancelou);
        if (cancelou[0]) return;
        Ui.executar(this, () -> Mensagens.saque(app.banco, conta, app.banco.sacar(conta.getId(), v, senha)), texto -> {
            saqueValor.setText("");
            sucesso(texto);
            aposOperacao();
        }, this::falha);
    }

    private void transferir() {
        int destino = Ui.lerInteiro(transfDestino, "Conta de destino");
        BigDecimal v = Ui.lerValor(transfValor, "Valor da transferência");
        boolean[] cancelou = {false};
        String senha = senhaSeNecessario(v, cancelou);
        if (cancelou[0]) return;
        Ui.executar(this, () -> Mensagens.transferencia(app.banco, conta, destino, app.banco.transferir(conta.getId(), destino, v, senha)), texto -> {
            transfValor.setText("");
            sucesso(texto);
            aposOperacao();
        }, this::falha);
    }

    // ================================================================== agendamentos

    private JPanel abaAgendamentos() {
        JPanel form = Ui.formulario("Conta de destino", agendaDestino, "Valor (R$)", agendaValor, "Executar em", agendaQuando);
        JPanel cartao = Ui.cartao("Agendar transferência (executada em outra thread, no horário escolhido)", form,
                Ui.botao("Agendar", this::agendar));
        JTable tabela = Ui.tabela(modeloAgenda);
        tabela.getColumnModel().getColumn(4).setPreferredWidth(350);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 0, 14));
        p.add(cartao, BorderLayout.NORTH);
        p.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return p;
    }

    private void agendar() {
        int destino = Ui.lerInteiro(agendaDestino, "Conta de destino");
        BigDecimal v = Ui.lerValor(agendaValor, "Valor");
        LocalDateTime quando = LocalDateTime.ofInstant(((Date) agendaQuando.getValue()).toInstant(), ZoneId.systemDefault());
        boolean[] cancelou = {false};
        String senha = senhaSeNecessario(v, cancelou);
        if (cancelou[0]) return;
        Ui.executar(this, () -> app.agendador.agendarTransferencia(conta.getId(), destino, v, quando, senha), ag -> {
            agendaValor.setText("");
            sucesso("Transferência de " + Dinheiro.formatar(v) + " para a conta #" + destino + " agendada para "
                    + ag.getExecutarEm().format(Ui.DATA_HORA) + ". Ela será executada sozinha nesse horário, em segundo plano.");
            recarregarAgendamentos();
        }, this::falha);
    }

    private void recarregarAgendamentos() {
        List<TransferenciaAgendada> lista = app.agendador.listarAgendamentos(conta.getId());
        String assinatura = lista.stream().map(a -> a.getId() + a.getStatus()).collect(Collectors.joining());
        if (assinatura.equals(assinaturaAgenda)) return;
        assinaturaAgenda = assinatura;
        modeloAgenda.setRowCount(0);
        for (TransferenciaAgendada a : lista) {
            modeloAgenda.addRow(new Object[] {a.getExecutarEm().format(Ui.DATA_HORA), "Conta #" + a.getDestinoId(),
                    Dinheiro.formatar(a.getValor()), switch (a.getStatus()) {
                        case AGENDADA -> "Aguardando";
                        case EXECUTADA -> "Executada";
                        case FALHOU -> "Falhou";
                    }, a.getDetalhe()});
        }
    }

    // ================================================================== planejamento

    private JTabbedPane abaPlanejamento() {
        JTabbedPane abas = new JTabbedPane(JTabbedPane.LEFT);
        abas.addTab("Lembretes", painelLembretes());
        abas.addTab("Limites de gasto", painelLimites());
        abas.addTab("Objetivos", painelObjetivos());
        return abas;
    }

    private JPanel painelLembretes() {
        JPanel form = Ui.formulario("Descrição", lembreteDescricao, "Valor (R$)", lembreteValor, "Vence todo dia", lembreteDia);
        JPanel cartao = Ui.cartao("Novo lembrete de pagamento mensal", form, Ui.botao("Cadastrar lembrete", () -> {
            String descricao = lembreteDescricao.getText();
            BigDecimal v = Ui.lerValor(lembreteValor, "Valor");
            int dia = (Integer) lembreteDia.getValue();
            app.planejamento.cadastrarLembrete(conta.getId(), descricao, v, dia);
            lembreteDescricao.setText("");
            lembreteValor.setText("");
            sucesso("Lembrete cadastrado. Você será avisado " + Configuracao.LEMBRETE_DIAS_ANTECEDENCIA + " dias antes do vencimento.");
            app.planejamento.verificarLembretes(conta.getId(), LocalDate.now());
            recarregarLembretes();
        }));
        return painelComTabela(cartao, modeloLembretes);
    }

    private void recarregarLembretes() {
        modeloLembretes.setRowCount(0);
        for (LembretePagamento l : app.planejamento.listarLembretes(conta.getId())) {
            modeloLembretes.addRow(new Object[] {l.getDescricao(), Dinheiro.formatar(l.getValor()), l.getDiaDoMes(),
                    l.proximoVencimento(LocalDate.now()).format(Ui.DATA)});
        }
    }

    private JPanel painelLimites() {
        JPanel form = Ui.formulario("Categoria", limiteCategoria, "Limite mensal (R$)", limiteValor);
        JPanel cartao = Ui.cartao("Definir limite de gasto do mês", form, Ui.botao("Definir limite", () -> {
            BigDecimal v = Ui.lerValor(limiteValor, "Limite mensal");
            app.planejamento.definirLimite(conta.getId(), (TipoTransacao) limiteCategoria.getSelectedItem(), v);
            limiteValor.setText("");
            sucesso("Limite definido. Você será avisado ao chegar em 80% e ao ultrapassar.");
            recarregarLimites();
        }));
        modeloLimites.setRowCount(0);
        JPanel p = painelComTabela(cartao, modeloLimites);
        JTable tabela = (JTable) ((JScrollPane) p.getComponent(1)).getViewport().getView();
        tabela.getColumnModel().getColumn(3).setCellRenderer(new BarraRenderer(true));
        return p;
    }

    private void recarregarLimites() {
        Ui.executar(this, () -> app.planejamento.relatorioDoMes(conta.getId()), linhas -> {
            modeloLimites.setRowCount(0);
            for (LinhaGasto l : linhas) {
                modeloLimites.addRow(new Object[] {Ui.nomeTipo(l.categoria()), Dinheiro.formatar(l.limite()), Dinheiro.formatar(l.gasto()),
                        l.percentual().intValue()});
            }
        }, causa -> { });
    }

    private JPanel painelObjetivos() {
        JPanel form = Ui.formulario("Objetivo", objetivoNome, "Quanto juntar (R$)", objetivoValor, "Prazo", objetivoPrazo);
        JPanel cartao = Ui.cartao("Novo objetivo de economia", form, Ui.botao("Criar objetivo", () -> {
            String nome = objetivoNome.getText();
            BigDecimal v = Ui.lerValor(objetivoValor, "Quanto juntar");
            LocalDate prazo = ((Date) objetivoPrazo.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            app.planejamento.criarObjetivo(conta, nome, v, prazo);
            objetivoNome.setText("");
            objetivoValor.setText("");
            sucesso("Objetivo criado. O progresso conta o quanto o saldo desta conta crescer a partir de agora.");
            recarregarObjetivos();
        }));
        JPanel p = painelComTabela(cartao, modeloObjetivos);
        JTable tabela = (JTable) ((JScrollPane) p.getComponent(1)).getViewport().getView();
        tabela.getColumnModel().getColumn(4).setCellRenderer(new BarraRenderer(false));
        tabela.getColumnModel().getColumn(0).setPreferredWidth(230);
        return p;
    }

    private void recarregarObjetivos() {
        List<Objetivo> lista = app.planejamento.listarObjetivos(conta.getId());
        BigDecimal saldoAtual = conta.getSaldo();
        modeloObjetivos.setRowCount(0);
        for (Objetivo o : lista) {
            modeloObjetivos.addRow(new Object[] {o.getNome() + (o.isAtingido() ? "  (atingido)" : ""), Dinheiro.formatar(o.getValorMeta()),
                    o.getPrazo().format(Ui.DATA), Dinheiro.formatar(o.economizado(saldoAtual)),
                    o.progressoPercentual(saldoAtual).intValue()});
        }
    }

    private static JPanel painelComTabela(JPanel formulario, DefaultTableModel modelo) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        p.add(formulario, BorderLayout.NORTH);
        p.add(new JScrollPane(Ui.tabela(modelo)), BorderLayout.CENTER);
        return p;
    }

    // ================================================================== minhas contas

    private JPanel abaMinhasContas() {
        JTable tabela = Ui.tabela(modeloContas);
        consolidado.setFont(Ui.fonte(Font.BOLD, 15));
        consolidado.setForeground(Ui.DESTAQUE);

        JPanel form = Ui.formulario("Tipo", novaTipo, "Saldo inicial (R$)", novaSaldo, "PIN (4 a 8 dígitos)", novaPin, "Senha de transação", novaSenha);
        JPanel cartao = Ui.cartao("Abrir outra conta no mesmo cadastro", form, Ui.botao("Abrir conta", this::abrirOutraConta));

        JPanel esquerda = new JPanel(new BorderLayout(0, 8));
        esquerda.setOpaque(false);
        JLabel intro = new JLabel("<html>Todas as contas do seu cadastro. Cada conta tem o próprio número, PIN e senha de transação.</html>");
        intro.setForeground(Ui.TEXTO_SUAVE);
        esquerda.add(intro, BorderLayout.NORTH);
        esquerda.add(new JScrollPane(tabela), BorderLayout.CENTER);
        esquerda.add(consolidado, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 0, 14));
        p.add(esquerda, BorderLayout.CENTER);
        JPanel direita = new JPanel(new BorderLayout());
        direita.setOpaque(false);
        direita.setPreferredSize(new java.awt.Dimension(360, 10));
        direita.add(cartao, BorderLayout.NORTH);
        p.add(direita, BorderLayout.EAST);
        recarregarContas();
        return p;
    }

    private void recarregarContas() {
        Ui.executar(this, () -> app.banco.contasDoCliente(conta.getClienteId()), lista -> {
            modeloContas.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            for (Conta c : lista) {
                modeloContas.addRow(new Object[] {"#" + c.getId() + (c.getId() == conta.getId() ? "  (esta conta)" : ""),
                        c.tipo().equals("POUPANCA") ? "Poupança" : "Corrente", c.getStatus().name(), Dinheiro.formatar(c.getSaldo())});
                total = total.add(c.getSaldo());
            }
            consolidado.setText("  Saldo consolidado (" + lista.size() + (lista.size() == 1 ? " conta" : " contas") + "): " + Dinheiro.formatar(total));
        }, causa -> { });
    }

    private void abrirOutraConta() {
        BigDecimal saldoInicial = Ui.lerValor(novaSaldo, "Saldo inicial");
        String tipo = novaTipo.getSelectedIndex() == 1 ? "POUPANCA" : "CORRENTE";
        String pin = new String(novaPin.getPassword());
        String senha = new String(novaSenha.getPassword());
        Ui.executar(this, () -> {
            Conta nova = app.banco.abrirConta(conta.getClienteId(), tipo, saldoInicial, pin, senha);
            return Mensagens.contaCriada(app.banco.obterCliente(conta.getClienteId()).getNome(), nova);
        }, texto -> {
            novaSaldo.setText("0,00");
            novaPin.setText("");
            novaSenha.setText("");
            sucesso(texto);
            recarregarContas();
        }, this::falha);
    }

    // ================================================================== notificações

    private JPanel abaNotificacoes() {
        JTable tabela = Ui.tabela(modeloNotificacoes);
        tabela.getColumnModel().getColumn(0).setMaxWidth(90);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(560);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        JLabel dica = new JLabel("Avisos de saldo baixo, valor alto, fraude suspeita, duplicidade, lembretes, limites e metas. "
                + "Também ficam no arquivo " + Configuracao.ARQUIVO_LOG);
        dica.setForeground(Ui.TEXTO_SUAVE);
        p.add(dica, BorderLayout.NORTH);
        p.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return p;
    }

    private void recarregarNotificacoes() {
        List<Notificacao> lista = app.historico.daConta(conta.getId());
        if (lista.size() == notificacoesVistas) return;
        notificacoesVistas = lista.size();
        modeloNotificacoes.setRowCount(0);
        for (int i = lista.size() - 1; i >= 0; i--) { // mais recentes primeiro
            Notificacao n = lista.get(i);
            modeloNotificacoes.addRow(new Object[] {n.dataHora().toLocalTime().withNano(0).toString(), n.tipo().rotulo(), n.mensagem()});
        }
    }
}
