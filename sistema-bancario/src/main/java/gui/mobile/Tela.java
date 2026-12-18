package gui.mobile;

import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.ScrollPaneConstants;

/** Uma tela do app: ocupa a área entre a barra de status e a barra de abas, com o fundo do tema. */
abstract class Tela extends JPanel {
    protected final AppCelular app;

    Tela(AppCelular app) {
        super(new BorderLayout());
        this.app = app;
        setOpaque(true);
    }

    @Override public java.awt.Color getBackground() { return Cores.fundo(); }

    /** Telas empilhadas (detalhes) escondem a barra de abas. */
    boolean mostraAbas() { return true; }

    /** Chamada quando a tela aparece (ou volta a aparecer): recarregue os dados aqui. */
    void aoMostrar() { }

    /** Telas de consulta se recarregam quando a janela do app volta a ficar ativa. */
    boolean atualizaAoVoltar() { return false; }

    /** Chamada depois da troca de tema (as cores já se atualizam sozinhas; refaça só o que foi montado com dados). */
    void aoTema() { }

    /** Chamada quando a tela sai da pilha. */
    void aoSair() { }

    /** Cabeçalho de tela empilhada: seta de voltar e título. */
    JComponent cabecalho(String titulo) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(super.getPreferredSize().width, 56); }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 56));
        BotaoRedondo voltar = new BotaoRedondo(Icones.Nome.CHEVRON_ESQUERDA, "Voltar", app::voltar);
        p.add(voltar, BorderLayout.WEST);
        Rotulo t = Rotulo.subtitulo(titulo);
        t.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    /** Coluna rolável (largura acompanha a tela). */
    static final class Coluna extends JPanel implements Scrollable {
        Coluna() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return Math.max(40, r.height - 60); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Rolagem sem barra visível (como no celular), com a roda do mouse. */
    static JScrollPane rolagem(JComponent c) {
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override public void updateUI() {
                super.updateUI();
                setBorder(BorderFactory.createEmptyBorder());
                setViewportBorder(BorderFactory.createEmptyBorder());
            }
        };
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(24);
        return sp;
    }

    /** Espaço vertical dentro de uma coluna. */
    static JComponent espaco(int altura) {
        JPanel p = new JPanel() {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, altura); }
        };
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(1, altura));
        p.setMinimumSize(new Dimension(1, altura));
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setColor(Cores.fundo());
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    /** Componente centralizado numa linha que ocupa a largura toda (para colunas em BoxLayout). */
    static JComponent centrado(JComponent c) {
        JPanel p = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false);
        p.add(c);
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    /** Alinha à esquerda e estica na largura (para uso dentro de BoxLayout vertical). */
    static <T extends JComponent> T esticar(T c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    static void qualidade(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
}
