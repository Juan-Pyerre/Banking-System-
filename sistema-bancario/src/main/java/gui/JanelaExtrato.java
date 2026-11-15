package gui;

import app.Aplicacao;
import domain.Conta;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Extrato de uma conta aberto pelo administrador (consulta, estorno e exportação; não pede o PIN do cliente). */
class JanelaExtrato extends JFrame implements Reconstruivel {
    private final Aplicacao app;
    private final Conta conta;
    private final String cliente;

    JanelaExtrato(Aplicacao app, Conta conta, String cliente) {
        super("Extrato da conta #" + conta.getId() + " - " + Marca.NOME);
        this.app = app;
        this.conta = conta;
        this.cliente = cliente;
        setIconImages(Marca.icones());
        setSize(1020, 640);
        setLocationByPlatform(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        montar();
        Janelas.registrar(this);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { Janelas.remover(JanelaExtrato.this); }
        });
    }

    private void montar() {
        PainelGradiente cabecalho = new PainelGradiente(new BorderLayout(0, 2), Ui.NOITE, Ui.ROXO_PROFUNDO);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        JLabel titulo = new JLabel("Extrato da conta #" + conta.getId() + "  ·  " + cliente);
        titulo.setForeground(Color.WHITE);
        titulo.setFont(Ui.fonte(Font.BOLD, 20));
        JLabel sub = new JLabel((conta.tipo().equals("POUPANCA") ? "Poupança" : "Corrente") + "  ·  saldo atual " + util.Dinheiro.formatar(conta.getSaldo())
                + "  ·  visão do administrador");
        sub.setForeground(Ui.CIANO);
        cabecalho.add(titulo, BorderLayout.NORTH);
        cabecalho.add(sub, BorderLayout.SOUTH);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Ui.FUNDO);
        raiz.add(cabecalho, BorderLayout.NORTH);
        raiz.add(new PainelExtrato(app, conta, true, () -> { }), BorderLayout.CENTER);
        Ui.estilizar(raiz);
        setContentPane(raiz);
        revalidate();
    }

    @Override public void reconstruir() { montar(); }
}
