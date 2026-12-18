package gui.ds;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

/** Ferramentas de desenho comuns aos componentes (pacote). */
final class Desenho {
    private Desenho() { }

    static Graphics2D g2(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g2;
    }

    static Shape rr(double x, double y, double w, double h, double raio) {
        return new RoundRectangle2D.Double(x, y, w, h, raio * 2, raio * 2);
    }

    /** Sombra suave: várias camadas de retângulos arredondados cada vez maiores e mais transparentes. */
    static void sombra(Graphics2D g, double x, double y, double w, double h, double raio, int camadas, int deslocY, Color base) {
        Object antigo = g.getComposite();
        int a = base.getAlpha();
        for (int i = camadas; i >= 1; i--) {
            double fator = 1.0 - (double) (i - 1) / camadas;
            int alfa = (int) Math.max(1, a * fator * fator / camadas * 1.6);
            g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.min(255, alfa)));
            g.fill(rr(x - i, y - i + deslocY, w + 2 * i, h + 2 * i, raio + i));
        }
        g.setComposite((java.awt.Composite) antigo);
    }

    static void textoCentralizado(Graphics2D g, String t, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(t, x + (w - fm.stringWidth(t)) / 2f, y + (h - fm.getHeight()) / 2f + fm.getAscent());
    }

    static String cortar(String t, FontMetrics fm, int largura) {
        if (t == null || fm.stringWidth(t) <= largura) return t;
        String r = t;
        while (r.length() > 1 && fm.stringWidth(r + "…") > largura) r = r.substring(0, r.length() - 1);
        return r + "…";
    }

    static AlphaComposite alfa(float a) { return AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a))); }
}
