package gui.mobile;

import gui.ds.CartaoVisual;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.Timer;

/** Carrossel de cartões: arraste (ou toque no cartão vizinho / nos pontos) para trocar. */
final class Carrossel extends JComponent {
    static final int LARGURA_CARTAO = 300, ALTURA_CARTAO = 189, PASSO = 316, ALTURA = ALTURA_CARTAO + 30;

    private final List<CartaoVisual> cartoes = new ArrayList<>();
    private final IntConsumer aoSelecionar;
    private int atual;
    private float posicao;
    private int inicioX = -1;
    private int arraste;
    private Timer timer;

    Carrossel(IntConsumer aoSelecionar) {
        this.aoSelecionar = aoSelecionar;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { inicioX = e.getX(); arraste = 0; }

            @Override public void mouseDragged(MouseEvent e) {
                if (inicioX < 0) return;
                arraste = e.getX() - inicioX;
                repaint();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (inicioX < 0) return;
                int d = arraste;
                inicioX = -1;
                arraste = 0;
                posicao = posicao - d / (float) PASSO;
                int alvo = atual;
                if (d < -50) alvo++;
                else if (d > 50) alvo--;
                else if (Math.abs(d) < 5) {
                    int margem = (getWidth() - LARGURA_CARTAO) / 2;
                    if (e.getY() >= ALTURA_CARTAO) {
                        int inicioPontos = (getWidth() - cartoes.size() * 16) / 2;
                        if (e.getX() >= inicioPontos) alvo = (e.getX() - inicioPontos) / 16;
                    } else if (e.getX() < margem) alvo--;
                    else if (e.getX() > margem + LARGURA_CARTAO) alvo++;
                }
                selecionar(alvo);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    void dados(List<CartaoVisual> novos, int selecionado) {
        cartoes.clear();
        cartoes.addAll(novos);
        for (CartaoVisual c : cartoes) c.setSize(LARGURA_CARTAO, ALTURA_CARTAO);
        atual = Math.max(0, Math.min(selecionado, cartoes.size() - 1));
        posicao = atual;
        revalidate();
        repaint();
    }

    int atual() { return atual; }

    void selecionar(int i) {
        int alvo = Math.max(0, Math.min(i, cartoes.size() - 1));
        boolean mudou = alvo != atual;
        atual = alvo;
        animar();
        if (mudou) aoSelecionar.accept(atual);
    }

    private void animar() {
        if (timer != null) timer.stop();
        if (!isShowing()) { posicao = atual; repaint(); return; }
        float de = posicao;
        long t0 = System.currentTimeMillis();
        timer = new Timer(15, e -> {
            float t = Math.min(1f, (System.currentTimeMillis() - t0) / 180f);
            posicao = de + (atual - de) * (1f - (1f - t) * (1f - t));
            repaint();
            if (t >= 1f) ((Timer) e.getSource()).stop();
        });
        timer.start();
    }

    @Override public Dimension getPreferredSize() { return new Dimension(390, ALTURA); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, ALTURA); }
    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // nitidez em telas com escala (125%, 150%…): a imagem usa a resolução real
        double escala = Math.max(1, g.getTransform().getScaleX());
        int margem = (getWidth() - LARGURA_CARTAO) / 2;
        for (int i = 0; i < cartoes.size(); i++) {
            int cx = margem + Math.round((i - posicao) * PASSO) + arraste;
            if (cx >= getWidth() || cx + LARGURA_CARTAO <= 0) continue;
            BufferedImage img = new BufferedImage((int) Math.ceil(LARGURA_CARTAO * escala), (int) Math.ceil(ALTURA_CARTAO * escala),
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D gi = img.createGraphics();
            gi.scale(escala, escala);
            cartoes.get(i).paint(gi);
            gi.dispose();
            g.drawImage(img, cx, 0, LARGURA_CARTAO, ALTURA_CARTAO, null);
        }
        int x = (getWidth() - cartoes.size() * 16) / 2;
        for (int i = 0; i < cartoes.size(); i++) {
            g.setColor(i == atual ? Cores.primaria() : Cores.trilho());
            g.fillOval(x + i * 16 + 4, ALTURA_CARTAO + 14, 8, 8);
        }
        g.dispose();
    }
}
