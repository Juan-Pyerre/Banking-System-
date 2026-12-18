package gui.ds;

import javax.swing.JComponent;
import javax.swing.Timer;

/** Animação curta de entrada dos gráficos (0 a 1 com desaceleração). Só anima se o componente estiver visível. */
final class EntradaAnimada {
    private double progresso = 1;
    private Timer timer;
    private final JComponent alvo;

    EntradaAnimada(JComponent alvo) { this.alvo = alvo; }

    double valor() { return progresso; }

    void iniciar() {
        if (timer != null) timer.stop();
        if (!alvo.isShowing()) { progresso = 1; return; }
        progresso = 0;
        long inicio = System.nanoTime();
        timer = new Timer(16, e -> {
            double t = Math.min(1, (System.nanoTime() - inicio) / 550_000_000.0);
            progresso = 1 - Math.pow(1 - t, 3);
            alvo.repaint();
            if (t >= 1) ((Timer) e.getSource()).stop();
        });
        timer.start();
    }
}
