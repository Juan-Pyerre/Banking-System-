package gui;

import app.Aplicacao;
import gui.ds.Avatar;
import gui.ds.Avisos;
import gui.ds.Botao;
import gui.ds.CampoTexto;
import gui.ds.CampoValor;
import gui.ds.Cartao;
import gui.ds.Icones;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;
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

    // menu lateral e cabeçalho
    private final JLabel saldo = new JLabel();
    private final JLabel tituloSecao = Textos.titulo(" ");
    private final CardLayout cartas = new CardLayout();
    private final JPanel palco = new JPanel(cartas);
    private final PainelMenuLateral menu;
    private final Map<String, JComponent> secoes = new LinkedHashMap<>();
    private final Map<String, String> titulos = new LinkedHashMap<>();
    private final PainelInicio inicio;
    private final PainelPix pix;
    private final PainelCartoes cartoes;
    private String secaoAtual = "inicio";

    // operações
    private final CampoValor depositoValor = new CampoValor();
    private final CampoValor saqueValor = new CampoValor();
    private final CampoTexto transfDestino = new CampoTexto("Número da conta de destino", Icones.Nome.PERFIL);
    private final CampoValor transfValor = new CampoValor();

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

    private final JComponent acoesCabecalho;
    private final DefaultTableModel modeloContas = Ui.modelo("Conta", "Tipo", "Situação", "Saldo");
    private final JLabel consolidado = new JLabel(" ");
    private final JComboBox<String> novaTipo = new JComboBox<>(new String[] {"Conta corrente", "Conta poupança"});
    private final JTextField novaSaldo = new JTextField("0,00", 10);
    private final javax.swing.JPasswordField novaPin = new javax.swing.JPasswordField(10);
    private final javax.swing.JPasswordField novaSenha = new javax.swing.JPasswordField(10);

    PainelConta(Aplicacao app, Conta conta) { this(app, conta, null, "inicio"); }

    /**
     * @param acoesCabecalho botões opcionais mostrados no canto superior (ex.: "Abrir em outra janela")
     * @param secaoInicial   seção a mostrar (usado ao reconstruir a tela depois de trocar o tema)
     */
    PainelConta(Aplicacao app, Conta conta, JComponent acoesCabecalho, String secaoInicial) {
        super(new BorderLayout());
        this.app = app;
        this.conta = conta;
        this.acoesCabecalho = acoesCabecalho;
        setOpaque(false);

        agendaQuando.setEditor(new JSpinner.DateEditor(agendaQuando, "dd/MM/yyyy HH:mm:ss"));
        objetivoPrazo.setEditor(new JSpinner.DateEditor(objetivoPrazo, "dd/MM/yyyy"));
        limiteCategoria.setRenderer(Ui.RENDERIZADOR_TIPO);
        extrato = new PainelExtrato(app, conta, true, this::aposOperacao);
        inicio = new PainelInicio(app, conta, this::irPara);
        pix = new PainelPix(app, conta, this::aposOperacao);
        cartoes = new PainelCartoes(app, conta, this::aposOperacao);

        menu = new PainelMenuLateral(this::irPara);
        menu.adicionar(cabecalhoMenu());
        menu.espaco(Tokens.ESP_3);
        secao("inicio", "Início", Icones.Nome.INICIO, inicio);
        secao("pix", "Pix", Icones.Nome.PIX, pix);
        secao("cartoes", "Cartões", Icones.Nome.CARTAO, cartoes);
        secao("operacoes", "Operações", Icones.Nome.CARTEIRA, abaOperacoes());
        secao("extrato", "Extrato", Icones.Nome.EXTRATO, extrato);
        secao("agenda", "Agendamentos", Icones.Nome.CALENDARIO, abaAgendamentos());
        secao("planejamento", "Planejamento", Icones.Nome.ALVO, abaPlanejamento());
        secao("contas", "Minhas contas", Icones.Nome.PERFIL, abaMinhasContas());
        secao("notificacoes", "Notificações", Icones.Nome.SINO, abaNotificacoes());

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_4, Tokens.ESP_5, Tokens.ESP_2, Tokens.ESP_5));
        topo.add(tituloSecao, BorderLayout.CENTER);
        if (acoesCabecalho != null) topo.add(acoesCabecalho, BorderLayout.EAST);
        palco.setOpaque(false);
        palco.setBorder(BorderFactory.createEmptyBorder(0, Tokens.ESP_5, 0, Tokens.ESP_3));
        JPanel direita = new JPanel(new BorderLayout());
        direita.setOpaque(false);
        direita.add(topo, BorderLayout.NORTH);
        direita.add(palco, BorderLayout.CENTER);
        direita.add(mensagem, BorderLayout.SOUTH);
        add(menu, BorderLayout.WEST);
        add(direita, BorderLayout.CENTER);

        irPara(secoes.containsKey(secaoInicial) ? secaoInicial : "inicio");
        atualizarRapido();
        recarregarLembretes();
        relogio = new Timer(1000, e -> atualizarRapido());
        relogio.start();
    }

    private void secao(String chave, String rotulo, Icones.Nome icone, JComponent conteudo) {
        menu.item(chave, rotulo, icone);
        secoes.put(chave, conteudo);
        titulos.put(chave, rotulo);
        palco.add(conteudo, chave);
    }

    /** Mostra uma seção pelo nome interno (inicio, pix, cartoes, operacoes, extrato, agenda, planejamento, contas, notificacoes). */
    void irPara(String chave) {
        if (!secoes.containsKey(chave)) return;
        secaoAtual = chave;
        cartas.show(palco, chave);
        menu.selecionar(chave);
        tituloSecao.setText(titulos.get(chave));
        JComponent c = secoes.get(chave);
        if (c instanceof Atualizavel a && !chave.equals("inicio")) a.atualizar();
        if (chave.equals("inicio")) inicio.atualizar();
        if (chave.equals("planejamento")) recarregarLimites();
        if (chave.equals("contas")) recarregarContas();
        if (chave.equals("extrato")) extrato.recarregar();
        mensagem.setText(" ");
    }

    /** Seção aberta (para voltar à mesma depois de reconstruir a tela). */
    String secaoSelecionada() { return secaoAtual; }

    void parar() { relogio.stop(); }

    // ================================================================== menu lateral

    private JPanel cabecalhoMenu() {
        String nome;
        try {
            nome = app.banco.obterCliente(conta.getClienteId()).getNome();
        } catch (RuntimeException e) {
            nome = "Cliente";
        }
        JPanel p = new JPanel(new BorderLayout(Tokens.ESP_3, 0)) {
            @Override public java.awt.Dimension getMaximumSize() { return new java.awt.Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_2, Tokens.ESP_2, 0, Tokens.ESP_2));
        p.add(new Avatar(nome, 40), BorderLayout.WEST);
        JPanel t = new JPanel(new BorderLayout());
        t.setOpaque(false);
        JLabel n = Textos.corpo(nome.length() > 18 ? nome.substring(0, 17) + "…" : nome);
        n.setFont(Tokens.fonte(Tokens.Tipo.CORPO_FORTE));
        n.setToolTipText(nome);
        t.add(n, BorderLayout.NORTH);
        saldo.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
        t.add(Textos.legenda("Conta #" + conta.getId() + "  ·  " + (conta.tipo().equals("POUPANCA") ? "Poupança" : "Corrente")), BorderLayout.CENTER);
        t.add(saldo, BorderLayout.SOUTH);
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    /** Atualiza o que vive só em memória (barato): saldo, agendamentos, objetivos e notificações. */
    private void atualizarRapido() {
        BigDecimal s = conta.getSaldo();
        saldo.setText(Dinheiro.formatar(s));
        saldo.setForeground(s.signum() < 0 ? Tokens.erro() : Tokens.sucesso());
        inicio.atualizarSaldo();
        recarregarAgendamentos();
        recarregarObjetivos();
        recarregarNotificacoes();
    }

    /** Depois de uma operação que mexeu no saldo: recarrega também o que vem do banco. */
    private void aposOperacao() {
        atualizarRapido();
        extrato.recarregar();
        recarregarLimites();
        if (secaoAtual.equals("contas")) recarregarContas();
        inicio.atualizar();
        cartoes.atualizar();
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
        JPanel linha = new JPanel(new GridLayout(1, 3, Tokens.ESP_4, 0));
        linha.setOpaque(false);
        linha.add(cartaoOperacao("Depósito", "Valor", depositoValor, Botao.primario("Depositar", this::depositar), depositoValor));
        linha.add(cartaoOperacao("Saque", "Valor", saqueValor, Botao.primario("Sacar", this::sacar), saqueValor));
        JPanel transf = new JPanel();
        transf.setOpaque(false);
        transf.setLayout(new javax.swing.BoxLayout(transf, javax.swing.BoxLayout.Y_AXIS));
        transf.add(rotuloCampo("Conta de destino", transfDestino));
        transf.add(javax.swing.Box.createVerticalStrut(Tokens.ESP_2));
        transf.add(rotuloCampo("Valor", transfValor));
        linha.add(cartaoOperacao("Transferência", null, transf, Botao.primario("Transferir", this::transferir), transfValor));
        depositoValor.campo().addActionListener(e -> depositar());
        saqueValor.campo().addActionListener(e -> sacar());
        transfDestino.campo().addActionListener(e -> transfValor.requestFocusInWindow());
        transfValor.campo().addActionListener(e -> transferir());

        JPanel p = new JPanel(new BorderLayout(0, Tokens.ESP_3));
        p.setOpaque(false);
        p.add(linha, BorderLayout.NORTH);
        JLabel dica = Textos.suave("<html>Operações a partir de <b>" + Dinheiro.formatar(Configuracao.LIMITE_VALOR_ALTO)
                + "</b> pedem a senha de transação.<br>Abra a mesma conta em duas janelas e opere nas duas ao mesmo tempo: o saldo continua exato.</html>");
        p.add(dica, BorderLayout.CENTER);
        JPanel envolve = new JPanel(new BorderLayout());
        envolve.setOpaque(false);
        envolve.add(p, BorderLayout.NORTH);
        return envolve;
    }

    private static JComponent rotuloCampo(String rotulo, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, Tokens.ESP_1));
        p.setOpaque(false);
        p.add(Textos.legenda(rotulo), BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    private JComponent cartaoOperacao(String titulo, String rotulo, JComponent conteudo, Botao botao, JComponent foco) {
        JPanel c = new JPanel(new BorderLayout(0, Tokens.ESP_3));
        c.setOpaque(false);
        c.add(rotulo == null ? conteudo : rotuloCampo(rotulo, conteudo), BorderLayout.NORTH);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.setOpaque(false);
        b.add(botao);
        c.add(b, BorderLayout.SOUTH);
        return new Cartao(titulo).comConteudo(c);
    }

    private void depositar() {
        BigDecimal v = depositoValor.valor();
        if (v == null || v.signum() <= 0) {
            depositoValor.erro("Digite o valor do depósito (maior que R$ 0,00).");
            return;
        }
        depositoValor.erro(null);
        Ui.executar(this, () -> {
            Transacao t = app.banco.depositar(conta.getId(), v);
            return new String[] {Mensagens.deposito(conta, t), t.protocolo()};
        }, r -> concluida(depositoValor, r), this::falha);
    }

    private void sacar() {
        BigDecimal v = saqueValor.valor();
        if (v == null || v.signum() <= 0) {
            saqueValor.erro("Digite o valor do saque (maior que R$ 0,00).");
            return;
        }
        saqueValor.erro(null);
        boolean[] cancelou = {false};
        String senha = senhaSeNecessario(v, cancelou);
        if (cancelou[0]) return;
        Ui.executar(this, () -> {
            Transacao t = app.banco.sacar(conta.getId(), v, senha);
            return new String[] {Mensagens.saque(app.banco, conta, t), t.protocolo()};
        }, r -> concluida(saqueValor, r), this::falha);
    }

    private void transferir() {
        int destino;
        try {
            destino = Ui.lerInteiro(transfDestino.campo(), "Conta de destino");
        } catch (RuntimeException e) {
            transfDestino.erro(Ui.mensagem(e));
            return;
        }
        transfDestino.erro(null);
        BigDecimal v = transfValor.valor();
        if (v == null || v.signum() <= 0) {
            transfValor.erro("Digite o valor da transferência (maior que R$ 0,00).");
            return;
        }
        transfValor.erro(null);
        boolean[] cancelou = {false};
        String senha = senhaSeNecessario(v, cancelou);
        if (cancelou[0]) return;
        Ui.executar(this, () -> {
            Transacao t = app.banco.transferir(conta.getId(), destino, v, senha);
            return new String[] {Mensagens.transferencia(app.banco, conta, destino, t), t.protocolo()};
        }, r -> concluida(transfValor, r), this::falha);
    }

    /** Depois de uma operação: limpa o campo, avisa, atualiza as telas e abre o comprovante. */
    private void concluida(CampoValor campo, String[] resultado) {
        campo.valor(null);
        sucesso(resultado[0]);
        Avisos.mostrar(this, "Operação concluída", resultado[0], Avisos.Tipo.SUCESSO);
        aposOperacao();
        DialogoComprovante.mostrar(this, app, resultado[1]);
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
        JTabbedPane abas = new JTabbedPane(JTabbedPane.TOP);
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
        PainelTabelas.dicaNasCelulas(tabela);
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
