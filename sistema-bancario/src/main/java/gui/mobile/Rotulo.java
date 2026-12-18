package gui.mobile;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.util.function.Supplier;
import javax.swing.JLabel;

/** Texto cuja cor é lida na hora de pintar (a troca de tema vale sem recriar a tela). */
final class Rotulo extends JLabel {
    private Supplier<Color> cor;

    Rotulo(String texto, float tamanho, boolean negrito, Supplier<Color> cor) {
        super(texto);
        this.cor = cor;
        setFont(Cores.fonte(tamanho, negrito));
        setOpaque(false);
    }

    Rotulo cor(Supplier<Color> nova) { this.cor = nova; repaint(); return this; }

    @Override public Color getForeground() { return cor == null ? super.getForeground() : cor.get(); }

    static Rotulo titulo(String t) { return new Rotulo(t, 24, true, Cores::texto); }
    static Rotulo subtitulo(String t) { return new Rotulo(t, 17, true, Cores::texto); }
    static Rotulo corpo(String t) { return new Rotulo(t, 15, false, Cores::texto); }
    static Rotulo forte(String t) { return new Rotulo(t, 15, true, Cores::texto); }
    static Rotulo suave(String t) { return new Rotulo(t, 14, false, Cores::textoSuave); }
    static Rotulo legenda(String t) { return new Rotulo(t, 12, false, Cores::textoSuave); }
    static Rotulo secao(String t) { return new Rotulo(t, 13, true, Cores::textoSuave); }

    /*
     * Texto simples é medido e desenhado aqui com a mesma suavização: o JLabel mede sem ela e cortava as
     * últimas letras. Textos em HTML seguem o desenho normal do Swing.
     */
    private boolean simples() {
        String t = getText();
        return t != null && !t.startsWith("<html>");
    }

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        if (!simples()) {
            Dimension d = super.getPreferredSize();
            d.width += 8; // mesma folga de suavização para os parágrafos em HTML
            return d;
        }
        java.awt.Insets in = getInsets();
        double largura = getFont().getStringBounds(getText(), new FontRenderContext(null, true, true)).getWidth();
        java.awt.FontMetrics fm = getFontMetrics(getFont());
        return new Dimension((int) Math.ceil(largura) + in.left + in.right + 4, fm.getHeight() + in.top + in.bottom);
    }

    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override public Dimension getMaximumSize() { return isMaximumSizeSet() ? super.getMaximumSize() : getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        if (!simples()) {
            super.paintComponent(g0);
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        // métricas fracionadas: a largura não muda quando o celular é desenhado reduzido
        g.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS, java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(getFont());
        g.setColor(getForeground());
        java.awt.FontMetrics fm = g.getFontMetrics();
        java.awt.Insets in = getInsets();
        int disponivel = getWidth() - in.left - in.right;
        String t = LinhaApp.cortar(getText(), fm, disponivel);
        int x = switch (getHorizontalAlignment()) {
            case CENTER -> in.left + (disponivel - fm.stringWidth(t)) / 2;
            case RIGHT, TRAILING -> getWidth() - in.right - fm.stringWidth(t);
            default -> in.left;
        };
        int altura = getHeight() - in.top - in.bottom;
        int y = in.top + (getVerticalAlignment() == TOP ? 0 : (altura - fm.getHeight()) / 2) + fm.getAscent();
        g.drawString(t, x, y);
        g.dispose();
    }

    /** Texto que quebra linha na largura dada em pixels (HTML simples; o texto é escapado). */
    static String html(String texto, int largura) { return html(texto, largura, false); }

    static String html(String texto, int largura, boolean centralizado) {
        String s = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        // no HTML do Swing, 1 "px" de largura vale cerca de 1,3 pixel de tela
        return "<html><div style='width:" + Math.round(largura / 1.34f) + "px" + (centralizado ? ";text-align:center" : "") + "'>" + s + "</div></html>";
    }
}
