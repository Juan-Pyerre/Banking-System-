package gui;

import app.Aplicacao;
import domain.Conta;
import domain.Transacao;
import gui.ds.AcaoRapida;
import gui.ds.Botao;
import gui.ds.Cartao;
import gui.ds.EstadoVazio;
import gui.ds.GraficoBarras;
import gui.ds.GraficoLinha;
import gui.ds.GraficoRosca;
import gui.ds.Icones;
import gui.ds.ItemLista;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import servico.GastoCategoria;
import servico.ResumoMes;
import servico.SaldoDoDia;
import util.Dinheiro;

/** Início da conta: saldo, ações rápidas e o dashboard (gastos por categoria, evolução do saldo, entradas x saídas, últimas transações). */
class PainelInicio extends JPanel implements Atualizavel {
    private record Dados(List<GastoCategoria> gastos, List<SaldoDoDia> saldos, ResumoMes resumo, List<Transacao> ultimas) { }

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    private final Aplicacao app;
    private final Conta conta;
    private final Consumer<String> irPara;
    private final JLabel saldo = new JLabel();
    private final JLabel detalhe = new JLabel();
    private final GraficoRosca rosca = new GraficoRosca();
    private final JPanel legendaBox = new JPanel(new BorderLayout());
    private final GraficoLinha linha = new GraficoLinha();
    private final GraficoBarras barras = new GraficoBarras();
    private final JPanel resumoBox = new JPanel(new BorderLayout());
    private final JPanel ultimasBox = new JPanel();
    private boolean oculto;

