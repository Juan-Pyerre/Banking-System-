package gui.mobile;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/** Controle segmentado (uma opção escolhida por vez), usado em abas internas e filtros. */
final class Segmentos extends JComponent {
    private final String[] opcoes;
    private final IntConsumer aoEscolher;
    private int escolhida;

    Segmentos(int escolhida, IntConsumer aoEscolher, String... opcoes) {
        this.opcoes = opcoes;
        this.escolhida = escolhida;
        this.aoEscolher = aoEscolher;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int i = Math.min(opcoes.length - 1, Math.max(0, e.getX() * opcoes.length / Math.max(1, getWidth())));
                escolher(i);
            }
        });
    }

    void escolher(int i) {
        if (i == escolhida) return;
        escolhida = i;
        repaint();
        aoEscolher.accept(i);
    }

    int escolhida() { return escolhida; }

    @Override public Dimension getPreferredSize() { return new Dimension(342, 42); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 42); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        int w = getWidth(), h = getHeight(), n = opcoes.length;
        g.setColor(Cores.campo());
        g.fillRoundRect(0, 0, w, h, h, h);
        float larg = (w - 8f) / n;
        g.setColor(Cores.primaria());
        g.fillRoundRect(4 + Math.round(escolhida * larg), 4, Math.round(larg), h - 8, h - 8, h - 8);
        g.setFont(Cores.fonte(n > 4 ? 12.5f : 14, true));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < n; i++) {
            g.setColor(i == escolhida ? Cores.textoSobrePrimaria() : Cores.textoSuave());
            int cx = 4 + Math.round(i * larg + larg / 2);
            g.drawString(opcoes[i], cx - fm.stringWidth(opcoes[i]) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        }
        g.dispose();
    }
}
