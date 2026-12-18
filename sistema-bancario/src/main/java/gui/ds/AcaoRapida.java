package gui.ds;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import javax.swing.JComponent;

/** Atalho: ícone dentro de um círculo e o rótulo embaixo. */
public class AcaoRapida extends JComponent {
    private final Icones.Nome icone;
    private final String rotulo;
    private boolean sobre, pressionado;

    public AcaoRapida(Icones.Nome icone, String rotulo, Runnable acao) {
        this.icone = icone;
        this.rotulo = rotulo;
        setOpaque(false);
        setFocusable(true);
        setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { sobre = false; pressionado = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { pressionado = true; repaint(); }
            @Override public void mouseReleased(MouseEvent e) { pressionado = false; repaint(); }
            @Override public void mouseClicked(MouseEvent e) { if (isEnabled() && acao != null) acao.run(); }
        });
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if ((e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) && acao != null) acao.run();
            }
        });
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
        });
    }

    @Override public Dimension getPreferredSize() { return new Dimension(Math.max(72, getFontMetrics(getFont()).stringWidth(rotulo) + 8), 88); }

    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int d = 52, cx = (getWidth() - d) / 2, cy = 4;
        Color base = Tokens.misturar(Tokens.primaria(), Tokens.superficie(), pressionado ? 0.30 : sobre ? 0.22 : 0.13);
        g.setColor(base);
        g.fill(new Ellipse2D.Double(cx, cy, d, d));
        if (isFocusOwner()) {
            g.setColor(Tokens.acento());
            g.setStroke(new java.awt.BasicStroke(2f));
            g.draw(new Ellipse2D.Double(cx - 2, cy - 2, d + 4, d + 4));
        }
        Icones.icone(icone, 24, Tokens.acento()).paintIcon(this, g, cx + (d - 24) / 2, cy + (d - 24) / 2);
        g.setFont(getFont());
        g.setColor(Tokens.texto());
        FontMetrics fm = g.getFontMetrics();
        String t = Desenho.cortar(rotulo, fm, getWidth());
        g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2f, cy + d + 8 + fm.getAscent());
        g.dispose();
    }
}
