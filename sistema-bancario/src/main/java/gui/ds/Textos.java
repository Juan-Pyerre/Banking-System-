package gui.ds;

import java.math.BigDecimal;
import java.awt.Color;
import java.awt.Font;
import javax.swing.JLabel;
import util.Dinheiro;

/** Rótulos prontos, com a fonte e a cor certas (a cor acompanha o tema). */
public final class Textos {
    private Textos() { }

    /** Rótulo que lê a cor do tema na hora de pintar. */
    private static final class Rotulo extends JLabel {
        private final java.util.function.Supplier<Color> cor;

        Rotulo(String t, Font f, java.util.function.Supplier<Color> cor) {
            super(t);
            this.cor = cor;
            setFont(f);
        }

        private Color fixa;

        @Override public void setForeground(Color c) {
            if (cor != null && !(c instanceof javax.swing.plaf.UIResource)) fixa = c;
            super.setForeground(c);
        }

        @Override public Color getForeground() { return fixa != null ? fixa : cor == null ? super.getForeground() : cor.get(); }
    }

    public static JLabel display(String t) { return new Rotulo(t, Tokens.fonte(Tokens.Tipo.DISPLAY), Tokens::texto); }

    public static JLabel titulo(String t) { return new Rotulo(t, Tokens.fonte(Tokens.Tipo.TITULO), Tokens::texto); }

    public static JLabel subtitulo(String t) { return new Rotulo(t, Tokens.fonte(Tokens.Tipo.SUBTITULO), Tokens::texto); }

    public static JLabel corpo(String t) { return new Rotulo(t, Tokens.fonte(Tokens.Tipo.CORPO), Tokens::texto); }

    public static JLabel legenda(String t) { return new Rotulo(t, Tokens.fonte(Tokens.Tipo.LEGENDA), Tokens::textoSuave); }

    public static JLabel suave(String t) { return new Rotulo(t, Tokens.fonte(Tokens.Tipo.CORPO), Tokens::textoSuave); }

    /** Valor em R$, verde se positivo, vermelho se negativo, cor do texto se zero. */
    public static JLabel valor(BigDecimal v) {
        BigDecimal x = v == null ? BigDecimal.ZERO : v;
        int s = x.signum();
        return new Rotulo(Dinheiro.formatar(x), Tokens.fonte(Tokens.Tipo.CORPO_FORTE),
                () -> s > 0 ? Tokens.sucesso() : s < 0 ? Tokens.erro() : Tokens.texto());
    }

    /** Texto que quebra linha numa largura fixa (em px). */
    public static JLabel quebraLinha(String t, int largura) {
        String limpo = t == null ? "" : t.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
        return new Rotulo("<html><div style='width:" + largura + "px'>" + limpo + "</div></html>",
                Tokens.fonte(Tokens.Tipo.CORPO), Tokens::texto);
    }
}
