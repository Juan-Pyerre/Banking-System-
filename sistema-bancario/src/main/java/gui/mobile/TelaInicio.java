package gui.mobile;

import domain.Conta;
import domain.Transacao;
import gui.ds.AcaoRapida;
import gui.ds.Avatar;
import gui.ds.GraficoLinha;
import gui.ds.GraficoRosca;
import gui.ds.Icones;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import servico.GastoCategoria;
import servico.ResumoMes;
import servico.SaldoDoDia;

/** Início: saudação, saldo, ações rápidas, gastos do mês e últimas transações. */
final class TelaInicio extends Tela {
    private record Dados(List<GastoCategoria> gastos, ResumoMes resumo, List<SaldoDoDia> evolucao, List<Transacao> ultimas) { }

    private final Coluna col = new Coluna();
    private final CartaoSaldo saldo;
    private final JPanel dinamico = new JPanel();
    private boolean carregado;

    TelaInicio(AppCelular app) {
        super(app);
        saldo = new CartaoSaldo();
        col.setBorder(BorderFactory.createEmptyBorder(4, 24, 24, 24));

        col.add(Tela.esticar(saudacao()));
        col.add(Tela.espaco(16));
        saldo.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(saldo);
        col.add(Tela.espaco(18));
        col.add(Tela.esticar(acoes()));
        col.add(Tela.espaco(10));

        dinamico.setOpaque(false);
        dinamico.setLayout(new BoxLayout(dinamico, BoxLayout.Y_AXIS));
        dinamico.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(dinamico);
        add(Tela.rolagem(col), BorderLayout.CENTER);
        dinamico.add(Tela.esticar(Rotulo.suave("Carregando seus dados…")));
    }

    private JComponent saudacao() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        String nome = app.nomeDoCliente();
        p.add(new Avatar(nome, 46), BorderLayout.WEST);
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(Box.vertical());
        Rotulo ola = Rotulo.suave(saudacaoDoDia() + ",");
        ola.setAlignmentX(LEFT_ALIGNMENT);
        Rotulo n = new Rotulo(primeiroNome(nome), 20, true, Cores::texto);
        n.setAlignmentX(LEFT_ALIGNMENT);
        t.add(ola);
        t.add(n);
        t.add(Box.vertical());
        p.add(t, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return p;
    }

    static String primeiroNome(String nome) {
        String s = nome == null ? "" : nome.trim();
        int i = s.indexOf(' ');
        return i > 0 ? s.substring(0, i) : s;
    }

    private static String saudacaoDoDia() {
        int h = java.time.LocalTime.now().getHour();
        return h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite";
    }

