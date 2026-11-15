package gui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Painel com o visual de cartão da marca (fundo do tema, contorno e sombra suave). */
class CartaoSimples extends JPanel {
    CartaoSimples(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 18, 20, 20));
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setColor(Ui.SOMBRA);
        g.fillRoundRect(2, 4, w - 5, h - 7, 20, 20);
        g.setColor(Ui.CARTAO);
        g.fillRoundRect(0, 0, w - 4, h - 6, 18, 18);
        g.setColor(Ui.BORDA);
        g.drawRoundRect(0, 0, w - 5, h - 7, 18, 18);
        g.dispose();
    }
}
