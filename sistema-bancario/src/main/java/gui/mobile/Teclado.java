package gui.mobile;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Teclado numérico na tela. Entrega "0".."9" e "<" (apagar) a quem o usa; as teclas nunca tomam o foco. */
final class Teclado extends JPanel {
    private final int alturaTecla;

    Teclado(Consumer<String> aoTecla) { this(aoTecla, 56); }

    Teclado(Consumer<String> aoTecla, int alturaTecla) {
        super(new GridLayout(4, 3, 12, 8));
        this.alturaTecla = alturaTecla;
        setOpaque(false);
        for (String t : new String[] {"1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "<"}) {
            if (t.isEmpty()) add(new JPanel() { { setOpaque(false); } });
            else add(new Tecla(t, aoTecla));
        }
    }

    @Override public Dimension getPreferredSize() { return new Dimension(super.getPreferredSize().width, alturaTecla * 4 + 8 * 3); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    private static final class Tecla extends JComponent {
        private final String valor;
        private boolean sobre, pressionada;

        Tecla(String valor, Consumer<String> aoTecla) {
            this.valor = valor;
            setFocusable(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { sobre = false; pressionada = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressionada = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    boolean clicou = pressionada && contains(e.getPoint());
                    pressionada = false;
                    repaint();
                    if (clicou) aoTecla.accept(valor);
                }
            });
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean apagar = valor.equals("<");
            g.setColor(pressionada ? Cores.misturar(Cores.campo(), Cores.primaria(), 0.3f)
                    : sobre ? Cores.misturar(Cores.campo(), Cores.texto(), 0.08f) : Cores.campo());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            if (apagar) {
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g.setColor(Cores.texto());
                g.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                java.awt.Polygon p = new java.awt.Polygon(new int[] {cx - 14, cx - 6, cx + 13, cx + 13, cx - 6},
                        new int[] {cy, cy - 10, cy - 10, cy + 10, cy + 10}, 5);
                g.drawPolygon(p);
                g.drawLine(cx - 1, cy - 4, cx + 7, cy + 4);
                g.drawLine(cx + 7, cy - 4, cx - 1, cy + 4);
            } else {
                g.setFont(Cores.fonte(24, true));
                g.setColor(Cores.texto());
                FontMetrics fm = g.getFontMetrics();
                g.drawString(valor, (getWidth() - fm.stringWidth(valor)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            }
            g.dispose();
        }
    }
}
