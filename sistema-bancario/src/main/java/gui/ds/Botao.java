package gui.ds;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;

/** Botão da marca: primário, secundário, fantasma, perigo e sucesso, com hover, pressionado, foco e desabilitado. */
public class Botao extends JButton {
    public enum Estilo { PRIMARIO, SECUNDARIO, FANTASMA, PERIGO, SUCESSO }

    public enum Tamanho { PEQUENO(32), MEDIO(40), GRANDE(48); final int altura; Tamanho(int a) { altura = a; } }

    private Estilo estilo = Estilo.PRIMARIO;
    private Tamanho tamanho = Tamanho.MEDIO;
    private Icones.Nome nomeIcone;
    private boolean larguraTotal;
    private boolean soIcone;

    public Botao(String texto) {
        super(texto);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setMargin(new Insets(0, 0, 0, 0));
        setFont(Tokens.fonte(java.awt.Font.BOLD, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private static Botao novo(String texto, Estilo estilo, Runnable acao) {
        Botao b = new Botao(texto);
        b.estilo = estilo;
        if (acao != null) b.addActionListener(e -> {
            try {
                acao.run();
            } catch (RuntimeException ex) {
                Avisos.mostrar(b, "Não foi possível concluir", mensagem(ex), Avisos.Tipo.ERRO);
            }
        });
        return b;
    }

    private static String mensagem(RuntimeException ex) {
        if ((ex instanceof domain.BancoException || ex instanceof IllegalArgumentException) && ex.getMessage() != null) return ex.getMessage();
        return "Erro inesperado: " + ex;
    }

    public static Botao primario(String texto, Runnable acao) { return novo(texto, Estilo.PRIMARIO, acao); }

    public static Botao secundario(String texto, Runnable acao) { return novo(texto, Estilo.SECUNDARIO, acao); }

    public static Botao fantasma(String texto, Runnable acao) { return novo(texto, Estilo.FANTASMA, acao); }

    public static Botao perigo(String texto, Runnable acao) { return novo(texto, Estilo.PERIGO, acao); }

    public static Botao sucesso(String texto, Runnable acao) { return novo(texto, Estilo.SUCESSO, acao); }

    /** Botão redondo só com ícone. */
    public static Botao icone(Icones.Nome icone, String dica, Runnable acao) {
        Botao b = novo("", Estilo.FANTASMA, acao);
        b.nomeIcone = icone;
        b.soIcone = true;
        b.setToolTipText(dica);
        b.getAccessibleContext().setAccessibleName(dica);
        return b;
    }

    public Botao estilo(Estilo e) { estilo = e; repaint(); return this; }

    public Botao comIcone(Icones.Nome icone) { nomeIcone = icone; revalidate(); repaint(); return this; }

    public Botao tamanho(Tamanho t) { tamanho = t; revalidate(); repaint(); return this; }

    public Botao larguraTotal() { larguraTotal = true; revalidate(); return this; }

    @Override
    public Dimension getPreferredSize() {
        int h = tamanho.altura;
        if (soIcone) return new Dimension(h, h);
        FontMetrics fm = getFontMetrics(getFont());
        int w = fm.stringWidth(getText()) + 2 * (tamanho == Tamanho.PEQUENO ? 14 : 20) + (nomeIcone != null ? iconeTam() + 8 : 0);
        return new Dimension(Math.max(w, 64), h);
    }

    @Override
    public Dimension getMaximumSize() {
        return larguraTotal ? new Dimension(Integer.MAX_VALUE, tamanho.altura) : getPreferredSize();
    }

    @Override
    public Dimension getMinimumSize() { return getPreferredSize(); }

    private int iconeTam() { return tamanho == Tamanho.PEQUENO ? 16 : 18; }

    /** Cor de texto com melhor contraste sobre o fundo dado. */
    static Color textoSobre(Color fundo) {
        return Tokens.contraste(Color.WHITE, fundo) >= Tokens.contraste(Tokens.NOITE, fundo) ? Color.WHITE : Tokens.NOITE;
    }

    private boolean sobreGradiente() {
        for (java.awt.Container p = getParent(); p != null; p = p.getParent()) {
            if (p instanceof Cartao c) return c.comGradiente();
        }
        return false;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int w = getWidth(), h = getHeight();
        ButtonModel m = getModel();
        boolean ativo = isEnabled();
        boolean sobre = ativo && m.isRollover(), pres = ativo && m.isArmed() && m.isPressed();
        Color fundo = null, texto, borda = null;
        switch (estilo) {
            case PRIMARIO -> {
                fundo = pres ? Tokens.primariaPressionada() : sobre ? Tokens.primariaHover() : Tokens.primaria();
                texto = Tokens.textoSobrePrimaria();
            }
            case SECUNDARIO -> {
                fundo = pres ? Tokens.selecao() : sobre ? Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.08) : Tokens.superficie();
                texto = Tokens.acento();
                borda = sobre || pres ? Tokens.acento() : Tokens.borda();
            }
            case FANTASMA -> {
                if (pres) fundo = Tokens.selecao();
                else if (sobre) fundo = Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.10);
                texto = soIcone ? Tokens.texto() : Tokens.acento();
            }
            case PERIGO -> {
                fundo = pres ? Tokens.misturar(Tokens.erro(), Color.BLACK, 0.8) : sobre ? Tokens.misturar(Tokens.erro(), Color.WHITE, 0.88) : Tokens.erro();
                texto = textoSobre(Tokens.erro());
            }
            default -> {
                fundo = pres ? Tokens.misturar(Tokens.sucesso(), Color.BLACK, 0.8) : sobre ? Tokens.misturar(Tokens.sucesso(), Color.WHITE, 0.88) : Tokens.sucesso();
                texto = textoSobre(Tokens.sucesso());
            }
        }
        if (!ativo) {
            boolean cheio = estilo != Estilo.SECUNDARIO && estilo != Estilo.FANTASMA;
            fundo = cheio ? Tokens.misturar(Tokens.textoSuave(), Tokens.superficie(), 0.22) : estilo == Estilo.SECUNDARIO ? Tokens.superficie() : null;
            texto = cheio ? Tokens.misturar(Tokens.textoSuave(), Tokens.superficie(), 0.85) : Tokens.misturar(Tokens.textoSuave(), Tokens.superficie(), 0.7);
            borda = estilo == Estilo.SECUNDARIO ? Tokens.divisor() : null;
            if (cheio) texto = Tokens.textoSuave();
        }
        if (estilo == Estilo.FANTASMA && sobreGradiente()) { // cartão destacado: texto branco e realce translúcido
            texto = Color.WHITE;
            fundo = pres ? new Color(255, 255, 255, 60) : sobre ? new Color(255, 255, 255, 36) : null;
        }
        double raio = soIcone ? h / 2.0 : Tokens.RAIO_M;
        if (fundo != null) {
            if (estilo == Estilo.PRIMARIO && ativo && !pres) {
                Desenho.sombra(g, 1, 1, w - 2, h - 2, raio, 2, 2, Tokens.comAlfa(Tokens.ROXO_PROFUNDO, 40));
            }
            g.setColor(fundo);
            g.fill(Desenho.rr(1, 1, w - 2, h - 2, raio));
        }
        if (borda != null) {
            g.setColor(borda);
            g.setStroke(new BasicStroke(1.2f));
            g.draw(Desenho.rr(1.6, 1.6, w - 3.2, h - 3.2, raio));
        }
        if (isFocusOwner() && ativo) {
            g.setColor(Tokens.escuroOuClaro(Tokens.CIANO, Tokens.ROXO));
            g.setStroke(new BasicStroke(2f));
            g.draw(Desenho.rr(0, 0, w, h, raio + 1));
        }
        g.setFont(getFont());
        g.setColor(texto);
        int ic = iconeTam();
        if (soIcone) {
            Icon i = Icones.icone(nomeIcone, 20, texto);
            i.paintIcon(this, g, (w - 20) / 2, (h - 20) / 2);
        } else {
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(getText());
            int total = tw + (nomeIcone != null ? ic + 8 : 0);
            int x = (w - total) / 2;
            if (nomeIcone != null) {
                Icones.icone(nomeIcone, ic, texto).paintIcon(this, g, x, (h - ic) / 2);
                x += ic + 8;
            }
            g.drawString(getText(), x, (h - fm.getHeight()) / 2f + fm.getAscent());
        }
        g.dispose();
    }
}
