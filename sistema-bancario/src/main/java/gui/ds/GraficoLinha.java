package gui.ds;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.JComponent;
import util.Dinheiro;

/** Gráfico de linha com área suave, marcador no último ponto e valor ao passar o mouse. */
public class GraficoLinha extends JComponent {
    public record Ponto(String rotulo, double valor) { }

    private List<Ponto> pontos = List.of();
    private int sobre = -1;
    private final EntradaAnimada anim = new EntradaAnimada(this);

    public GraficoLinha() {
        setOpaque(false);
        addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int n = pontos.size();
                if (n < 2) return;
                int esq = 8, dir = getWidth() - 8;
                int i = (int) Math.round((e.getX() - esq) * (n - 1.0) / Math.max(1, dir - esq));
                i = Math.max(0, Math.min(n - 1, i));
                if (i != sobre) { sobre = i; repaint(); }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) { sobre = -1; repaint(); }
        });
    }

    public void pontos(List<Ponto> p) { pontos = p == null ? List.of() : List.copyOf(p); sobre = -1; anim.iniciar(); repaint(); }

    @Override public Dimension getPreferredSize() { return new Dimension(360, 200); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int n = pontos.size();
        int w = getWidth(), h = getHeight();
        g.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
        FontMetrics fm = g.getFontMetrics();
        int base = h - fm.getHeight() - 6, topo = 16, esq = 8, dir = w - 8;
        // grade
        g.setColor(Tokens.divisor());
        g.setStroke(new BasicStroke(1f));
        for (int k = 0; k <= 3; k++) { int yy = base - (base - topo) * k / 3; g.drawLine(0, yy, w, yy); }
        if (n == 0) { g.dispose(); return; }
        double min = pontos.stream().mapToDouble(Ponto::valor).min().getAsDouble();
        double max = pontos.stream().mapToDouble(Ponto::valor).max().getAsDouble();
        if (max - min < 1e-9) { max = min + 1; min = min - 1; }
        double folga = (max - min) * 0.12;
        min -= folga; max += folga;
        double[] xs = new double[n], ys = new double[n];
        double prog = anim.valor();
        for (int i = 0; i < n; i++) {
            xs[i] = n == 1 ? (esq + dir) / 2.0 : esq + (dir - esq) * (double) i / (n - 1);
            double alvo = base - (base - topo) * (pontos.get(i).valor() - min) / (max - min);
            ys[i] = base - (base - alvo) * prog;
        }
        Path2D linha = new Path2D.Double();
        linha.moveTo(xs[0], ys[0]);
        for (int i = 1; i < n; i++) {
            double cx = (xs[i - 1] + xs[i]) / 2;
            linha.curveTo(cx, ys[i - 1], cx, ys[i], xs[i], ys[i]);
        }
        Path2D area = new Path2D.Double(linha);
        area.lineTo(xs[n - 1], base);
        area.lineTo(xs[0], base);
        area.closePath();
        Color c = Tokens.primaria();
        g.setPaint(new GradientPaint(0, topo, Tokens.comAlfa(c, Tema.escuro() ? 90 : 70), 0, base, Tokens.comAlfa(c, 0)));
        g.fill(area);
        g.setPaint(null);
        g.setColor(c);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(linha);
        // marcador: no ponto sob o mouse, senão no último
        int idx = sobre >= 0 ? sobre : n - 1;
        g.setColor(Tokens.superficie());
        g.fill(new Ellipse2D.Double(xs[idx] - 6, ys[idx] - 6, 12, 12));
        g.setColor(c);
        g.setStroke(new BasicStroke(2.6f));
        g.draw(new Ellipse2D.Double(xs[idx] - 5, ys[idx] - 5, 10, 10));
        // rótulos do eixo X: primeiro, meio e último
        g.setColor(Tokens.textoSuave());
        int[] marcas = n >= 3 ? new int[] {0, n / 2, n - 1} : n == 2 ? new int[] {0, 1} : new int[] {0};
        for (int i : marcas) {
            String r = pontos.get(i).rotulo();
            float tx = (float) Math.max(0, Math.min(w - fm.stringWidth(r), xs[i] - fm.stringWidth(r) / 2.0));
            g.drawString(r, tx, h - 3);
        }
        // balão com o valor
        if (sobre >= 0) {
            String v = Dinheiro.formatar(java.math.BigDecimal.valueOf(pontos.get(idx).valor()));
            String r = pontos.get(idx).rotulo();
            int bw = Math.max(fm.stringWidth(v), fm.stringWidth(r)) + 16, bh = fm.getHeight() * 2 + 10;
            double bx = Math.max(2, Math.min(w - bw - 2, xs[idx] - bw / 2.0));
            double by = Math.max(2, ys[idx] - bh - 12);
            g.setColor(Tokens.superficieAlta());
            g.fill(Desenho.rr(bx, by, bw, bh, 8));
            g.setColor(Tokens.borda());
            g.draw(Desenho.rr(bx + 0.5, by + 0.5, bw - 1, bh - 1, 8));
            g.setColor(Tokens.texto());
            g.drawString(v, (float) (bx + 8), (float) (by + 5 + fm.getAscent()));
            g.setColor(Tokens.textoSuave());
            g.drawString(r, (float) (bx + 8), (float) (by + 5 + fm.getHeight() + fm.getAscent()));
        }
        g.dispose();
    }
}
