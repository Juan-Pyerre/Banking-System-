package gui.ds;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Avisos rápidos (toast) que aparecem junto da janela e somem sozinhos. */
public final class Avisos {
    public enum Tipo { SUCESSO, ERRO, AVISO, INFO }

    private static final List<JWindow> ATIVOS = new ArrayList<>();
    private static final int MARGEM = 16, LARGURA = 340;

    private Avisos() { }

    public static void mostrar(Component referencia, String titulo, String texto, Tipo tipo) {
        if (GraphicsEnvironment.isHeadless()) return;
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> mostrar(referencia, titulo, texto, tipo));
            return;
        }
        Window dono = referencia == null ? null : SwingUtilities.getWindowAncestor(referencia);
        if (dono == null && referencia instanceof Window w) dono = w;
        final Window ancora = dono;
        JWindow janela = new JWindow(ancora);
        janela.setFocusableWindowState(false);
        janela.setBackground(new Color(0, 0, 0, 0));
        janela.setAlwaysOnTop(ancora == null);
        Painel painel = new Painel(titulo, texto, tipo);
        janela.setContentPane(painel);
        janela.pack();

        Rectangle area = ancora != null && ancora.isShowing() ? ancora.getBounds()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int deslocamento = 0;
        for (JWindow j : ATIVOS) if (j.getOwner() == ancora) deslocamento += j.getHeight() - 14;
        int x = area.width < 700 ? area.x + (area.width - janela.getWidth()) / 2
                : area.x + area.width - janela.getWidth() - MARGEM;
        int y = area.width < 700 ? area.y + 56 + deslocamento : area.y + area.height - janela.getHeight() - MARGEM - deslocamento;
        janela.setLocation(x, Math.max(area.y, y));
        ATIVOS.add(janela);
        janela.setVisible(true);

        Timer fechar = new Timer(5500, e -> fechar(janela));
        fechar.setRepeats(false);
        fechar.start();
        painel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { fechar.stop(); fechar(janela); }
        });
    }

    private static void fechar(JWindow j) {
        j.dispose();
        ATIVOS.remove(j);
    }

    /** Desenho do aviso (também usado nos testes). */
    static final class Painel extends JPanel {
        private final Tipo tipo;

        Painel(String titulo, String texto, Tipo tipo) {
            super(new java.awt.BorderLayout(12, 0));
            this.tipo = tipo;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 16, 20, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JComponent icone = new JComponent() {
                @Override public Dimension getPreferredSize() { return new Dimension(32, 32); }
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = Desenho.g2(g0);
                    g.setColor(fundoIcone());
                    g.fill(new java.awt.geom.Ellipse2D.Double(0, 0, 32, 32));
                    Icones.icone(nomeIcone(), 18, cor()).paintIcon(this, g, 7, 7);
                    g.dispose();
                }
            };
            JPanel col = new JPanel();
            col.setOpaque(false);
            col.setLayout(new javax.swing.BoxLayout(col, javax.swing.BoxLayout.Y_AXIS));
            JLabel t = Textos.subtitulo(titulo == null ? "" : titulo);
            t.setFont(Tokens.fonte(java.awt.Font.BOLD, 14));
            col.add(t);
            if (texto != null && !texto.isBlank()) {
                col.add(javax.swing.Box.createVerticalStrut(2));
                JLabel m = Textos.quebraLinha(texto, LARGURA - 110);
                m.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
                col.add(m);
            }
            add(icone, java.awt.BorderLayout.WEST);
            add(col, java.awt.BorderLayout.CENTER);
        }

        private Color cor() {
            return switch (tipo) { case SUCESSO -> Tokens.sucesso(); case ERRO -> Tokens.erro(); case AVISO -> Tokens.aviso(); case INFO -> Tokens.info(); };
        }

        private Color fundoIcone() {
            return switch (tipo) { case SUCESSO -> Tokens.sucessoFundo(); case ERRO -> Tokens.erroFundo(); case AVISO -> Tokens.avisoFundo(); case INFO -> Tokens.infoFundo(); };
        }

        private Icones.Nome nomeIcone() {
            return switch (tipo) { case SUCESSO -> Icones.Nome.CHECK; case ERRO, AVISO -> Icones.Nome.ALERTA; case INFO -> Icones.Nome.INFO; };
        }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(LARGURA, d.width), d.height);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = Desenho.g2(g0);
            int w = getWidth() - 6, h = getHeight() - 10;
            Desenho.sombra(g, 3, 2, w, h, Tokens.RAIO_G, 5, 3, Tokens.comAlfa(Color.BLACK, 70));
            g.setColor(Tokens.superficieAlta());
            g.fill(Desenho.rr(3, 2, w, h, Tokens.RAIO_G));
            g.setColor(Tokens.borda());
            g.draw(Desenho.rr(3.5, 2.5, w - 1, h - 1, Tokens.RAIO_G));
            g.setColor(cor());
            g.fill(Desenho.rr(3, 2 + h * 0.2, 4, h * 0.6, 2));
            g.dispose();
        }
    }
}
