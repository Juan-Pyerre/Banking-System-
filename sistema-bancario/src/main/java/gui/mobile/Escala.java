package gui.mobile;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.JComponent;
import javax.swing.JLayer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.plaf.LayerUI;

/**
 * Reduz o celular inteiro em telas baixas (Q9). A tela é pintada em tamanho real e desenhada reduzida; o mouse é
 * recebido por uma camada transparente por cima e reenviado, já em coordenadas reais, ao componente certo.
 */
final class Escala {
    private final double escala;
    private final int largura, altura;
    private final JComponent vista;
    private Component capturado, sobre;

    private final JLayer<JComponent> camada;

    private Escala(JComponent vista, double escala, int largura, int altura) {
        this.camada = new JLayer<>(vista);
        this.vista = vista;
        this.escala = escala;
        this.largura = largura;
        this.altura = altura;
        camada.setPreferredSize(new Dimension((int) Math.round(largura * escala), (int) Math.round(altura * escala)));
        camada.setUI(new LayerUI<JComponent>() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.scale(Escala.this.escala, Escala.this.escala);
                // pinta a vista (tamanho natural) direto: o paint da camada recortaria no tamanho já reduzido
                Escala.this.vista.paint(g2);
                g2.dispose();
            }

            @Override public void paintImmediately(int x, int y, int w, int h, JLayer<? extends JComponent> l) {
                l.paintImmediately(0, 0, l.getWidth(), l.getHeight());
            }

            @Override public void doLayout(JLayer<? extends JComponent> l) {
                Escala.this.vista.setBounds(0, 0, Escala.this.largura, Escala.this.altura);
                l.getGlassPane().setBounds(0, 0, l.getWidth(), l.getHeight());
            }
        });
        JPanel vidro = camada.getGlassPane();
        vidro.setOpaque(false);
        vidro.setVisible(true);
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                Component alvo = alvo(e);
                capturado = alvo;
                encaminhar(e, alvo, MouseEvent.MOUSE_PRESSED);
            }
            @Override public void mouseReleased(MouseEvent e) {
                Component alvo = capturado != null ? capturado : alvo(e);
                encaminhar(e, alvo, MouseEvent.MOUSE_RELEASED);
                if (alvo == alvo(e)) encaminhar(e, alvo, MouseEvent.MOUSE_CLICKED);
                capturado = null;
            }
            @Override public void mouseDragged(MouseEvent e) {
                encaminhar(e, capturado != null ? capturado : alvo(e), MouseEvent.MOUSE_DRAGGED);
            }
            @Override public void mouseMoved(MouseEvent e) {
                Component alvo = alvo(e);
                if (alvo != sobre) {
                    if (sobre != null) encaminhar(e, sobre, MouseEvent.MOUSE_EXITED);
                    sobre = alvo;
                    if (sobre != null) encaminhar(e, sobre, MouseEvent.MOUSE_ENTERED);
                }
                encaminhar(e, alvo, MouseEvent.MOUSE_MOVED);
                Cursor c = alvo == null ? Cursor.getDefaultCursor() : alvo.getCursor();
                vidro.setCursor(c);
            }
            @Override public void mouseExited(MouseEvent e) {
                if (sobre != null) encaminhar(e, sobre, MouseEvent.MOUSE_EXITED);
                sobre = null;
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                Point p = logico(e.getPoint());
                Component fundo = SwingUtilities.getDeepestComponentAt(Escala.this.vista, p.x, p.y);
                if (fundo == null) return;
                Point q = SwingUtilities.convertPoint(Escala.this.vista, p, fundo);
                fundo.dispatchEvent(new MouseWheelEvent(fundo, e.getID(), e.getWhen(), e.getModifiersEx(), q.x, q.y,
                        e.getXOnScreen(), e.getYOnScreen(), e.getClickCount(), false, e.getScrollType(), e.getScrollAmount(),
                        e.getWheelRotation(), e.getPreciseWheelRotation()));
            }
        };
        vidro.addMouseListener(ma);
        vidro.addMouseMotionListener(ma);
        vidro.addMouseWheelListener(ma);
    }

    /** Converte da tela real para as coordenadas do celular em tamanho natural. */
    private Point logico(Point p) { return new Point((int) Math.round(p.x / escala), (int) Math.round(p.y / escala)); }

    /** O componente mais interno, sob o ponto, que realmente escuta o mouse (ou o próprio corpo do celular). */
    private Component alvo(MouseEvent e) {
        Point p = logico(e.getPoint());
        Component c = SwingUtilities.getDeepestComponentAt(vista, p.x, p.y);
        while (c != null && c != vista && c.getMouseListeners().length == 0 && c.getMouseMotionListeners().length == 0) c = c.getParent();
        return c == null ? vista : c;
    }

    private void encaminhar(MouseEvent e, Component alvo, int id) {
        if (alvo == null) return;
        Point p = SwingUtilities.convertPoint(vista, logico(e.getPoint()), alvo);
        alvo.dispatchEvent(new MouseEvent(alvo, id, e.getWhen(), e.getModifiersEx(), p.x, p.y, e.getXOnScreen(), e.getYOnScreen(),
                e.getClickCount(), false, e.getButton()));
    }

    /** Envolve o celular (tamanho natural largura x altura) numa camada reduzida pela escala. */
    static JLayer<JComponent> de(JComponent vista, double escala, int largura, int altura) {
        return new Escala(vista, escala, largura, altura).camada;
    }
}
