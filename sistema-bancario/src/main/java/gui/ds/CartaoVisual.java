package gui.ds;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import javax.swing.JComponent;

/** Desenho de um cartão (proporção 1,586): gradiente da marca, chip, contactless, final, apelido e validade. */
public class CartaoVisual extends JComponent {
    private final String apelido, numero, validade, titular;
    private boolean bloqueado, cancelado;

    public CartaoVisual(String apelido, String numeroMascarado, String validade, String titular) {
        this.apelido = apelido == null ? "" : apelido;
        this.numero = numeroMascarado == null ? "" : numeroMascarado;
        this.validade = validade == null ? "" : validade;
        this.titular = titular == null ? "" : titular;
        setOpaque(false);
    }

    public void bloqueado(boolean b) { bloqueado = b; repaint(); }

    public void cancelado(boolean b) { cancelado = b; repaint(); }

    @Override public Dimension getPreferredSize() { return new Dimension(320, 202); }

    @Override public Dimension getMinimumSize() { return new Dimension(160, 101); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int aw = getWidth(), ah = getHeight();
        int w = Math.min(aw, (int) (ah * 1.586)), h = (int) (w / 1.586);
        int x = (aw - w) / 2, y = (ah - h) / 2;
        double s = w / 320.0;
        double raio = 18 * s;
        boolean inativo = bloqueado || cancelado;

        Desenho.sombra(g, x + 4, y + 4, w - 8, h - 8, raio, 6, 6, Tokens.comAlfa(Tokens.NOITE, 90));
        java.awt.Shape forma = Desenho.rr(x, y, w, h, raio);
        if (inativo) {
            g.setPaint(new GradientPaint(x, y, new Color(0x5B5870), x + w, y + h, new Color(0x2E2C3C)));
        } else {
            g.setPaint(new GradientPaint(x, y, Tokens.NOITE, x + w, y + h, new Color(0x6A45CC)));
        }
        g.fill(forma);
        g.setClip(forma);
        if (!inativo) {
            g.setPaint(new RadialGradientPaint((float) (x + w * 0.85), (float) (y + h * 0.1), (float) (w * 0.7),
                    new float[] {0f, 1f}, new Color[] {new Color(151, 223, 252, 90), new Color(151, 223, 252, 0)}));
            g.fillRect(x, y, w, h);
            g.setPaint(new RadialGradientPaint((float) (x + w * 0.1), (float) (y + h * 1.0), (float) (w * 0.6),
                    new float[] {0f, 1f}, new Color[] {new Color(133, 138, 227, 110), new Color(133, 138, 227, 0)}));
            g.fillRect(x, y, w, h);
        }
        Cartao.ondas(g, x, y, w, h);
        g.setClip(null);
        g.setColor(new Color(255, 255, 255, 40));
        g.setStroke(new BasicStroke((float) Math.max(1, s)));
        g.draw(Desenho.rr(x + 0.5, y + 0.5, w - 1, h - 1, raio));

        double px = x + 22 * s;
        // marca
        g.setColor(Color.WHITE);
        g.setFont(Tokens.fonte(Font.BOLD, (float) (17 * s)));
        g.drawString("JY Bank", (float) px, (float) (y + 36 * s));
        // apelido (canto direito)
        g.setFont(Tokens.fonte(Font.PLAIN, (float) (12 * s)));
        g.setColor(new Color(255, 255, 255, 215));
        String ap = Desenho.cortar(apelido, g.getFontMetrics(), (int) (w * 0.4));
        g.drawString(ap, (float) (x + w - 22 * s - g.getFontMetrics().stringWidth(ap)), (float) (y + 36 * s));

        // chip
        double cx = px, cy = y + 62 * s, cw = 40 * s, ch = 30 * s;
        g.setPaint(new GradientPaint((float) cx, (float) cy, new Color(0xF4D68A), (float) (cx + cw), (float) (cy + ch), new Color(0xC99A3E)));
        g.fill(Desenho.rr(cx, cy, cw, ch, 6 * s));
        g.setColor(new Color(120, 85, 20, 150));
        g.setStroke(new BasicStroke((float) Math.max(0.8, s * 0.9)));
        g.draw(Desenho.rr(cx, cy, cw, ch, 6 * s));
        g.drawLine((int) cx, (int) (cy + ch / 2), (int) (cx + cw), (int) (cy + ch / 2));
        g.drawLine((int) (cx + cw / 3), (int) cy, (int) (cx + cw / 3), (int) (cy + ch));
        g.drawLine((int) (cx + 2 * cw / 3), (int) cy, (int) (cx + 2 * cw / 3), (int) (cy + ch));
        // contactless
        g.setColor(new Color(255, 255, 255, 230));
        g.setStroke(new BasicStroke((float) (1.8 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double ox = cx + cw + 22 * s, oy = cy + ch / 2;
        for (int i = 1; i <= 3; i++) {
            double r = (6 + i * 5) * s;
            g.draw(new Arc2D.Double(ox - r, oy - r, 2 * r, 2 * r, -40, 80, Arc2D.OPEN));
        }

        // número
        g.setColor(Color.WHITE);
        g.setFont(Tokens.fonte(Font.BOLD, (float) (19 * s)));
        g.drawString(numero, (float) px, (float) (y + 128 * s));
        // titular e validade
        g.setFont(Tokens.fonte(Font.PLAIN, (float) (10 * s)));
        g.setColor(new Color(255, 255, 255, 170));
        g.drawString("TITULAR", (float) px, (float) (y + 156 * s));
        g.drawString("VALIDADE", (float) (x + w - 22 * s - g.getFontMetrics().stringWidth("VALIDADE")), (float) (y + 156 * s));
        g.setColor(Color.WHITE);
        g.setFont(Tokens.fonte(Font.BOLD, (float) (13 * s)));
        String tit = Desenho.cortar(titular.toUpperCase(), g.getFontMetrics(), (int) (w * 0.6));
        g.drawString(tit, (float) px, (float) (y + 174 * s));
        g.drawString(validade, (float) (x + w - 22 * s - g.getFontMetrics().stringWidth(validade)), (float) (y + 174 * s));

        if (inativo) {
            g.setColor(new Color(20, 15, 30, 110));
            g.fill(forma);
            double d = 40 * s, bx = x + w - 22 * s - d, by = y + 56 * s;
            g.setColor(new Color(255, 255, 255, 235));
            g.fill(new Ellipse2D.Double(bx, by, d, d));
            Icones.icone(cancelado ? Icones.Nome.FECHAR : Icones.Nome.CADEADO, (int) (22 * s), new Color(0x2E2C3C))
                    .paintIcon(this, g, (int) (bx + (d - 22 * s) / 2), (int) (by + (d - 22 * s) / 2));
            g.setColor(Color.WHITE);
            g.setFont(Tokens.fonte(Font.BOLD, (float) (9 * s)));
            Desenho.textoCentralizado(g, cancelado ? "CANCELADO" : "BLOQUEADO", (int) (bx - 20 * s), (int) (by + d + 1 * s), (int) (d + 40 * s), (int) (12 * s));
        }
        g.dispose();
    }
}
