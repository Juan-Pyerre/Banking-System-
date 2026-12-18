package gui.mobile;

import gui.ds.Icones;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** O desenho do smartphone (corpo, bordas, botões laterais, sombra) com a tela do app no meio e o botão de fechar. */
final class Corpo extends JPanel {
    static final int MARGEM_X = 24, MARGEM_TOPO = 44, MARGEM_BASE = 24, BORDA = 14;
    static final int CORPO_L = AppCelular.LARGURA + 2 * BORDA, CORPO_A = AppCelular.ALTURA + 2 * BORDA;
    static final int LARGURA = CORPO_L + 2 * MARGEM_X;      // 466
    static final int ALTURA = CORPO_A + MARGEM_TOPO + MARGEM_BASE;   // 940
    static final int RAIO_CORPO = 116;  // diâmetro do arco (raio de 58 px)
    static final Color BORDA_ESCURA = new Color(0x0B0A12);

    private final Runnable aoFechar;
    private boolean sobreFechar;
    private java.awt.Point origemArraste;
    private java.awt.Point origemJanela;

    Corpo(AppCelular tela, Runnable aoFechar) {
        super(null);
        this.aoFechar = aoFechar;
        setOpaque(false);
        setPreferredSize(new Dimension(LARGURA, ALTURA));
        Sobreposicao sobre = new Sobreposicao();
        sobre.setBounds(MARGEM_X + BORDA, MARGEM_TOPO + BORDA, AppCelular.LARGURA, AppCelular.ALTURA);
        tela.setBounds(MARGEM_X + BORDA, MARGEM_TOPO + BORDA, AppCelular.LARGURA, AppCelular.ALTURA);
        add(sobre);
        add(tela);

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (botaoFechar().contains(e.getPoint())) {
                    Corpo.this.aoFechar.run();
                    return;
                }
                Window w = SwingUtilities.getWindowAncestor(Corpo.this);
                if (w == null) return;
                origemArraste = new java.awt.Point(e.getXOnScreen(), e.getYOnScreen());
                origemJanela = w.getLocation();
            }

            @Override public void mouseDragged(MouseEvent e) {
                Window w = SwingUtilities.getWindowAncestor(Corpo.this);
                if (w == null || origemArraste == null) return;
                w.setLocation(origemJanela.x + e.getXOnScreen() - origemArraste.x, origemJanela.y + e.getYOnScreen() - origemArraste.y);
            }

            @Override public void mouseReleased(MouseEvent e) { origemArraste = null; }

            @Override public void mouseMoved(MouseEvent e) {
                boolean s = botaoFechar().contains(e.getPoint());
                if (s != sobreFechar) { sobreFechar = s; repaint(botaoFechar().getBounds()); }
                setCursor(s ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }

            @Override public void mouseExited(MouseEvent e) { if (sobreFechar) { sobreFechar = false; repaint(); } }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    @Override public boolean isOptimizedDrawingEnabled() { return false; }

    private static java.awt.geom.Ellipse2D botaoFechar() {
        return new java.awt.geom.Ellipse2D.Float(LARGURA - MARGEM_X - 30, 8, 30, 30);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        int x = MARGEM_X, y = MARGEM_TOPO;
        // sombra suave
        for (int i = 0; i < 9; i++) {
            g.setColor(new Color(0, 0, 0, 9));
            int d = i * 2;
            g.fill(new RoundRectangle2D.Float(x - d + 2, y - d + 12, CORPO_L + 2 * d - 4, CORPO_A + 2 * d - 4, RAIO_CORPO + d, RAIO_CORPO + d));
        }
        // botões laterais
        g.setColor(new Color(0x2A2A34));
        g.fillRoundRect(x - 3, y + 150, 5, 44, 3, 3);
        g.fillRoundRect(x - 3, y + 206, 5, 64, 3, 3);
        g.fillRoundRect(x + CORPO_L - 2, y + 230, 5, 92, 3, 3);
        // corpo
        g.setPaint(new GradientPaint(x, y, new Color(0x2B2B36), x + CORPO_L, y + CORPO_A, new Color(0x121218)));
        g.fill(new RoundRectangle2D.Float(x, y, CORPO_L, CORPO_A, RAIO_CORPO, RAIO_CORPO));
        g.setColor(new Color(0x4A4A58));
        g.setStroke(new java.awt.BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Float(x + 0.75f, y + 0.75f, CORPO_L - 1.5f, CORPO_A - 1.5f, RAIO_CORPO, RAIO_CORPO));
        // borda preta ao redor da tela
        g.setColor(BORDA_ESCURA);
        Area moldura = new Area(new RoundRectangle2D.Float(x + 3, y + 3, CORPO_L - 6, CORPO_A - 6, RAIO_CORPO - 4, RAIO_CORPO - 4));
        moldura.subtract(new Area(new RoundRectangle2D.Float(x + BORDA, y + BORDA, AppCelular.LARGURA, AppCelular.ALTURA,
                AppCelular.RAIO_TELA * 2, AppCelular.RAIO_TELA * 2)));
        g.fill(moldura);
        // botão de fechar (fora da tela)
        java.awt.geom.Ellipse2D b = botaoFechar();
        g.setColor(new Color(20, 14, 34, sobreFechar ? 235 : 170));
        g.fill(b);
        g.setColor(new Color(255, 255, 255, 60));
        g.draw(b);
        Icones.icone(Icones.Nome.FECHAR, 16, Color.WHITE).paintIcon(this, g, (int) b.getX() + 7, (int) b.getY() + 7);
        g.dispose();
    }

    /** Cantos da tela, ilha ("notch") e barra de início por cima do conteúdo; não recebe o mouse. */
    private static final class Sobreposicao extends JComponent {
        @Override public boolean contains(int x, int y) { return false; }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tela.qualidade(g);
            int w = getWidth(), h = getHeight();
            Area cantos = new Area(new java.awt.Rectangle(0, 0, w, h));
            cantos.subtract(new Area(new RoundRectangle2D.Float(0, 0, w, h, AppCelular.RAIO_TELA * 2, AppCelular.RAIO_TELA * 2)));
            // só dentro do corpo: a quina da tela passaria da borda arredondada do aparelho
            cantos.intersect(new Area(new RoundRectangle2D.Float(3 - BORDA, 3 - BORDA, CORPO_L - 6, CORPO_A - 6,
                    RAIO_CORPO - 4, RAIO_CORPO - 4)));
            g.setColor(BORDA_ESCURA);
            g.fill(cantos);
            // ilha
            g.setColor(new Color(0x050508));
            g.fillRoundRect((w - 120) / 2, 11, 120, 34, 34, 34);
            g.setColor(new Color(0x14141C));
            g.fillOval((w + 120) / 2 - 30, 20, 16, 16);
            g.setColor(new Color(0x232A44));
            g.fillOval((w + 120) / 2 - 26, 24, 8, 8);
            // barra de início
            g.setColor(Cores.alfa(Cores.texto(), 170));
            g.fillRoundRect((w - 134) / 2, h - 12, 134, 5, 5, 5);
            g.dispose();
        }
    }
}
