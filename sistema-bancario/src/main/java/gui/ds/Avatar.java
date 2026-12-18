package gui.ds;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import javax.swing.JComponent;

/** Iniciais do nome dentro de um círculo com o gradiente da marca. */
public class Avatar extends JComponent {
    private final String iniciais;
    private final int tamanho;

    public Avatar(String nome, int tamanho) {
        this.tamanho = tamanho;
        this.iniciais = iniciais(nome);
        setOpaque(false);
    }

    static String iniciais(String nome) {
        if (nome == null || nome.isBlank()) return "?";
        String[] p = nome.trim().split("\\s+");
        String a = p[0].substring(0, 1);
        String b = p.length > 1 ? p[p.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    @Override public Dimension getPreferredSize() { return new Dimension(tamanho, tamanho); }

    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int d = Math.min(getWidth(), getHeight()), x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
        g.setPaint(Tokens.gradienteMarca(x, y, x + d, y + d));
        g.fill(new Ellipse2D.Double(x, y, d, d));
        g.setColor(java.awt.Color.WHITE);
        g.setFont(Tokens.fonte(Font.BOLD, Math.max(10, d * 0.38f)));
        Desenho.textoCentralizado(g, iniciais, x, y, d, d);
        g.dispose();
    }
}
