package gui.mobile;

import java.awt.Color;
import java.awt.Font;
import gui.ds.Tokens;

/**
 * Ponto único de cores, fontes e tema do app celular. Todo o pacote lê daqui na hora de pintar, então a troca de
 * tema vale sem recriar telas. (Quando o sistema de design {@code gui.ds} está disponível, as cores vêm dele.)
 */
final class Cores {
    private Cores() { }

    // ------------------------------------------------------------------ tema
    static boolean escuro() { return Base.escuro(); }
    static void alternarTema() { Base.alternar(); }
    static void ouvir(Runnable r) { Base.ouvir(r); }
    static void pararDeOuvir(Runnable r) { Base.pararDeOuvir(r); }

    // ------------------------------------------------------------------ cores
    static Color fundo() { return Base.fundo(); }
    static Color superficie() { return Base.superficie(); }
    static Color superficieAlta() { return Base.superficieAlta(); }
    static Color campo() { return Base.campo(); }
    static Color texto() { return Base.texto(); }
    static Color textoSuave() { return Base.textoSuave(); }
    static Color textoSobrePrimaria() { return Base.textoSobrePrimaria(); }
    static Color borda() { return Base.borda(); }
    static Color divisor() { return Base.divisor(); }
    static Color primaria() { return Base.primaria(); }
    static Color primariaHover() { return Base.primariaHover(); }
    static Color primariaPressionada() { return Base.primariaPressionada(); }
    static Color sucesso() { return Base.sucesso(); }
    static Color erro() { return Base.erro(); }
    static Color aviso() { return Base.aviso(); }
    static Color sucessoFundo() { return Base.sucessoFundo(); }
    static Color erroFundo() { return Base.erroFundo(); }
    static Color avisoFundo() { return Base.avisoFundo(); }
    static Color infoFundo() { return Base.infoFundo(); }
    static Color trilho() { return Base.trilho(); }
    static Color[] categorias() { return Base.categorias(); }

    /** Cor com transparência. */
    static Color alfa(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    /** Mistura {@code a} e {@code b} (t = 0 devolve a, t = 1 devolve b). */
    static Color misturar(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // ------------------------------------------------------------------ fontes
    static Font fonte(float tamanho, boolean negrito) {
        return Tokens.fonte(negrito ? Font.BOLD : Font.PLAIN, tamanho);
    }
}
