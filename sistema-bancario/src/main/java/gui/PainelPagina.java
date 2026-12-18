package gui;

import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;

/** Página rolável na vertical que sempre ocupa a largura visível (nada fica cortado nem aparece barra horizontal). */
class PainelPagina extends JPanel implements Scrollable {

    PainelPagina(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    /** Rolagem sem moldura, sem barra horizontal. */
    JScrollPane rolagem() {
        JScrollPane r = gui.ds.Rolagem.de(this);
        r.setViewportBorder(null);
        r.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return r;
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

    @Override public int getScrollableUnitIncrement(Rectangle v, int o, int d) { return 16; }

    @Override public int getScrollableBlockIncrement(Rectangle v, int o, int d) { return Math.max(16, v.height - 16); }

    @Override public boolean getScrollableTracksViewportWidth() { return true; }

    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}