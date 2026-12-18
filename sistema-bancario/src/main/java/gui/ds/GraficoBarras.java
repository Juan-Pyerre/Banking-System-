package gui.ds;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import javax.swing.JComponent;
import util.Dinheiro;

/** Gráfico de barras vertical ou horizontal com cantos arredondados e valores. */
public class GraficoBarras extends JComponent {
    public record Barra(String rotulo, double valor, Color cor) { }

    private List<Barra> barras = List.of();
    private boolean horizontal;
    private final EntradaAnimada anim = new EntradaAnimada(this);

    public GraficoBarras() { setOpaque(false); }

    public void dados(List<Barra> b) { barras = b == null ? List.of() : List.copyOf(b); anim.iniciar(); repaint(); }

    public void horizontal(boolean h) { horizontal = h; repaint(); }

    @Override public Dimension getPreferredSize() { return new Dimension(320, horizontal ? Math.max(120, barras.size() * 40 + 8) : 200); }

    private static String curto(double v) {
        if (Math.abs(v) >= 1_000_000) return String.format("%.1f mi", v / 1_000_000).replace('.', ',');
        if (Math.abs(v) >= 10_000) return String.format("%.0f mil", v / 1000);
        if (Math.abs(v) >= 1000) return String.format("%.1f mil", v / 1000).replace('.', ',');
        return String.format("%.0f", v);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        if (barras.isEmpty()) { g.dispose(); return; }
        double max = barras.stream().mapToDouble(Barra::valor).max().orElse(1);
        if (max <= 0) max = 1;
        double prog = anim.valor();
        g.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
        FontMetrics fm = g.getFontMetrics();
        int w = getWidth(), h = getHeight();
        if (horizontal) {
            int rotuloW = 0;
            for (Barra b : barras) rotuloW = Math.max(rotuloW, fm.stringWidth(b.rotulo()));
            rotuloW = Math.min(rotuloW + 10, w / 3);
            int valorW = fm.stringWidth(Dinheiro.formatar(java.math.BigDecimal.valueOf(max))) + 10;
            int area = Math.max(10, w - rotuloW - valorW);
            double passo = (double) h / barras.size();
            double alt = Math.min(18, passo * 0.5);
            for (int i = 0; i < barras.size(); i++) {
                Barra b = barras.get(i);
                double cy = passo * i + passo / 2;
                g.setColor(Tokens.textoSuave());
                g.drawString(Desenho.cortar(b.rotulo(), fm, rotuloW - 8), 0, (float) (cy + fm.getAscent() / 2f - 2));
                g.setColor(Tokens.trilho());
                g.fill(Desenho.rr(rotuloW, cy - alt / 2, area, alt, alt / 2));
                double bw = Math.max(b.valor() > 0 ? alt : 0, area * b.valor() / max * prog);
                g.setColor(b.cor() != null ? b.cor() : Tokens.primaria());
                if (bw > 0) g.fill(Desenho.rr(rotuloW, cy - alt / 2, bw, alt, alt / 2));
                g.setColor(Tokens.texto());
                g.drawString(Dinheiro.formatar(java.math.BigDecimal.valueOf(b.valor())), (float) (rotuloW + area + 8), (float) (cy + fm.getAscent() / 2f - 2));
            }
        } else {
            int base = h - fm.getHeight() - 6, topo = fm.getHeight() + 8;
            int area = Math.max(10, base - topo);
            g.setColor(Tokens.divisor());
            g.setStroke(new BasicStroke(1f));
            for (int k = 0; k <= 3; k++) {
                int yy = base - area * k / 3;
                g.drawLine(0, yy, w, yy);
            }
            double passo = (double) w / barras.size();
            double bw = Math.min(44, passo * 0.56);
            for (int i = 0; i < barras.size(); i++) {
                Barra b = barras.get(i);
                double cx = passo * i + passo / 2;
                double bh = b.valor() <= 0 ? 0 : Math.max(6, area * b.valor() / max * prog);
                Color cor = b.cor() != null ? b.cor() : Tokens.primaria();
                if (bh > 0) {
                    g.setPaint(new java.awt.GradientPaint(0, (float) (base - bh), cor, 0, base, Tokens.misturar(cor, Tokens.superficie(), 0.62)));
                    g.fill(topoArredondado(cx - bw / 2, base - bh, bw, bh));
                    g.setPaint(null);
                    g.setColor(Tokens.texto());
                    g.setFont(Tokens.fonte(Font.BOLD, 11));
                    String v = curto(b.valor());
                    g.drawString(v, (float) (cx - g.getFontMetrics().stringWidth(v) / 2.0), (float) (base - bh - 5));
                    g.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
                }
                g.setColor(Tokens.textoSuave());
                String r = Desenho.cortar(b.rotulo(), fm, (int) passo - 4);
                g.drawString(r, (float) (cx - fm.stringWidth(r) / 2.0), h - 3);
            }
        }
        g.dispose();
    }

    private static java.awt.geom.Area topoArredondado(double x, double y, double w, double h) {
        java.awt.geom.Area a = new java.awt.geom.Area(Desenho.rr(x, y, w, h + 10, Math.min(8, w / 2)));
        a.intersect(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(x, y, w, h)));
        return a;
    }
}
