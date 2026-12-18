package gui.mobile;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Pilha de telas com animação curta de deslizar (180 ms). */
final class Navegador extends JPanel {
    private static final int DURACAO_MS = 180;

    private final List<Tela> pilha = new ArrayList<>();
    private final Runnable aoMudar;
    private Timer animacao;
    private Tela entrando, saindo;
    private boolean avancando;
    private long inicio;
    private float progresso = 1f;

    Navegador(Runnable aoMudar) {
        super(null);
        this.aoMudar = aoMudar;
        setOpaque(false);
    }

    int profundidade() { return pilha.size(); }

    Tela topo() { return pilha.isEmpty() ? null : pilha.get(pilha.size() - 1); }

    /** Substitui toda a pilha por uma tela (sem animação). */
    void raiz(Tela t) {
        terminarAnimacao();
        for (Tela antiga : pilha) antiga.aoSair();
        pilha.clear();
        removeAll();
        pilha.add(t);
        add(t);
        t.setBounds(0, 0, getWidth(), getHeight());
        t.aoMostrar();
        revalidate();
        repaint();
        aoMudar.run();
    }

    void empilhar(Tela nova) {
        terminarAnimacao();
        Tela atual = topo();
        pilha.add(nova);
        add(nova);
        nova.setBounds(getWidth(), 0, getWidth(), getHeight());
        nova.aoMostrar();
        iniciar(nova, atual, true);
        aoMudar.run();
    }

    /** Volta uma tela; false se já está na raiz. */
    boolean voltar() {
        if (pilha.size() < 2) return false;
        terminarAnimacao();
        Tela saiu = pilha.remove(pilha.size() - 1);
        Tela volta = topo();
        add(volta, 0);
        volta.setBounds(-getWidth() / 4, 0, getWidth(), getHeight());
        volta.aoMostrar();
        iniciar(volta, saiu, false);
        aoMudar.run();
        return true;
    }

    /** Volta até a raiz da pilha. */
    void voltarAoInicio() {
        terminarAnimacao();
        while (pilha.size() > 1) {
            Tela t = pilha.remove(pilha.size() - 1);
            t.aoSair();
            remove(t);
        }
        Tela r = topo();
        if (r != null) {
            if (r.getParent() != this) add(r);
            r.setBounds(0, 0, getWidth(), getHeight());
            r.aoMostrar();
        }
        revalidate();
        repaint();
        aoMudar.run();
    }

    boolean animando() { return animacao != null; }

    private void iniciar(Tela quemEntra, Tela quemSai, boolean avanca) {
        entrando = quemEntra;
        saindo = quemSai;
        avancando = avanca;
        inicio = System.currentTimeMillis();
        progresso = 0f;
        if (!isShowing()) { terminarAnimacao(); return; }
        animacao = new Timer(15, e -> passo());
        animacao.start();
        posicionar();
    }

    private void passo() {
        float t = Math.min(1f, (System.currentTimeMillis() - inicio) / (float) DURACAO_MS);
        progresso = 1f - (1f - t) * (1f - t) * (1f - t);
        if (t >= 1f) terminarAnimacao();
        else posicionar();
    }

    private void posicionar() {
        int w = getWidth(), h = getHeight();
        if (entrando == null) return;
        if (avancando) {
            entrando.setBounds(Math.round(w * (1f - progresso)), 0, w, h);
            if (saindo != null) saindo.setBounds(-Math.round(w * 0.25f * progresso), 0, w, h);
        } else {
            entrando.setBounds(-Math.round(w * 0.25f * (1f - progresso)), 0, w, h);
            if (saindo != null) saindo.setBounds(Math.round(w * progresso), 0, w, h);
        }
        repaint();
    }

    private void terminarAnimacao() {
        if (animacao != null) { animacao.stop(); animacao = null; }
        if (entrando != null || saindo != null) {
            Tela fim = topo();
            for (Component c : getComponents()) {
                if (c != fim) {
                    if (c instanceof Tela t && !pilha.contains(t)) t.aoSair();
                    remove(c);
                }
            }
            if (fim != null) fim.setBounds(0, 0, getWidth(), getHeight());
            entrando = null;
            saindo = null;
            progresso = 1f;
            revalidate();
            repaint();
        }
    }

    @Override public void doLayout() {
        if (animacao != null) { posicionar(); return; }
        for (Component c : getComponents()) c.setBounds(0, 0, getWidth(), getHeight());
    }
}
