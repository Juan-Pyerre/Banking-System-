package gui.mobile;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;

/** Barra de uso do limite (0 a 1); fica laranja a partir de 80% e vermelha quando acaba. */
final class BarraUso extends JComponent {
    private final double fracao;

    BarraUso(double fracao) { this.fracao = Math.max(0, Math.min(1, fracao)); }

    @Override public Dimension getPreferredSize() { return new Dimension(300, 10); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 10); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        g.setColor(Cores.trilho());
        g.fillRoundRect(0, 0, getWidth(), 10, 10, 10);
        if (fracao > 0) {
            g.setColor(fracao >= 1 ? Cores.erro() : fracao >= 0.8 ? Cores.aviso() : Cores.primaria());
            g.fillRoundRect(0, 0, Math.max(10, (int) Math.round(getWidth() * fracao)), 10, 10, 10);
        }
        g.dispose();
    }
}
