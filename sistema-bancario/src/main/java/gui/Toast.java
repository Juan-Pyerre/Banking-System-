package gui;

import gui.ds.Avisos;

/** Aviso que aparece no canto da tela e some sozinho (usado pelas notificações do sistema). */
final class Toast {
    private Toast() { }

    /** Deve ser chamado na thread da interface. */
    static void mostrar(String titulo, String texto, Avisos.Tipo tipo) {
        Avisos.mostrar(null, titulo, texto, tipo);
    }
}
