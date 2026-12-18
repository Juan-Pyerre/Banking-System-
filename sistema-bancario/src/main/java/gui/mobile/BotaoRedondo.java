package gui.mobile;

import gui.ds.Icones;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/** Botão redondo só com ícone (voltar, copiar, fechar…). Área de toque de 44 px. */
final class BotaoRedondo extends JComponent {
    private final Icones.Nome icone;
    private final int tamanho;
    private boolean sobre, pressionado;
    private boolean preenchido = true;

    BotaoRedondo(Icones.Nome icone, String dica, Runnable acao) { this(icone, dica, acao, 44); }

    BotaoRedondo(Icones.Nome icone, String dica, Runnable acao, int tamanho) {
        this.icone = icone;
        this.tamanho = tamanho;
        setToolTipText(dica);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(false);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { sobre = false; pressionado = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { pressionado = true; repaint(); }
            @Override public void mouseReleased(MouseEvent e) {
                boolean ok = pressionado && contains(e.getPoint());
                pressionado = false;
                repaint();
                if (ok && acao != null) acao.run();
            }
        });
    }

    BotaoRedondo semFundo() { preenchido = false; return this; }

    @Override public Dimension getPreferredSize() { return new Dimension(tamanho, tamanho); }
    @Override public Dimension getMaximumSize() { return getPreferredSize(); }
    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        if (preenchido || sobre || pressionado) {
            g.setColor(pressionado ? Cores.misturar(Cores.campo(), Cores.primaria(), 0.3f)
                    : sobre ? Cores.misturar(Cores.campo(), Cores.texto(), 0.1f) : preenchido ? Cores.campo() : Cores.alfa(Cores.texto(), 14));
            g.fillOval(0, 0, getWidth(), getHeight());
        }
        int ic = 22;
        Icones.icone(icone, ic, Cores.texto()).paintIcon(this, g, (getWidth() - ic) / 2, (getHeight() - ic) / 2);
        g.dispose();
    }
}
