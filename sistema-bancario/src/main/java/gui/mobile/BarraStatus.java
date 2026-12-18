package gui.mobile;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JComponent;
import javax.swing.Timer;

/** Barra de status do celular: hora real à esquerda; sinal, wi-fi e bateria à direita (a ilha fica por cima). */
final class BarraStatus extends JComponent {
    static final int ALTURA = 50;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final Timer relogio = new Timer(10_000, e -> repaint());

    BarraStatus() { setOpaque(false); }

    @Override public void addNotify() { super.addNotify(); relogio.start(); }
    @Override public void removeNotify() { relogio.stop(); super.removeNotify(); }

    @Override public Dimension getPreferredSize() { return new Dimension(390, ALTURA); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        g.setColor(Cores.texto());
        g.setFont(Cores.fonte(15.5f, true));
        FontMetrics fm = g.getFontMetrics();
        String hora = LocalTime.now().format(HORA);
        g.drawString(hora, 36, 31 + (fm.getAscent() - fm.getHeight() / 2) / 2 - 3);

        int w = getWidth();
        int cy = 25;
        // bateria
        int bx = w - 56;
        g.setStroke(new java.awt.BasicStroke(1.3f));
        g.setColor(Cores.alfa(Cores.texto(), 130));
        g.draw(new RoundRectangle2D.Float(bx, cy - 6, 25, 12, 4, 4));
        g.setColor(Cores.texto());
        g.fill(new RoundRectangle2D.Float(bx + 2, cy - 4, 17, 8, 2, 2));
        g.fillRoundRect(bx + 26, cy - 2, 2, 5, 1, 1);
        // wi-fi
        int wx = bx - 24;
        g.setStroke(new java.awt.BasicStroke(1.7f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double r = 4 + i * 4.2;
            g.draw(new Arc2D.Double(wx + 8 - r, cy + 5 - r, r * 2, r * 2, 45, 90, Arc2D.OPEN));
        }
        g.fillOval(wx + 6, cy + 3, 4, 4);
        // sinal
        int sx = wx - 26;
        for (int i = 0; i < 4; i++) {
            int altura = 4 + i * 3;
            g.fillRoundRect(sx + i * 5, cy + 6 - altura, 3, altura, 1, 1);
        }
        g.dispose();
    }
}
