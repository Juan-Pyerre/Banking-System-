package gui.ds;

import java.awt.Dimension;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;

/** Área de rolagem no visual da marca. */
public final class Rolagem {
    private Rolagem() { }

    public static JScrollPane de(JComponent c) {
        JScrollPane r = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        r.setBorder(new EmptyBorder(0, 0, 0, 0));
        r.setViewportBorder(null);
        r.setOpaque(false);
        r.putClientProperty("jy.rolagem", Boolean.TRUE);
        r.getViewport().setOpaque(false);
        r.getVerticalScrollBar().setUI(new BarraFinaUI());
        r.getHorizontalScrollBar().setUI(new BarraFinaUI());
        r.getVerticalScrollBar().setPreferredSize(new Dimension(12, 12));
        r.getHorizontalScrollBar().setPreferredSize(new Dimension(12, 12));
        r.getVerticalScrollBar().setUnitIncrement(16);
        r.getHorizontalScrollBar().setUnitIncrement(16);
        r.getVerticalScrollBar().setOpaque(false);
        r.getHorizontalScrollBar().setOpaque(false);
        return r;
    }
}
