package gui.ds;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Barra de rolagem fina, sem setas, com cursor arredondado que fica mais forte ao passar o mouse. */
public class BarraFinaUI extends BasicScrollBarUI {
    @Override protected JButton createDecreaseButton(int orientacao) { return semBotao(); }

    @Override protected JButton createIncreaseButton(int orientacao) { return semBotao(); }

    private static JButton semBotao() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        // trilho transparente: o cursor flutua sobre o conteúdo
    }

    @Override
    protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g = Desenho.g2(g0);
        boolean ativo = isThumbRollover() || isDragging;
        g.setColor(Tokens.comAlfa(Tokens.textoSuave(), ativo ? 150 : 80));
        boolean vertical = scrollbar.getOrientation() == java.awt.Adjustable.VERTICAL;
        int e = ativo ? 3 : 4;
        if (vertical) g.fill(Desenho.rr(r.x + e, r.y + 2, r.width - 2 * e, r.height - 4, (r.width - 2 * e) / 2.0));
        else g.fill(Desenho.rr(r.x + 2, r.y + e, r.width - 4, r.height - 2 * e, (r.height - 2 * e) / 2.0));
        g.dispose();
    }

    @Override public Dimension getPreferredSize(JComponent c) { return new Dimension(12, 12); }
}
