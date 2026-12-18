package gui.ds;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;

/** Barra de progresso arredondada (valor de 0 a 1). */
public class BarraProgresso extends JComponent {
    private double valor;
    private Color cor;

    public BarraProgresso() { setOpaque(false); }

    public void valor(double zeroAUm) { valor = Math.max(0, Math.min(1, zeroAUm)); repaint(); }

    public void cor(Color c) { cor = c; repaint(); }

    @Override public Dimension getPreferredSize() { return new Dimension(160, 8); }

    @Override public Dimension getMinimumSize() { return new Dimension(20, 8); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int w = getWidth(), h = Math.min(getHeight(), 8), y = (getHeight() - h) / 2;
        g.setColor(Tokens.trilho());
        g.fill(Desenho.rr(0, y, w, h, h / 2.0));
        if (valor > 0) {
            double largura = Math.max(h, w * valor);
            g.setColor(cor != null ? cor : Tokens.primaria());
            g.fill(Desenho.rr(0, y, largura, h, h / 2.0));
        }
        g.dispose();
    }
}