    PainelInicio(Aplicacao app, Conta conta, Consumer<String> irPara) {
        super(new BorderLayout());
        this.app = app;
        this.conta = conta;
        this.irPara = irPara;
        setOpaque(false);

        JComponent topo = cartaoSaldo();
        JComponent acoes = cartaoAcoes();
        JComponent gastos = cartaoGastos();
        JComponent evolucao = new Cartao("Saldo nos últimos 30 dias").comConteudo(linha);
        JComponent resumo = cartaoResumo();
        JComponent ultimas = cartaoUltimas();
        linha.setPreferredSize(new Dimension(280, 220));

        PainelPagina pagina = new PainelPagina(null);
        pagina.setLayout(new BoxLayout(pagina, BoxLayout.Y_AXIS));
        pagina.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, Tokens.ESP_3));
        Runnable arrumar = () -> {
            boolean duas = pagina.getWidth() == 0 || pagina.getWidth() >= 860;
            pagina.removeAll();
            empilhar(pagina, topo);
            empilhar(pagina, acoes);
            if (duas) {
                empilhar(pagina, lado(gastos, evolucao));
                empilhar(pagina, lado(resumo, ultimas));
            } else {
                for (JComponent c : new JComponent[] {gastos, evolucao, resumo, ultimas}) empilhar(pagina, c);
            }
            pagina.revalidate();
        };
        arrumar.run();
        pagina.addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean duasAntes = true;
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                boolean duas = pagina.getWidth() >= 860;
                if (duas != duasAntes) {
                    duasAntes = duas;
                    arrumar.run();
                }
            }
        });
        add(pagina.rolagem(), BorderLayout.CENTER);        atualizarSaldo();
        atualizar();
    }

    private static void empilhar(JPanel pagina, JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        pagina.add(c);
        pagina.add(Box.createVerticalStrut(Tokens.ESP_4));
    }

    /** Dois cartões lado a lado, da mesma largura e altura. */
    private static JPanel lado(JComponent a, JComponent b) {
        JPanel p = new JPanel(new java.awt.GridLayout(1, 2, Tokens.ESP_4, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    // ------------------------------------------------------------------ partes

    private JComponent cartaoSaldo() {
        JPanel c = new JPanel(new BorderLayout(Tokens.ESP_3, 0));
        c.setOpaque(false);
        JLabel titulo = new JLabel("Saldo da conta #" + conta.getId());
        titulo.setFont(Tokens.fonte(Tokens.Tipo.CORPO_FORTE));
        titulo.setForeground(Tokens.textoSobrePrimaria());
        saldo.setFont(Tokens.fonte(Tokens.Tipo.DISPLAY));
        saldo.setForeground(Tokens.textoSobrePrimaria());
        detalhe.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
        detalhe.setForeground(Tokens.textoSobrePrimaria());
        JPanel textos = new JPanel(new BorderLayout(0, Tokens.ESP_1));
        textos.setOpaque(false);
        textos.add(titulo, BorderLayout.NORTH);
        textos.add(saldo, BorderLayout.CENTER);
        textos.add(detalhe, BorderLayout.SOUTH);
        // botão próprio: o ícone precisa ser branco sobre o gradiente da marca (contraste)
        javax.swing.JButton olho = new javax.swing.JButton(Icones.icone(Icones.Nome.OLHO, 24, Color.WHITE));
        olho.setToolTipText("Ocultar o saldo");
        olho.setContentAreaFilled(false);
        olho.setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_2, Tokens.ESP_2, Tokens.ESP_2, Tokens.ESP_2));
        olho.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        olho.addActionListener(e -> {
            oculto = !oculto;
            olho.setIcon(Icones.icone(oculto ? Icones.Nome.OLHO_FECHADO : Icones.Nome.OLHO, 24, Color.WHITE));
            olho.setToolTipText(oculto ? "Mostrar o saldo" : "Ocultar o saldo");
            atualizarSaldo();
        });
        JPanel lado = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        lado.setOpaque(false);
        lado.add(olho);
        c.add(textos, BorderLayout.CENTER);
        c.add(lado, BorderLayout.EAST);
        return new Cartao().destaque(true).comConteudo(c);
    }

    /** Só o saldo, barato (memória): chamado também pelo relógio do painel da conta. */
    void atualizarSaldo() {
        BigDecimal s = conta.getSaldo();
        saldo.setText(oculto ? "R$ ••••••" : Dinheiro.formatar(s));
        detalhe.setText(oculto ? " " : "Disponível: " + Dinheiro.formatar(conta.saldoDisponivel())
                + (conta.limiteChequeEspecial().signum() > 0 ? "  ·  cheque especial de " + Dinheiro.formatar(conta.limiteChequeEspecial()) : "")
                + "  ·  " + (conta.tipo().equals("POUPANCA") ? "Poupança" : "Corrente") + "  ·  " + conta.getStatus());
    }

    private JComponent cartaoAcoes() {
        JPanel linhaAcoes = new JPanel(new FlowLayout(FlowLayout.LEFT, Tokens.ESP_5, 0));
        linhaAcoes.setOpaque(false);
        linhaAcoes.add(new AcaoRapida(Icones.Nome.PIX, "Pix", () -> irPara.accept("pix")));
        linhaAcoes.add(new AcaoRapida(Icones.Nome.TRANSFERIR, "Transferir", () -> irPara.accept("operacoes")));
        linhaAcoes.add(new AcaoRapida(Icones.Nome.DEPOSITO, "Depositar", () -> irPara.accept("operacoes")));
        linhaAcoes.add(new AcaoRapida(Icones.Nome.CARTAO, "Cartões", () -> irPara.accept("cartoes")));
        linhaAcoes.add(new AcaoRapida(Icones.Nome.EXTRATO, "Extrato", () -> irPara.accept("extrato")));
        return new Cartao().comConteudo(linhaAcoes);
    }

    private JComponent cartaoGastos() {
        JPanel c = new JPanel(new BorderLayout(0, Tokens.ESP_3));
        c.setOpaque(false);
        rosca.setPreferredSize(new Dimension(160, 160));
        legendaBox.setOpaque(false);
        c.add(rosca, BorderLayout.NORTH);
        c.add(legendaBox, BorderLayout.CENTER);
        String mes = YearMonth.now().format(DateTimeFormatter.ofPattern("MM/yyyy"));
        return new Cartao("Gastos do mês (" + mes + ")").comConteudo(c);
    }

    private JComponent cartaoResumo() {
        JPanel c = new JPanel(new BorderLayout(0, Tokens.ESP_2));
        c.setOpaque(false);
        barras.horizontal(false);
        barras.setPreferredSize(new Dimension(300, 170));
        resumoBox.setOpaque(false);
        c.add(barras, BorderLayout.CENTER);
        c.add(resumoBox, BorderLayout.SOUTH);
        return new Cartao("Entradas x saídas do mês").comConteudo(c);
    }

    private JComponent cartaoUltimas() {
        ultimasBox.setOpaque(false);
        ultimasBox.setLayout(new BoxLayout(ultimasBox, BoxLayout.Y_AXIS));
        return new Cartao("Últimas transações", Botao.fantasma("Ver extrato", () -> irPara.accept("extrato"))).comConteudo(ultimasBox);
    }

    // ------------------------------------------------------------------ dados

    @Override
    public void atualizar() {
        atualizarSaldo();
        Ui.executar(this, () -> {
            YearMonth mes = YearMonth.now();
            return new Dados(app.dashboard.gastosPorCategoria(conta.getId(), mes), app.dashboard.evolucaoSaldo(conta.getId(), 30),
                    app.dashboard.resumoDoMes(conta.getId(), mes), app.dashboard.ultimasTransacoes(conta.getId(), 5));
        }, this::mostrar, causa -> { });
    }

    private void mostrar(Dados d) {
        // rosca + legenda
        Color[] cores = Tokens.categorias();
        List<GraficoRosca.Fatia> fatias = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < d.gastos().size(); i++) {
            GastoCategoria gc = d.gastos().get(i);
            fatias.add(new GraficoRosca.Fatia(gc.categoria().rotulo(), gc.total().doubleValue(), cores[i % cores.length]));
            total = total.add(gc.total());
        }
        rosca.dados(fatias);
        rosca.textoCentral("Total", Dinheiro.formatar(total));
        legendaBox.removeAll();
        legendaBox.add(fatias.isEmpty() ? Textos.suave("Sem gastos neste mês. Faça um Pix ou uma compra para ver o gráfico.") : rosca.legenda(), BorderLayout.CENTER);
        legendaBox.revalidate();
        legendaBox.repaint();

        // evolução
        List<GraficoLinha.Ponto> pontos = new ArrayList<>();
        for (SaldoDoDia s : d.saldos()) pontos.add(new GraficoLinha.Ponto(s.dia().format(DIA), s.saldo().doubleValue()));
        linha.pontos(pontos);

        // entradas x saídas
        ResumoMes r = d.resumo();
        barras.dados(List.of(new GraficoBarras.Barra("Entradas", r.entradas().doubleValue(), Tokens.sucesso()),
                new GraficoBarras.Barra("Saídas", r.saidas().doubleValue(), Tokens.erro())));
        resumoBox.removeAll();
        JLabel res = Textos.suave("Resultado do mês: " + Dinheiro.formatar(r.resultado()) + "  ·  " + r.operacoes()
                + (r.operacoes() == 1 ? " operação" : " operações"));
        resumoBox.add(res, BorderLayout.CENTER);
        resumoBox.revalidate();

        // últimas
        ultimasBox.removeAll();
        if (d.ultimas().isEmpty()) {
            ultimasBox.add(new EstadoVazio(Icones.Nome.EXTRATO, "Nenhuma transação ainda",
                    "Faça um depósito ou um Pix para começar.", null));
        }
        for (Transacao t : d.ultimas()) {
            ultimasBox.add(ItemLista.transacao(t).aoClicar(() -> DialogoComprovante.mostrar(this, app, t.protocolo())));
        }
        ultimasBox.revalidate();
        ultimasBox.repaint();
        revalidate();
        repaint();
    }
}