    private JComponent acoes() {
        JPanel p = new JPanel(new GridLayout(1, 4, 6, 0));
        p.setOpaque(false);
        p.add(new AcaoRapida(Icones.Nome.PIX, "Pix", () -> app.abrirAba(Aba.PIX)));
        p.add(new AcaoRapida(Icones.Nome.TRANSFERIR, "Transferir", () -> app.empilhar(new TelaTransferir(app))));
        p.add(new AcaoRapida(Icones.Nome.DEPOSITO, "Depositar", () -> app.empilhar(new TelaDepositar(app))));
        p.add(new AcaoRapida(Icones.Nome.CARTAO, "Cartões", () -> app.abrirAba(Aba.CARTOES)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        return p;
    }

    @Override boolean atualizaAoVoltar() { return true; }

    /** As cores do gráfico de gastos são definidas na montagem. */
    @Override void aoTema() { aoMostrar(); }

    @Override void aoMostrar() {
        saldo.atualizar();
        Conta c = app.conta();
        if (c == null) return;
        int id = c.getId();
        app.executar(() -> {
            YearMonth mes = YearMonth.now();
            return new Dados(app.app.dashboard.gastosPorCategoria(id, mes), app.app.dashboard.resumoDoMes(id, mes),
                    app.app.dashboard.evolucaoSaldo(id, 30), app.app.dashboard.ultimasTransacoes(id, 5));
        }, this::montar, m -> {
            dinamico.removeAll();
            dinamico.add(Tela.esticar(Rotulo.suave(Rotulo.html(m, 330))));
            dinamico.revalidate();
        });
    }

    private void montar(Dados d) {
        carregado = true;
        saldo.atualizar();
        dinamico.removeAll();
        YearMonth mes = YearMonth.now();
        String nomeMes = mes.getMonth().getDisplayName(TextStyle.FULL, Fmt.PT_BR);

        // gastos do mês
        Superficie gastos = cartao("Gastos de " + nomeMes);
        if (d.gastos().isEmpty()) {
            gastos.add(Tela.esticar(Rotulo.suave(Rotulo.html("Nenhum gasto neste mês ainda. Pix enviado, transferência, saque e compras no cartão aparecem aqui.", 290))));
        } else {
            GraficoRosca rosca = new GraficoRosca();
            Color[] cores = Tokens.categorias();
            List<GraficoRosca.Fatia> fatias = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < d.gastos().size(); i++) {
                GastoCategoria g = d.gastos().get(i);
                fatias.add(new GraficoRosca.Fatia(g.categoria().rotulo(), g.total().doubleValue(), cores[i % cores.length]));
                total = total.add(g.total());
            }
            rosca.dados(fatias);
            rosca.textoCentral("Total", Fmt.moeda(total));
            rosca.setPreferredSize(new Dimension(160, 160));
            JPanel linha = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            linha.setOpaque(false);
            linha.add(rosca);
            linha.setAlignmentX(Component.LEFT_ALIGNMENT);
            gastos.add(linha);
            gastos.add(Tela.espaco(8));
            JComponent leg = rosca.legenda();
            leg.setAlignmentX(Component.LEFT_ALIGNMENT);
            gastos.add(leg);
        }
        dinamico.add(gastos);
        dinamico.add(Tela.espaco(14));

        // entradas x saídas
        JPanel dois = new JPanel(new GridLayout(1, 2, 12, 0));
        dois.setOpaque(false);
        dois.add(resumo("Entradas do mês", d.resumo().entradas(), true));
        dois.add(resumo("Saídas do mês", d.resumo().saidas(), false));
        dois.setAlignmentX(Component.LEFT_ALIGNMENT);
        dois.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        dinamico.add(dois);
        dinamico.add(Tela.espaco(14));

        // evolução do saldo
        if (d.evolucao().size() > 1) {
            Superficie ev = cartao("Saldo nos últimos 30 dias");
            GraficoLinha linha = new GraficoLinha();
            List<GraficoLinha.Ponto> pts = new ArrayList<>();
            for (SaldoDoDia s : d.evolucao()) pts.add(new GraficoLinha.Ponto(s.dia().getDayOfMonth() + "/" + s.dia().getMonthValue(), s.saldo().doubleValue()));
            linha.pontos(pts);
            linha.setPreferredSize(new Dimension(290, 130));
            linha.setAlignmentX(Component.LEFT_ALIGNMENT);
            ev.add(linha);
            dinamico.add(ev);
            dinamico.add(Tela.espaco(14));
        }

        // últimas transações
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(Rotulo.subtitulo("Últimas transações"), BorderLayout.WEST);
        cab.add(BotaoApp.fantasma("Ver tudo", () -> app.abrirAba(Aba.EXTRATO)).altura(36), BorderLayout.EAST);
        cab.setAlignmentX(Component.LEFT_ALIGNMENT);
        cab.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        dinamico.add(cab);
        dinamico.add(Tela.espaco(4));
        if (d.ultimas().isEmpty()) {
            dinamico.add(Tela.esticar(Rotulo.suave(Rotulo.html("Você ainda não fez nenhuma operação. Que tal um depósito ou um Pix?", 330))));
        }
        for (Transacao t : d.ultimas()) {
            dinamico.add(Tela.esticar(LinhaApp.transacao(t, () -> app.empilhar(new TelaComprovante(app, t.protocolo(), false)))));
        }
        dinamico.revalidate();
        dinamico.repaint();
    }

    private static Superficie cartao(String titulo) {
        Superficie s = new Superficie(24, Cores::superficie, null).comBorda();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        Rotulo t = Rotulo.forte(titulo);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        s.add(t);
        s.add(Tela.espaco(10));
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        return s;
    }

    private static JComponent resumo(String rotulo, BigDecimal valor, boolean entrada) {
        Superficie s = new Superficie(20, Cores::superficie, null).comBorda();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        Rotulo r = Rotulo.legenda(rotulo);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        Rotulo v = new Rotulo(Fmt.moeda(valor), 17, true, entrada ? Cores::sucesso : Cores::texto);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);
        s.add(r);
        s.add(Tela.espaco(4));
        s.add(v);
        return s;
    }

