package gui;

import app.Aplicacao;
import gui.ds.Cartao;
import gui.ds.Icones;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import notificacao.Notificacao;
import util.Dinheiro;

/** Primeira tela do administrador: os números do banco e o que merece atenção agora. */
class SecaoVisaoGeral extends JPanel implements Atualizavel {
    private final Aplicacao app;
    private final JLabel clientes = valor();
    private final JLabel contas = valor();
    private final JLabel bloqueadas = valor();
    private final JLabel saldoTotal = valor();
    private final JLabel aviso = new JLabel(" ");
    private final DefaultTableModel modeloAlertas = Ui.modelo("Hora", "Tipo", "Conta", "O que aconteceu");

    SecaoVisaoGeral(Aplicacao app, Consumer<String> irPara) {
        super(new BorderLayout(0, 14));
        this.app = app;
        setOpaque(false);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(kpi("Clientes", clientes, Icones.Nome.PERFIL));
        kpis.add(kpi("Contas abertas", contas, Icones.Nome.CARTEIRA));
        kpis.add(kpi("Contas bloqueadas", bloqueadas, Icones.Nome.CADEADO));
        kpis.add(kpi("Saldo total no banco", saldoTotal, Icones.Nome.GRAFICO));

        JTable tabela = Ui.tabela(modeloAlertas);
        tabela.getColumnModel().getColumn(0).setMaxWidth(90);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(210);
        tabela.getColumnModel().getColumn(2).setMaxWidth(80);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(600);

        PainelTabelas.dicaNasCelulas(tabela);

        JLabel titulo = new JLabel("Últimos alertas");
        titulo.setFont(Ui.fonte(Font.BOLD, 16));
        titulo.setForeground(Ui.TEXTO);
        aviso.setForeground(Ui.TEXTO_SUAVE);
        JPanel cabecalhoAlertas = new JPanel(new BorderLayout());
        cabecalhoAlertas.setOpaque(false);
        cabecalhoAlertas.add(titulo, BorderLayout.WEST);
        cabecalhoAlertas.add(aviso, BorderLayout.CENTER);

        JPanel atalhos = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        atalhos.setOpaque(false);
        atalhos.add(Ui.botao("Gerenciar clientes e contas", () -> irPara.accept("contas")));
        atalhos.add(Ui.botaoSec("Ver todos os alertas", () -> irPara.accept("alertas")));
        atalhos.add(Ui.botaoSec("Atualizar", this::atualizar));

        JPanel meio = new JPanel(new BorderLayout(0, 8));
        meio.setOpaque(false);
        meio.add(cabecalhoAlertas, BorderLayout.NORTH);
        meio.add(new JScrollPane(tabela), BorderLayout.CENTER);

        add(kpis, BorderLayout.NORTH);
        add(meio, BorderLayout.CENTER);
        add(atalhos, BorderLayout.SOUTH);
    }

    private static JLabel valor() {
        JLabel l = new JLabel("-");
        l.setFont(Tokens.fonte(Tokens.Tipo.NUMERO));
        l.setForeground(Tokens.texto());
        return l;
    }

    private static JPanel kpi(String rotulo, JLabel valor, Icones.Nome icone) {
        JPanel c = new JPanel(new BorderLayout(0, Tokens.ESP_2));
        c.setOpaque(false);
        JLabel r = Textos.suave(rotulo);
        r.setIcon(Icones.icone(icone, 18, Tokens.acento()));
        r.setIconTextGap(Tokens.ESP_2);
        c.add(r, BorderLayout.NORTH);
        c.add(valor, BorderLayout.CENTER);
        return new Cartao().comPadding(Tokens.ESP_4).comConteudo(c);
    }
    @Override
    public void atualizar() {
        Ui.executar(this, app.banco::resumo, r -> {
            clientes.setText(String.valueOf(r.clientes()));
            contas.setText(String.valueOf(r.contas()));
            bloqueadas.setText(String.valueOf(r.contasBloqueadas()));
            bloqueadas.setForeground(r.contasBloqueadas() > 0 ? Tokens.erro() : Tokens.texto());
            saldoTotal.setText(Dinheiro.formatar(r.saldoTotal()));
        }, causa -> { });
        List<Notificacao> todas = app.historico.todas();
        modeloAlertas.setRowCount(0);
        int mostrados = 0;
        for (int i = todas.size() - 1; i >= 0 && mostrados < 8; i--, mostrados++) {
            Notificacao n = todas.get(i);
            modeloAlertas.addRow(new Object[] {n.dataHora().toLocalTime().withNano(0).toString(), n.tipo().rotulo(),
                    n.contaId() == null ? "-" : "#" + n.contaId(), n.mensagem()});
        }
        aviso.setText(todas.isEmpty()
                ? "   Nenhum alerta nesta sessão. Eles aparecem aqui quando algo incomum acontece (fraude, duplicidade, bloqueios, saldo baixo...)."
                : "   " + todas.size() + (todas.size() == 1 ? " alerta" : " alertas") + " nesta sessão.");
    }
}
