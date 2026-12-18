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
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import servico.Mensagens;
import util.Dinheiro;

/** Extrato de uma conta: filtros, tabela, estorno e exportação. Usado pelo cliente (na sua conta) e pelo administrador. */
class PainelExtrato extends JPanel {
    private final Aplicacao app;
    private final Conta conta;
    private final boolean permitirEstorno;
    private final Runnable aposMudanca;

    private final JTextField filtroDe = new JTextField(8);
    private final JTextField filtroAte = new JTextField(8);
    private final JComboBox<Object> filtroTipo = new JComboBox<>();
    private final JTextField filtroMin = new JTextField(7);
    private final JTextField filtroMax = new JTextField(7);
    private final DefaultTableModel modelo = Ui.modelo("Data/Hora", "Tipo", "Valor", "Descrição", "Protocolo");
    private final JTable tabela = Ui.tabela(modelo);
    private final JLabel totais = new JLabel(" ");
    private final JComboBox<Formato> formato = new JComboBox<>(Formato.values());
    private final JLabel mensagem = Ui.mensagem();
    private volatile FiltroExtrato filtroAtual = FiltroExtrato.SEM_FILTRO;
    private volatile List<Transacao> ultimo = List.of();

    PainelExtrato(Aplicacao app, Conta conta, boolean permitirEstorno, Runnable aposMudanca) {
        super(new BorderLayout(0, 6));
        this.app = app;
        this.conta = conta;
        this.permitirEstorno = permitirEstorno;
        this.aposMudanca = aposMudanca;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        filtroTipo.setRenderer(Ui.RENDERIZADOR_TIPO);
        filtroTipo.addItem("Todos os tipos");
        for (TipoTransacao t : TipoTransacao.values()) filtroTipo.addItem(t);
        filtroDe.setToolTipText("dd/mm/aaaa");
        filtroAte.setToolTipText("dd/mm/aaaa");

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filtros.setOpaque(false);
        filtros.add(rotulo("De"));
        filtros.add(filtroDe);
        filtros.add(rotulo("até"));
        filtros.add(filtroAte);
        filtros.add(filtroTipo);
        filtros.add(rotulo("Valor"));
        filtros.add(filtroMin);
        filtros.add(rotulo("a"));
        filtros.add(filtroMax);
        filtros.add(Ui.botao("Filtrar", () -> {
            filtroAtual = lerFiltro();
            recarregar();
        }));
        filtros.add(Ui.botaoSec("Limpar", () -> {
            filtroDe.setText("");
            filtroAte.setText("");
            filtroMin.setText("");
            filtroMax.setText("");
            filtroTipo.setSelectedIndex(0);
            filtroAtual = FiltroExtrato.SEM_FILTRO;
            recarregar();
        }));

        tabela.getColumnModel().getColumn(0).setPreferredWidth(170);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(180);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(260);
        tabela.getColumnModel().getColumn(4).setPreferredWidth(270);
        tabela.getColumnModel().getColumn(2).setCellRenderer(new Ui.RenderizadorTabela() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int l, int c) {
                super.getTableCellRendererComponent(t, v, sel, foco, l, c);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setForeground(String.valueOf(v).startsWith("-") ? Ui.VERMELHO : Ui.VERDE);
                setFont(Ui.fonte(Font.BOLD, 14));
                return this;
            }
        });

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        acoes.setOpaque(false);
        if (permitirEstorno) acoes.add(Ui.botaoSec("Estornar transação selecionada", this::estornar));
        acoes.add(rotulo(permitirEstorno ? "      Exportar como" : "Exportar como"));
        acoes.add(formato);
        acoes.add(Ui.botaoSec("Exportar extrato…", this::exportar));
        acoes.add(Ui.botaoSec("Ver comprovante", this::verComprovante));
        tabela.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && tabela.getSelectedRow() >= 0) verComprovante();
            }
        });
        PainelTabelas.dicaNasCelulas(tabela);

        totais.setForeground(Ui.TEXTO_SUAVE);
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.add(totais, BorderLayout.NORTH);
        rodape.add(acoes, BorderLayout.CENTER);
        rodape.add(mensagem, BorderLayout.SOUTH);

        add(filtros, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        recarregar();
    }

    private static JLabel rotulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(Ui.TEXTO_SUAVE);
        return l;
    }

    private FiltroExtrato lerFiltro() {
        LocalDate de = Ui.lerDataOpcional(filtroDe, "De");
        LocalDate ate = Ui.lerDataOpcional(filtroAte, "até");
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new BancoException.OperacaoInvalida("A data final (" + ate.format(Ui.DATA) + ") é anterior à inicial ("
                    + de.format(Ui.DATA) + "). Inverta as datas.");
        }
        BigDecimal minimo = Ui.lerValorOpcional(filtroMin, "Valor mínimo");
        BigDecimal maximo = Ui.lerValorOpcional(filtroMax, "Valor máximo");
        if (minimo != null && maximo != null && maximo.compareTo(minimo) < 0) {
            throw new BancoException.OperacaoInvalida("O valor máximo (" + Dinheiro.formatar(maximo) + ") é menor que o mínimo ("
                    + Dinheiro.formatar(minimo) + ").");
        }
        TipoTransacao tipo = filtroTipo.getSelectedItem() instanceof TipoTransacao t ? t : null;
        return new FiltroExtrato(de == null ? null : de.atStartOfDay(),
                ate == null ? null : ate.plusDays(1).atStartOfDay().minusNanos(1000), tipo, minimo, maximo);
    }

    /** Recarrega a tabela do banco, usando o último filtro aplicado. */
    void recarregar() {
        FiltroExtrato filtro = filtroAtual;
        Ui.executar(this, () -> app.banco.extrato(conta.getId(), filtro), lista -> {
            ultimo = lista;
            modelo.setRowCount(0);
            BigDecimal creditos = BigDecimal.ZERO, debitos = BigDecimal.ZERO;
            for (Transacao t : lista) {
                modelo.addRow(new Object[] {t.dataHora().format(Ui.DATA_HORA), Ui.nomeTipo(t.tipo()),
                        (t.tipo().ehCredito() ? "+" : "-") + Dinheiro.numero(t.valor()), t.descricao(), t.protocolo()});
                if (t.tipo().ehCredito()) creditos = creditos.add(t.valor()); else debitos = debitos.add(t.valor());
            }
            if (lista.isEmpty()) {
                totais.setText(filtro.equals(FiltroExtrato.SEM_FILTRO)
                        ? "  Esta conta ainda não tem transações."
                        : "  Nenhuma transação encontrada com esses filtros. Amplie o período ou clique em Limpar.");
            } else {
                totais.setText("  " + lista.size() + (lista.size() == 1 ? " transação" : " transações") + "   ·   entradas "
                        + Dinheiro.formatar(creditos) + "   ·   saídas " + Dinheiro.formatar(debitos));
            }
        });
    }

    /** Abre o comprovante da transação selecionada (também por duplo clique na linha). */
    private void verComprovante() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            throw new BancoException.OperacaoInvalida("Clique em uma linha do extrato para escolher de qual transação quer o comprovante.");
        }
        DialogoComprovante.mostrar(this, app, (String) modelo.getValueAt(linha, 4));
    }

    private void estornar() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            throw new BancoException.OperacaoInvalida("Clique em uma linha do extrato para escolher qual transação estornar.");
        }
        String protocolo = (String) modelo.getValueAt(linha, 4);
        String resumo = modelo.getValueAt(linha, 1) + " de " + modelo.getValueAt(linha, 2);
        if (!Ui.confirmar(this, "Estornar " + resumo + "?\nO registro original será mantido no extrato, ligado ao estorno.")) return;
        Ui.executar(this, () -> {
            Transacao estorno = app.banco.estornar(protocolo);
            return Mensagens.estorno(conta, estorno);
        }, texto -> {
            Ui.definirMensagem(mensagem, texto, true);
            recarregar();
            aposMudanca.run();
        }, causa -> {
            Ui.definirMensagem(mensagem, Ui.mensagem(causa), false);
            Ui.erro(this, Ui.mensagem(causa));
        });
    }

    private void exportar() {
        Formato escolhido = (Formato) formato.getSelectedItem();
        File pasta = new File(Configuracao.PASTA_EXPORTACAO);
        JFileChooser escolha = new JFileChooser(pasta.isDirectory() ? pasta : new File(System.getProperty("user.home")));
        escolha.setSelectedFile(new File(escolha.getCurrentDirectory(), "extrato_conta_" + conta.getId() + "." + escolhido.extensao()));
        if (escolha.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destino = escolha.getSelectedFile().toPath();
        List<Transacao> lista = ultimo;
        Ui.executar(this, () -> ExportadorExtrato.exportar(conta, lista, escolhido, destino), caminho ->
                Ui.definirMensagem(mensagem, "Extrato com " + lista.size() + (lista.size() == 1 ? " transação" : " transações")
                        + " exportado em " + escolhido + ": " + caminho.toAbsolutePath(), true), causa -> {
            Ui.definirMensagem(mensagem, "Não foi possível salvar o arquivo: " + Ui.mensagem(causa), false);
            Ui.erro(this, "Não foi possível salvar o extrato nesse local. Escolha outra pasta (você precisa ter permissão de escrita).\nDetalhe: " + Ui.mensagem(causa));
        });
    }
}