    /** Pequeno utilitário para centralizar verticalmente blocos de texto. */
    private static final class Box {
        static JComponent vertical() { return javax.swing.Box.createVerticalGlue() instanceof JComponent c ? c : new JPanel(); }
    }

    /** Cartão de saldo com o gradiente da marca e botão de ocultar. */
    private final class CartaoSaldo extends JPanel {
        private final BotaoOlho olho = new BotaoOlho();

        CartaoSaldo() {
            super(null);
            setOpaque(false);
            add(olho);
            olho.setBounds(0, 0, 40, 40);
        }

        void atualizar() { repaint(); }

        @Override public Dimension getPreferredSize() { return new Dimension(342, 152); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 152); }

        @Override public void doLayout() { olho.setBounds(getWidth() - 56, 14, 40, 40); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tela.qualidade(g);
            g.setPaint(Tokens.gradienteMarca(0, 0, getWidth(), getHeight()));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 48, 48);
            g.clip(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 48, 48));
            g.setColor(new java.awt.Color(255, 255, 255, 22));
            g.fillOval(getWidth() - 110, -60, 190, 190);
            g.fillOval(getWidth() - 40, 70, 120, 120);
            Conta c = app.conta();
            java.awt.Color branco = java.awt.Color.WHITE;
            g.setColor(new java.awt.Color(255, 255, 255, 215));
            g.setFont(Cores.fonte(14, false));
            g.drawString("Saldo disponível", 22, 36);
            g.setColor(branco);
            g.setFont(Cores.fonte(34, true));
            String v = c == null ? "" : app.saldoOculto() ? "R$ ••••••" : Fmt.moeda(c.getSaldo());
            g.drawString(v, 22, 84);
            g.setFont(Cores.fonte(12.5f, false));
            g.setColor(new java.awt.Color(255, 255, 255, 215));
            if (c != null) {
                g.drawString(Fmt.tipoConta(c) + " · conta " + c.getId(), 22, 118);
                BigDecimal cheque = c.limiteChequeEspecial();
                if (cheque.signum() > 0) g.drawString("Cheque especial: " + Fmt.moeda(cheque), 22, 136);
            }
            g.dispose();
        }

        private final class BotaoOlho extends JComponent {
            BotaoOlho() {
                setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseReleased(java.awt.event.MouseEvent e) {
                        if (contains(e.getPoint())) { app.saldoOculto(!app.saldoOculto()); CartaoSaldo.this.repaint(); repaint(); }
                    }
                });
                setToolTipText("Mostrar ou ocultar o saldo");
            }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Tela.qualidade(g);
                g.setColor(new java.awt.Color(255, 255, 255, 40));
                g.fillOval(0, 0, getWidth(), getHeight());
                Icones.icone(app.saldoOculto() ? Icones.Nome.OLHO_FECHADO : Icones.Nome.OLHO, 22, java.awt.Color.WHITE)
                        .paintIcon(this, g, (getWidth() - 22) / 2, (getHeight() - 22) / 2);
                g.dispose();
            }
        }
    }
}
