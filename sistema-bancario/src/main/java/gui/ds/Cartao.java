package gui.ds;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Superfície com cantos arredondados e sombra suave. */
public class Cartao extends JPanel {
    private static final int MARGEM = 6;

    private int nivel = 1;
    private boolean gradiente;
    private boolean sobre;
    private boolean clicavel;
    private int padding = Tokens.ESP_5;
    private JComponent conteudo;
    private JLabel rotuloTitulo;

    public Cartao() { this(null, null); }

    public Cartao(String titulo) { this(titulo, null); }

    public Cartao(String titulo, JComponent acaoDireita) {
        super(new BorderLayout(0, Tokens.ESP_3));
        setOpaque(false);
        atualizarBorda();
        if (titulo != null) {
            JPanel cab = new JPanel(new BorderLayout(Tokens.ESP_3, 0));
            cab.setOpaque(false);
            JLabel t = Textos.subtitulo(titulo);
            rotuloTitulo = t;
            cab.add(t, BorderLayout.CENTER);
            if (acaoDireita != null) cab.add(acaoDireita, BorderLayout.EAST);
            add(cab, BorderLayout.NORTH);
        }
    }

    private void atualizarBorda() {
        int m = nivel == 0 ? 1 : MARGEM;
        int base = nivel == 0 ? 0 : 1;
        setBorder(new EmptyBorder(m + padding, m + padding, m + padding + base * 2, m + padding));
    }

    public Cartao comConteudo(JComponent c) {
        if (conteudo != null) remove(conteudo);
        conteudo = c;
        add(c, BorderLayout.CENTER);
        revalidate();
        repaint();
        return this;
    }

    public Cartao comPadding(int px) { padding = px; atualizarBorda(); return this; }

    /** 0 = só borda, 1 = padrão, 2 = destaque. */
    public Cartao elevacao(int n) { nivel = Math.max(0, Math.min(2, n)); atualizarBorda(); repaint(); return this; }

    public Cartao destaque(boolean gradienteMarca) {
        gradiente = gradienteMarca;
        if (rotuloTitulo != null) rotuloTitulo.setForeground(gradienteMarca ? Color.WHITE : null);
        repaint();
        return this;
    }

    public Cartao aoClicar(Runnable acao) {
        clicavel = true;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { acao.run(); }
            @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { sobre = false; repaint(); }
        });
        return this;
    }

    public boolean comGradiente() { return gradiente; }

    @Override
    public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int m = nivel == 0 ? 1 : MARGEM;
        int w = getWidth() - 2 * m, h = getHeight() - 2 * m - (nivel == 0 ? 0 : 2);
        double r = Tokens.RAIO_G;
        if (nivel > 0) {
            int camadas = nivel == 2 ? 6 : 4;
            Color sb = Tokens.sombra();
            Desenho.sombra(g, m, m, w, h, r, camadas, nivel == 2 ? 4 : 2, sb);
        }
        if (gradiente) {
            g.setPaint(Tokens.gradienteMarca(m, m, m + w, m + h));
            g.fill(Desenho.rr(m, m, w, h, r));
            g.setClip(Desenho.rr(m, m, w, h, r));
            ondas(g, m, m, w, h);
            g.setClip(null);
        } else {
            g.setColor(sobre && clicavel ? Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.06) : fundoSuperficie());
            g.fill(Desenho.rr(m, m, w, h, r));
            g.setColor(Tokens.borda());
            g.setStroke(new BasicStroke(1f));
            g.draw(Desenho.rr(m + 0.5, m + 0.5, w - 1, h - 1, r));
        }
        g.dispose();
    }

    private Color fundoSuperficie() { return nivel == 2 ? Tokens.superficieAlta() : Tokens.superficie(); }

    /** Ondas finas decorativas por cima do gradiente. */
    static void ondas(Graphics2D g, int x0, int y0, int w, int h) {
        g.setStroke(new BasicStroke(1.2f));
        for (int k = 0; k < 5; k++) {
            Path2D onda = new Path2D.Double();
            for (double x = 0; x <= w; x += 4) {
                double y = y0 + h * 0.62 + (k - 2) * h * 0.08 + Math.sin(x / (90.0 + k * 20) + k * 0.8) * h * 0.14;
                if (x == 0) onda.moveTo(x0 + x, y); else onda.lineTo(x0 + x, y);
            }
            g.setColor(k % 2 == 0 ? new Color(151, 223, 252, 46) : new Color(133, 138, 227, 70));
            g.draw(onda);
        }
    }
}
