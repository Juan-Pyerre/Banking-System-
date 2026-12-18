package gui.mobile;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.util.function.Supplier;
import javax.swing.JPanel;

/** Painel com cantos arredondados (cartão da tela). A cor é lida na hora de pintar. */
class Superficie extends JPanel {
    private final int raio;
    private Supplier<Color> fundo;
    private boolean borda;

    Superficie(int raio, Supplier<Color> fundo, LayoutManager layout) {
        super(layout);
        this.raio = raio;
        this.fundo = fundo;
        setOpaque(false);
    }

    Superficie(LayoutManager layout) { this(20, Cores::superficie, layout); }

    Superficie comBorda() { borda = true; return this; }
    void fundo(Supplier<Color> f) { fundo = f; repaint(); }

    /** Numa coluna o cartão nunca estica na vertical. */
    @Override public java.awt.Dimension getMaximumSize() {
        return isMaximumSizeSet() ? super.getMaximumSize() : new java.awt.Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (fundo != null) {
            g.setColor(fundo.get());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), raio * 2, raio * 2);
        }
        if (borda) {
            g.setColor(Cores.divisor());
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, raio * 2, raio * 2);
        }
        g.dispose();
    }
}
