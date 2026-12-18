package gui.mobile;

import gui.ds.Tema;
import gui.ds.Tokens;
import java.awt.Color;

/** Liga o app celular ao sistema de design ({@code gui.ds}): cores, tema e fonte vêm de lá. */
final class Base {
    private Base() { }

    static boolean escuro() { return Tema.escuro(); }
    static void alternar() { Tema.alternar(); }
    static void ouvir(Runnable r) { Tema.ouvir(r); }
    static void pararDeOuvir(Runnable r) { Tema.pararDeOuvir(r); }

    static Color fundo() { return Tokens.fundo(); }
    static Color superficie() { return Tokens.superficie(); }
    static Color superficieAlta() { return Tokens.superficieAlta(); }
    static Color campo() { return Tokens.campo(); }
    static Color texto() { return Tokens.texto(); }
    static Color textoSuave() { return Tokens.textoSuave(); }
    static Color textoSobrePrimaria() { return Tokens.textoSobrePrimaria(); }
    static Color borda() { return Tokens.borda(); }
    static Color divisor() { return Tokens.divisor(); }
    static Color primaria() { return Tokens.primaria(); }
    static Color primariaHover() { return Tokens.primariaHover(); }
    static Color primariaPressionada() { return Tokens.primariaPressionada(); }
    static Color sucesso() { return Tokens.sucesso(); }
    static Color erro() { return Tokens.erro(); }
    static Color aviso() { return Tokens.aviso(); }
    static Color sucessoFundo() { return Tokens.sucessoFundo(); }
    static Color erroFundo() { return Tokens.erroFundo(); }
    static Color avisoFundo() { return Tokens.avisoFundo(); }
    static Color infoFundo() { return Tokens.infoFundo(); }
    static Color trilho() { return Tokens.trilho(); }
    static Color[] categorias() { return Tokens.categorias(); }
}
