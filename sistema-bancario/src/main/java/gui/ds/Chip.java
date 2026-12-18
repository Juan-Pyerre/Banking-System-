package gui.ds;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;

/** Etiqueta em forma de pílula (status) ou filtro selecionável. */
public class Chip extends JComponent {
    public enum Tipo { NEUTRO, MARCA, SUCESSO, ERRO, AVISO, INFO }

    private final String texto;
    private final Tipo tipo;
    private boolean filtro;
    private boolean selecionado;
    private boolean sobre;
    private Consumer<Boolean> aoMudar;

    public Chip(String texto, Tipo tipo) {
        this.texto = texto;
        this.tipo = tipo;
        setOpaque(false);
        setFont(Tokens.fonte(java.awt.Font.BOLD, 12));
    }

    public static Chip filtro(String texto, boolean selecionado, Consumer<Boolean> aoMudar) {
        Chip c = new Chip(texto, Tipo.MARCA);
        c.filtro = true;
        c.selecionado = selecionado;
        c.aoMudar = aoMudar;
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                c.selecionado(!c.selecionado);
                if (c.aoMudar != null) c.aoMudar.accept(c.selecionado);
            }
            @Override public void mouseEntered(MouseEvent e) { c.sobre = true; c.repaint(); }
            @Override public void mouseExited(MouseEvent e) { c.sobre = false; c.repaint(); }
        });
        return c;
    }

    public void selecionado(boolean s) { selecionado = s; repaint(); }

    public boolean selecionado() { return selecionado; }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(texto) + 24, filtro ? 32 : 24);
    }

    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    private Color[] cores() {
        if (filtro) {
            if (selecionado) return new Color[] {Tokens.primaria(), Tokens.textoSobrePrimaria(), null};
            return new Color[] {sobre ? Tokens.selecao() : Tokens.superficie(), Tokens.texto(), Tokens.borda()};
        }
        return switch (tipo) {
            case NEUTRO -> new Color[] {Tokens.campo(), Tokens.textoSuave(), null};
            case MARCA -> new Color[] {Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.14), Tokens.acento(), null};
            case SUCESSO -> new Color[] {Tokens.sucessoFundo(), Tokens.sucesso(), null};
            case ERRO -> new Color[] {Tokens.erroFundo(), Tokens.erro(), null};
            case AVISO -> new Color[] {Tokens.avisoFundo(), Tokens.aviso(), null};
            case INFO -> new Color[] {Tokens.infoFundo(), Tokens.info(), null};
        };
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        Color[] c = cores();
        int w = getWidth(), h = getHeight();
        g.setColor(c[0]);
        g.fill(Desenho.rr(0, 0, w, h, h / 2.0));
        if (c[2] != null) {
            g.setColor(c[2]);
            g.draw(Desenho.rr(0.5, 0.5, w - 1, h - 1, h / 2.0));
        }
        g.setColor(c[1]);
        g.setFont(getFont());
        Desenho.textoCentralizado(g, texto, 0, 0, w, h);
        g.dispose();
    }
}
