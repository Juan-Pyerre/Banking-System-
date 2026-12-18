package gui.mobile;

import gui.ds.Icones;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;

/** Barra de abas inferior: 5 ícones com rótulo; a aba atual fica destacada. */
final class BarraAbas extends JComponent {
    static final int ALTURA = 84;

    private final Consumer<Aba> aoEscolher;
    private Aba atual = Aba.INICIO;
    private int sobre = -1;

    BarraAbas(Consumer<Aba> aoEscolher) {
        this.aoEscolher = aoEscolher;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int i = indice(e.getX());
                if (i >= 0 && e.getY() < ALTURA - 20) BarraAbas.this.aoEscolher.accept(Aba.values()[i]);
            }
            @Override public void mouseExited(MouseEvent e) { sobre = -1; repaint(); }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { sobre = indice(e.getX()); repaint(); }
        });
    }

    void atual(Aba a) { atual = a; repaint(); }

    private int indice(int x) {
        int n = Aba.values().length;
        int i = x * n / Math.max(1, getWidth());
        return i >= 0 && i < n ? i : -1;
    }

    @Override public Dimension getPreferredSize() { return new Dimension(390, ALTURA); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        g.setColor(Cores.superficie());
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(Cores.divisor());
        g.fillRect(0, 0, getWidth(), 1);
        Aba[] abas = Aba.values();
        int larg = getWidth() / abas.length;
        g.setFont(Cores.fonte(11.5f, true));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < abas.length; i++) {
            boolean ativa = abas[i] == atual;
            int cx = i * larg + larg / 2;
            if (ativa) {
                g.setColor(Cores.alfa(Cores.primaria(), Cores.escuro() ? 55 : 32));
                g.fillRoundRect(cx - 30, 8, 60, 32, 32, 32);
            } else if (i == sobre) {
                g.setColor(Cores.alfa(Cores.texto(), 14));
                g.fillRoundRect(cx - 30, 8, 60, 32, 32, 32);
            }
            java.awt.Color cor = ativa ? Cores.primaria() : Cores.textoSuave();
            Icones.icone(abas[i].icone, 22, cor).paintIcon(this, g, cx - 11, 13);
            g.setColor(cor);
            g.drawString(abas[i].rotulo, cx - fm.stringWidth(abas[i].rotulo) / 2, 56);
        }
        g.dispose();
    }
}
