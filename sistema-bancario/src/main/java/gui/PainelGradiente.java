package gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Painel de cabeçalho em cor sólida (Q15). O nome ficou por compatibilidade; a segunda cor é ignorada. */
class PainelGradiente extends JPanel {
    private final Color de;
    private final Color para;

    PainelGradiente(LayoutManager layout, Color de, Color para) {
        super(layout);
        this.de = de;
        this.para = para;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setColor(de);               // fundo sólido (Q15): sem degradê nem ondas
        g.fillRect(0, 0, w, h);
        g.dispose();
    }
}
