package gui.mobile;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/** Folha inferior ("bottom sheet") desenhada dentro da moldura do celular, com fundo escurecido. */
final class Folha extends JPanel {
    private static final int DURACAO_MS = 170;

    private final Sheet sheet = new Sheet();
    private boolean cancelavel;
    private Runnable aoFechar;
    private float progresso;      // 0 = fechada, 1 = aberta
    private boolean abrindo;
    private long inicio;
    private Timer timer;

    Folha() {
        super(null);
        setOpaque(false);
        setVisible(false);
        add(sheet);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (cancelavel && !sheet.getBounds().contains(e.getPoint())) fechar();
            }
        });
        sheet.addMouseListener(new MouseAdapter() { });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fechar");
        getActionMap().put("fechar", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { if (cancelavel && aberta()) fechar(); }
        });
    }

    boolean aberta() { return isVisible() && (abrindo || progresso > 0f); }

    void mostrar(JComponent conteudo, boolean cancelavel, Runnable aoFechar) {
        if (aberta()) { sheet.removeAll(); }
        this.cancelavel = cancelavel;
        this.aoFechar = aoFechar;
        sheet.removeAll();
        sheet.add(conteudo, BorderLayout.CENTER);
        setVisible(true);
        abrindo = true;
        inicio = System.currentTimeMillis();
        progresso = isShowing() ? 0f : 1f;
        revalidate();
        repaint();
        if (isShowing()) animar();
    }

    void fechar() {
        if (!isVisible()) return;
        Runnable depois = aoFechar;
        aoFechar = null;
        abrindo = false;
        inicio = System.currentTimeMillis();
        if (!isShowing()) { terminar(); }
        else animar();
        if (depois != null) depois.run();
    }

    private void animar() {
        if (timer != null) timer.stop();
        float de = progresso;
        timer = new Timer(15, e -> {
            float t = Math.min(1f, (System.currentTimeMillis() - inicio) / (float) DURACAO_MS);
            float suave = 1f - (1f - t) * (1f - t) * (1f - t);
            progresso = abrindo ? de + (1f - de) * suave : de * (1f - suave);
            if (t >= 1f) {
                timer.stop();
                if (!abrindo) terminar();
            }
            doLayout();
            repaint();
        });
        timer.start();
    }

    private void terminar() {
        progresso = 0f;
        setVisible(false);
        sheet.removeAll();
        if (timer != null) timer.stop();
    }

    @Override public void doLayout() {
        int w = getWidth(), h = getHeight();
        int altura = Math.min(sheet.getPreferredSize().height, Math.round(h * 0.92f));
        int y = h - Math.round(altura * progresso);
        sheet.setBounds(0, y, w, altura);
        sheet.doLayout();
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setColor(new Color(10, 12, 14, Math.round(150 * progresso)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    /** O painel da folha: topo arredondado, alça e conteúdo. */
    private static final class Sheet extends JPanel {
        Sheet() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(javax.swing.BorderFactory.createEmptyBorder(22, 24, 30, 24));
        }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(390, d.height);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tela.qualidade(g);
            g.setColor(Cores.superficieAlta());
            g.fillRoundRect(0, 0, getWidth(), getHeight() + 40, 56, 56);
            g.setColor(Cores.alfa(Cores.textoSuave(), 110));
            g.fillRoundRect(getWidth() / 2 - 20, 8, 40, 5, 5, 5);
            g.dispose();
        }
    }
}
