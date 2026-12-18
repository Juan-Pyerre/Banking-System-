package gui.mobile;

import gui.ds.Icones;

/** As cinco abas da barra inferior. */
enum Aba {
    INICIO("Início", Icones.Nome.INICIO),
    PIX("Pix", Icones.Nome.PIX),
    CARTOES("Cartões", Icones.Nome.CARTAO),
    EXTRATO("Extrato", Icones.Nome.EXTRATO),
    PERFIL("Perfil", Icones.Nome.PERFIL);

    final String rotulo;
    final Icones.Nome icone;

    Aba(String rotulo, Icones.Nome icone) {
        this.rotulo = rotulo;
        this.icone = icone;
    }
}
