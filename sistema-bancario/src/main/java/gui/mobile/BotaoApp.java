package gui.mobile;

import gui.ds.Icones;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.Icon;
import javax.swing.JButton;

/** Botão de toque do app: 52 px de altura, cantos arredondados, estados de passar/pressionar/desabilitado. */
final class BotaoApp extends JButton {
    enum Estilo { PRIMARIO, SECUNDARIO, FANTASMA, PERIGO }

    private final Estilo estilo;
    private Icones.Nome icone;
    private boolean sobre, pressionado, ocupado;
    private String textoOriginal;
    private int altura = 52;

    BotaoApp(String texto, Estilo estilo, Runnable acao) {
        super(texto);
        this.estilo = estilo;
        this.textoOriginal = texto;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setFocusable(false);
        setFont(Cores.fonte(16, true));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (acao != null) addActionListener(e -> { if (!ocupado) acao.run(); });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { sobre = false; pressionado = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { pressionado = true; repaint(); }
            @Override public void mouseReleased(MouseEvent e) { pressionado = false; repaint(); }
        });
    }

    static BotaoApp primario(String t, Runnable a) { return new BotaoApp(t, Estilo.PRIMARIO, a); }
    static BotaoApp secundario(String t, Runnable a) { return new BotaoApp(t, Estilo.SECUNDARIO, a); }
    static BotaoApp fantasma(String t, Runnable a) { return new BotaoApp(t, Estilo.FANTASMA, a); }
    static BotaoApp perigo(String t, Runnable a) { return new BotaoApp(t, Estilo.PERIGO, a); }

    BotaoApp icone(Icones.Nome i) { this.icone = i; repaint(); return this; }
    BotaoApp altura(int a) { this.altura = a; revalidate(); return this; }

    /** Mostra "Aguarde…" e ignora toques enquanto uma operação está em andamento. */
    void ocupado(boolean o) {
        this.ocupado = o;
        setText(o ? "Aguarde…" : textoOriginal);
        repaint();
    }

    void rotulo(String t) { textoOriginal = t; if (!ocupado) setText(t); }

    @Override public Dimension getPreferredSize() { return new Dimension(super.getPreferredSize().width, altura); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, altura); }
    @Override public Dimension getMinimumSize() { return new Dimension(40, altura); }

    private Color fundo() {
        boolean dis = !isEnabled();
        return switch (estilo) {
            case PRIMARIO -> dis ? Cores.misturar(Cores.campo(), Cores.primaria(), 0.25f)
                    : pressionado ? Cores.primariaPressionada() : sobre ? Cores.primariaHover() : Cores.primaria();
            case SECUNDARIO -> dis ? Cores.campo() : Cores.misturar(Cores.campo(), Cores.texto(), pressionado ? 0.14f : sobre ? 0.07f : 0f);
            case FANTASMA -> sobre || pressionado ? Cores.alfa(Cores.primaria(), pressionado ? 40 : 24) : null;
            case PERIGO -> dis ? Cores.erroFundo() : Cores.misturar(Cores.erroFundo(), Cores.erro(), pressionado ? 0.3f : sobre ? 0.15f : 0f);
        };
    }

    private Color corTexto() {
        if (!isEnabled()) return Cores.alfa(Cores.textoSuave(), 170);
        return switch (estilo) {
            case PRIMARIO -> Cores.textoSobrePrimaria();
            case SECUNDARIO -> Cores.texto();
            case FANTASMA -> Cores.primaria();
            case PERIGO -> Cores.erro();
        };
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color f = fundo();
        if (f != null) {
            g.setColor(f);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 32, 32);
        }
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        String t = getText();
        Icon ic = icone == null ? null : Icones.icone(icone, 20, corTexto());
        int largura = fm.stringWidth(t) + (ic != null ? ic.getIconWidth() + 8 : 0);
        int x = (getWidth() - largura) / 2;
        if (ic != null) {
            ic.paintIcon(this, g, x, (getHeight() - ic.getIconHeight()) / 2);
            x += ic.getIconWidth() + 8;
        }
        g.setColor(corTexto());
        g.drawString(t, x, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }
}
