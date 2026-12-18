package gui.mobile;

import gui.ds.Icones;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Linha de lista de 68 px: ícone em círculo, título, subtítulo e valor à direita. */
final class LinhaApp extends JComponent {
    private final Icones.Nome icone;
    private final Supplier<Color> corIcone;
    private final String titulo;
    private final String subtitulo;
    private final String valor;
    private final Supplier<Color> corValor;
    private final boolean setinha;
    private boolean sobre, pressionada;
    private Runnable acao;

    LinhaApp(Icones.Nome icone, Supplier<Color> corIcone, String titulo, String subtitulo, String valor, Supplier<Color> corValor, boolean setinha) {
        this.icone = icone;
        this.corIcone = corIcone;
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        this.valor = valor;
        this.corValor = corValor;
        this.setinha = setinha;
        setOpaque(false);
    }

    static LinhaApp transacao(domain.Transacao t, Runnable aoTocar) {
        boolean cred = t.tipo().ehCredito();
        LinhaApp l = new LinhaApp(Fmt.icone(t.tipo()), cred ? Cores::sucesso : Cores::primaria, t.tipo().rotulo(), Fmt.detalhe(t),
                Fmt.moedaComSinal(t), () -> Fmt.corDoValor(t), false);
        return l.aoTocar(aoTocar);
    }

    LinhaApp aoTocar(Runnable r) {
        this.acao = r;
        if (r != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { sobre = false; pressionada = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressionada = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    boolean ok = pressionada && contains(e.getPoint());
                    pressionada = false;
                    repaint();
                    if (ok) acao.run();
                }
            });
        }
        return this;
    }

    @Override public Dimension getPreferredSize() { return new Dimension(342, 68); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 68); }
    @Override public Dimension getMinimumSize() { return new Dimension(100, 68); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        int w = getWidth(), h = getHeight();
        if (acao != null && (sobre || pressionada)) {
            g.setColor(Cores.alfa(Cores.texto(), pressionada ? 22 : 12));
            g.fillRoundRect(0, 4, w, h - 8, 28, 28);
        }
        int d = 44, x = 8, cy = h / 2;
        Color c = corIcone.get();
        g.setColor(Cores.alfa(c, Cores.escuro() ? 46 : 30));
        g.fillOval(x, cy - d / 2, d, d);
        Icones.icone(icone, 22, c).paintIcon(this, g, x + (d - 22) / 2, cy - 11);

        int xt = x + d + 14;
        int direita = w - 8;
        if (setinha) {
            Icones.icone(Icones.Nome.CHEVRON_DIREITA, 18, Cores.textoSuave()).paintIcon(this, g, direita - 18, cy - 9);
            direita -= 24;
        }
        boolean comSub = subtitulo != null && !subtitulo.isEmpty();
        g.setFont(Cores.fonte(15, true));
        FontMetrics fm = g.getFontMetrics();
        int yTitulo = comSub ? cy - fm.getHeight() + fm.getAscent() - 1 : cy - fm.getHeight() / 2 + fm.getAscent();
        int larguraValor = 0;
        if (valor != null) {
            larguraValor = fm.stringWidth(valor);
            g.setColor(corValor.get());
            g.drawString(valor, direita - larguraValor, yTitulo);
        }
        g.setColor(Cores.texto());
        g.drawString(cortar(titulo, fm, direita - larguraValor - 12 - xt), xt, yTitulo);
        if (comSub) {
            g.setFont(Cores.fonte(12.5f, false));
            fm = g.getFontMetrics();
            g.setColor(Cores.textoSuave());
            g.drawString(cortar(subtitulo, fm, direita - xt), xt, cy + 3 + fm.getAscent());
        }
        g.dispose();
    }

    static String cortar(String t, FontMetrics fm, int largura) {
        if (t == null) return "";
        if (fm.stringWidth(t) <= largura) return t;
        String s = t;
        while (s.length() > 1 && fm.stringWidth(s + "…") > largura) s = s.substring(0, s.length() - 1);
        return s.stripTrailing() + "…";
    }
}
