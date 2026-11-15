package gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** Ícones desenhados em vetor (sem depender de fonte ou imagem): pessoa, escudo com cadeado, livro, cofre. */
final class IconeMarca extends JComponent {
    enum Tipo { PESSOA, ESCUDO, CORRENTE, POUPANCA, SEGURANCA, FERRAMENTAS }

    private final Tipo tipo;
    private final int tamanho;

    IconeMarca(Tipo tipo, int tamanho) {
        this.tipo = tipo;
        this.tamanho = tamanho;
        setOpaque(false);
    }

    @Override public Dimension getPreferredSize() { return new Dimension(tamanho, tamanho); }

    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = Math.min(getWidth(), getHeight());
        g.setPaint(new GradientPaint(0, 0, Ui.ROXO, s, s, Ui.LILAS));
        g.fill(new Ellipse2D.Double(0, 0, s - 1, s - 1));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(Math.max(2f, s / 18f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double u = s / 100.0;
        switch (tipo) {
            case PESSOA -> {
                g.fill(new Ellipse2D.Double(38 * u, 24 * u, 24 * u, 24 * u));
                g.fill(new Arc2D.Double(26 * u, 52 * u, 48 * u, 40 * u, 0, 180, Arc2D.PIE));
            }
            case ESCUDO -> {
                var forma = new java.awt.geom.Path2D.Double();
                forma.moveTo(50 * u, 20 * u);
                forma.lineTo(74 * u, 30 * u);
                forma.lineTo(74 * u, 52 * u);
                forma.curveTo(74 * u, 68 * u, 62 * u, 76 * u, 50 * u, 82 * u);
                forma.curveTo(38 * u, 76 * u, 26 * u, 68 * u, 26 * u, 52 * u);
                forma.lineTo(26 * u, 30 * u);
                forma.closePath();
                g.draw(forma);
                g.fill(new RoundRectangle2D.Double(41 * u, 48 * u, 18 * u, 14 * u, 4 * u, 4 * u));
                g.draw(new Arc2D.Double(43 * u, 38 * u, 14 * u, 16 * u, 0, 180, Arc2D.OPEN));
            }
            case CORRENTE -> { // cartão
                g.draw(new RoundRectangle2D.Double(24 * u, 32 * u, 52 * u, 36 * u, 8 * u, 8 * u));
                g.fill(new RoundRectangle2D.Double(24 * u, 40 * u, 52 * u, 7 * u, 0, 0));
                g.fill(new RoundRectangle2D.Double(31 * u, 56 * u, 14 * u, 5 * u, 2 * u, 2 * u));
            }
            case POUPANCA -> { // moedas empilhadas
                for (int i = 0; i < 3; i++) {
                    g.fill(new RoundRectangle2D.Double(30 * u, (58 - i * 12) * u, 40 * u, 9 * u, 9 * u, 9 * u));
                }
            }
            case SEGURANCA -> { // cadeado
                g.fill(new RoundRectangle2D.Double(32 * u, 46 * u, 36 * u, 28 * u, 7 * u, 7 * u));
                g.draw(new Arc2D.Double(37 * u, 24 * u, 26 * u, 34 * u, 0, 180, Arc2D.OPEN));
            }
            case FERRAMENTAS -> { // lista de ações
                for (int i = 0; i < 3; i++) {
                    g.fill(new Ellipse2D.Double(28 * u, (30 + i * 16) * u, 7 * u, 7 * u));
                    g.fill(new RoundRectangle2D.Double(42 * u, (31 + i * 16) * u, 30 * u, 5 * u, 5 * u, 5 * u));
                }
            }
        }
        g.dispose();
    }
}
