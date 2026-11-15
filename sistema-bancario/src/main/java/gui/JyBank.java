package gui;

import app.Aplicacao;

/** Ponto de entrada da interface gráfica. */
public final class JyBank {
    private JyBank() { }

    /** Instala o tema salvo e abre a janela principal. Deve ser chamado na thread da interface. */
    public static void iniciar(Aplicacao app) {
        Temas.carregar(app);
        app.notificador.adicionar(new ObservadorToast());
        new JanelaPrincipal(app).setVisible(true);
    }
}
