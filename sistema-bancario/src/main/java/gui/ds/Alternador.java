package gui.ds;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.Timer;

/** Chave liga/desliga com a bolinha animada. */
public class Alternador extends JComponent {
    private boolean ligado;
    private double posicao;
    private final Consumer<Boolean> aoMudar;
    private Timer animacao;

    public Alternador(boolean ligado, Consumer<Boolean> aoMudar) {
        this.ligado = ligado;
        this.posicao = ligado ? 1 : 0;
        this.aoMudar = aoMudar;
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (isEnabled()) alternar(); }
        });
        addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_SPACE && isEnabled()) alternar();
            }
        });
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
        });
    }

    private void alternar() {
        ligado(!ligado);
        if (aoMudar != null) aoMudar.accept(ligado);
    }

    public boolean ligado() { return ligado; }

    public void ligado(boolean l) {
        if (ligado == l) return;
        ligado = l;
        if (animacao != null) animacao.stop();
        if (!isShowing()) { posicao = l ? 1 : 0; repaint(); return; }
        animacao = new Timer(15, e -> {
            double alvo = ligado ? 1 : 0;
            posicao += Math.signum(alvo - posicao) * 0.2;
            if (Math.abs(alvo - posicao) < 0.2) { posicao = alvo; ((Timer) e.getSource()).stop(); }
            repaint();
        });
        animacao.start();
    }

    @Override public Dimension getPreferredSize() { return new Dimension(46, 26); }

    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int w = 44, h = 24, x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
        java.awt.Color off = Tokens.borda(), on = Tokens.primaria();
        g.setColor(Tokens.misturar(on, off, posicao));
        if (!isEnabled()) g.setComposite(Desenho.alfa(0.5f));
        g.fill(Desenho.rr(x, y, w, h, h / 2.0));
        double bx = x + 3 + (w - h) * posicao;
        g.setColor(Tokens.sombra());
        g.fill(new java.awt.geom.Ellipse2D.Double(bx, y + 4, h - 6, h - 6));
        g.setColor(java.awt.Color.WHITE);
        g.fill(new java.awt.geom.Ellipse2D.Double(bx, y + 3, h - 6, h - 6));
        if (isFocusOwner()) {
            g.setComposite(Desenho.alfa(1));
            g.setColor(Tokens.LILAS);
            g.setStroke(new java.awt.BasicStroke(2f));
            g.draw(Desenho.rr(x - 2, y - 2, w + 4, h + 4, h / 2.0 + 2));
        }
        g.dispose();
    }
}
