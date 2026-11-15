package gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Janela de formulário: se der erro, a mensagem aparece DENTRO da janela e os dados digitados ficam (nada se perde). */
final class Dialogo {
    private Dialogo() { }

    /**
     * @param preparar   chamado na thread da tela ao confirmar (aqui se lêem os campos); devolve a tarefa que roda em segundo plano
     *                   e devolve a mensagem de sucesso ou lança uma exceção com o motivo
     * @param aoConcluir recebe a mensagem de sucesso depois que a janela fecha
     */
    static void abrir(Component pai, String titulo, String explicacao, JComponent formulario, String textoConfirmar,
                      java.util.function.Supplier<Callable<String>> preparar, Consumer<String> aoConcluir) {
        java.awt.Window dono = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        JDialog janela = new JDialog(dono, Marca.NOME + " - " + titulo, JDialog.ModalityType.APPLICATION_MODAL);
        janela.setIconImages(Marca.icones());

        JPanel raiz = new JPanel(new BorderLayout(0, 10));
        raiz.setBackground(Ui.FUNDO);
        raiz.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        JLabel t = new JLabel(titulo);
        t.setFont(Ui.fonte(Font.BOLD, 20));
        t.setForeground(Ui.TEXTO);
        JPanel topo = new JPanel(new BorderLayout(0, 6));
        topo.setOpaque(false);
        topo.add(t, BorderLayout.NORTH);
        if (explicacao != null) {
            JLabel e = new JLabel("<html><div style='width:380px'>" + explicacao + "</div></html>");
            e.setForeground(Ui.TEXTO_SUAVE);
            topo.add(e, BorderLayout.CENTER);
        }

        JLabel erro = new JLabel(" ");
        erro.setForeground(Ui.VERMELHO);
        erro.setFont(Ui.fonte(Font.BOLD, 13));
        erro.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        JButton cancelar = Ui.botaoSec("Cancelar", janela::dispose);
        JButton confirmar = Ui.botao(textoConfirmar, () -> { });
        for (java.awt.event.ActionListener l : confirmar.getActionListeners()) confirmar.removeActionListener(l);
        confirmar.addActionListener(e -> {
            erro.setText(" ");
            Callable<String> acao;
            try {
                acao = preparar.get();
            } catch (RuntimeException ex) {
                erro.setText("<html><div style='width:380px'>" + Ui.mensagem(ex) + "</div></html>");
                janela.pack();
                return;
            }
            confirmar.setEnabled(false);
            cancelar.setEnabled(false);
            Ui.executar(raiz, acao, mensagem -> {
                janela.dispose();
                aoConcluir.accept(mensagem);
            }, causa -> {
                erro.setText("<html><div style='width:380px'>" + Ui.mensagem(causa) + "</div></html>");
                confirmar.setEnabled(true);
                cancelar.setEnabled(true);
                janela.pack();
            });
        });
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(confirmar);

        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        centro.add(formulario, BorderLayout.NORTH);
        centro.add(erro, BorderLayout.CENTER);
        centro.add(botoes, BorderLayout.SOUTH);

        raiz.add(topo, BorderLayout.NORTH);
        raiz.add(centro, BorderLayout.CENTER);
        Ui.estilizar(raiz);
        janela.setContentPane(raiz);
        janela.getRootPane().setDefaultButton(confirmar);
        janela.pack();
        janela.setLocationRelativeTo(dono);
        janela.setVisible(true);
    }
}
