package gui;

import app.Aplicacao;
import domain.Conta;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;

/** Janela avulsa de uma conta. Pode-se abrir várias (até da mesma conta) para ver a concorrência na prática. */
class JanelaConta extends JFrame implements Reconstruivel {
    private final Aplicacao app;
    private final Conta conta;
    private PainelConta painel;

    JanelaConta(Aplicacao app, Conta conta) {
        super("Conta #" + conta.getId() + " - " + Marca.NOME);
        this.app = app;
        this.conta = conta;
        setIconImages(Marca.icones());
        setSize(1060, 720);
        setLocationByPlatform(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        montar(0);
        Janelas.registrar(this);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                painel.parar();
                Janelas.remover(JanelaConta.this);
            }
        });
    }

    private void montar(int aba) {
        if (painel != null) painel.parar();
        JButton tema = Ui.botaoFantasma(Temas.rotuloDoBotao(), () -> Temas.alternar(app));
        painel = new PainelConta(app, conta, tema, aba);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Ui.FUNDO);
        raiz.add(painel, BorderLayout.CENTER);
        Ui.estilizar(raiz);
        setContentPane(raiz);
        revalidate();
        repaint();
    }

    @Override public void reconstruir() { montar(painel.abaSelecionada()); }
}
