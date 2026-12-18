package gui;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import servico.SessaoCliente;

/**
 * Vigia o mouse e o teclado dentro da janela da {@code raiz} e encerra a sessão por inatividade (Q7):
 * avisa quando faltam 30 s e expira quando o tempo acaba. Chame {@link #parar()} ao sair para não vazar o listener.
 */
public final class MonitorInatividade {
    private static final long MASCARA = AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK
            | AWTEvent.MOUSE_WHEEL_EVENT_MASK | AWTEvent.KEY_EVENT_MASK;

    private final Component raiz;
    private final SessaoCliente sessao;
    private final Runnable aoAvisar;
    private final Runnable aoExpirar;
    private final Timer relogio;
    private final AWTEventListener ouvinte;
    private boolean avisado;
    private boolean ativo;
    private boolean expirado;

    public MonitorInatividade(Component raiz, SessaoCliente sessao, Runnable aoAvisar, Runnable aoExpirar) {
        this.raiz = raiz;
        this.sessao = sessao;
        this.aoAvisar = aoAvisar;
        this.aoExpirar = aoExpirar;
        this.relogio = new Timer(1000, e -> verificar());
        this.relogio.setInitialDelay(1000);
        this.ouvinte = evento -> {
            if (avisado) return; // com o aviso aberto, só "Continuar conectado" renova a sessão
            if (evento instanceof MouseEvent me && me.getID() == MouseEvent.MOUSE_ENTERED) return;
            if (pertenceARaiz(evento.getSource())) sessao.registrarAtividade();
        };
    }

    /** Começa a vigiar. Pode ser chamado de novo depois de {@link #parar()}. */
    public void iniciar() {
        if (ativo) return;
        ativo = true;
        avisado = false;
        expirado = false;
        sessao.registrarAtividade();
        Toolkit.getDefaultToolkit().addAWTEventListener(ouvinte, MASCARA);
        relogio.start();
    }

    /** Para o relógio e solta o listener global. Obrigatório ao sair ou fechar. */
    public void parar() {
        ativo = false;
        relogio.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(ouvinte);
    }

    /** "Continuar conectado": registra atividade e some com o aviso. */
    public void continuar() {
        sessao.registrarAtividade();
        avisado = false;
    }

    private void verificar() {
        if (!ativo || expirado) return;
        if (sessao.expirou()) {
            expirado = true;
            parar();
            aoExpirar.run();
        } else if (sessao.emAviso()) {
            if (!avisado) {
                avisado = true;
                aoAvisar.run();
            }
        } else {
            avisado = false;
        }
    }

    private boolean pertenceARaiz(Object fonte) {
        if (!(fonte instanceof Component c)) return false;
        Window janela = SwingUtilities.getWindowAncestor(raiz);
        if (janela == null) return false;
        return SwingUtilities.getWindowAncestor(c) == janela || c == janela
                || (c instanceof Window w && w.getOwner() == janela);
    }
}
