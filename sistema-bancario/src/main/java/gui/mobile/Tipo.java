package gui.mobile;

import gui.ds.Icones;
import java.awt.Color;

/** Natureza de uma mensagem ao usuário. */
enum Tipo {
    SUCESSO(Icones.Nome.CHECK), ERRO(Icones.Nome.ALERTA), AVISO(Icones.Nome.ALERTA), INFO(Icones.Nome.INFO);

    final Icones.Nome icone;

    Tipo(Icones.Nome icone) { this.icone = icone; }

    Color cor() {
        return switch (this) {
            case SUCESSO -> Cores.sucesso();
            case ERRO -> Cores.erro();
            case AVISO -> Cores.aviso();
            case INFO -> Cores.primaria();
        };
    }

    Color fundo() {
        return switch (this) {
            case SUCESSO -> Cores.sucessoFundo();
            case ERRO -> Cores.erroFundo();
            case AVISO -> Cores.avisoFundo();
            case INFO -> Cores.infoFundo();
        };
    }
}
