package gui;

import gui.ds.Botao;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import servico.SessaoCliente;

/** Liga o {@link MonitorInatividade} a uma tela e mostra o aviso "Continuar conectado" 30 s antes de a sessão expirar (Q7). */
final class DialogoSessao {
    private final SessaoCliente sessao = new SessaoCliente();
    private final Component raiz;
    private final MonitorInatividade monitor;
    private final Timer contagem;
    private JDialog dialogo;
    private JLabel texto;

    /** @param aoExpirar chamado na thread da interface depois que o aviso já foi fechado e o monitor parou */
    private DialogoSessao(Component raiz, java.util.function.Consumer<String> aoExpirar) {
        this.raiz = raiz;
        this.contagem = new Timer(500, e -> atualizarTexto());
        this.monitor = new MonitorInatividade(raiz, sessao, this::avisar, () -> {
            fecharAviso();
            aoExpirar.accept(sessao.mensagemExpirada());
        });
    }

    /** Começa a vigiar a janela de {@code raiz}. Chame {@link #parar()} ao sair da tela. */
    static DialogoSessao vigiar(Component raiz, java.util.function.Consumer<String> aoExpirar) {
        DialogoSessao d = new DialogoSessao(raiz, aoExpirar);
        d.monitor.iniciar();
        return d;
    }

    void parar() {
        monitor.parar();
        fecharAviso();
    }

    private void avisar() {
        if (dialogo != null) return;
        dialogo = new JDialog(SwingUtilities.getWindowAncestor(raiz), "Sessão prestes a expirar", JDialog.ModalityType.MODELESS);
        JPanel p = new JPanel(new BorderLayout(0, Tokens.ESP_3));
        p.setBackground(Tokens.fundo());
        p.setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_5, Tokens.ESP_5, Tokens.ESP_4, Tokens.ESP_5));
        texto = Textos.corpo(" ");
        p.add(Textos.subtitulo("Você ainda está aí?"), BorderLayout.NORTH);
        p.add(texto, BorderLayout.CENTER);
        JPanel botoes = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        botoes.setOpaque(false);
        botoes.add(Botao.primario("Continuar conectado", () -> {
            monitor.continuar();
            fecharAviso();
        }));
        p.add(botoes, BorderLayout.SOUTH);
        dialogo.setContentPane(p);
        dialogo.setPreferredSize(new Dimension(420, 190));
        dialogo.pack();
        dialogo.setLocationRelativeTo(raiz);
        dialogo.setAlwaysOnTop(true);
        dialogo.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) {
                monitor.continuar();
                fecharAviso();
            }
        });
        atualizarTexto();
        contagem.start();
        dialogo.setVisible(true);
    }

    private void atualizarTexto() {
        if (texto == null) return;
        long s = Math.max(0, sessao.restante().toSeconds());
        texto.setText("<html><div style='width:340px'>Por segurança, sua sessão será encerrada em <b>" + s
                + " s</b> por falta de uso. Clique em \"Continuar conectado\" para seguir.</div></html>");
    }

    private void fecharAviso() {
        contagem.stop();
        if (dialogo != null) {
            dialogo.dispose();
            dialogo = null;
            texto = null;
        }
    }
}
