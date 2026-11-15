package gui;

import app.Aplicacao;

/** Escolha entre tema claro e escuro; a preferência fica gravada no banco e vale na próxima abertura. */
final class Temas {
    private Temas() { }

    /** Lê a preferência gravada e instala o visual. Chamar antes de criar qualquer tela. */
    static void carregar(Aplicacao app) {
        try {
            app.config.ler("tema").ifPresent(t -> Ui.definirTema("escuro".equals(t)));
        } catch (RuntimeException ignorada) {
            // sem preferência gravada: tema claro
        }
        Ui.instalarTema();
    }

    static void alternar(Aplicacao app) {
        definir(app, !Ui.escuro());
    }

    static void definir(Aplicacao app, boolean escuro) {
        if (Ui.escuro() == escuro) return;
        Ui.definirTema(escuro);
        Ui.instalarTema();
        try {
            app.config.gravar("tema", escuro ? "escuro" : "claro");
        } catch (RuntimeException ignorada) {
            // não conseguiu gravar: o tema vale só nesta sessão
        }
        Janelas.reconstruirTodas();
    }

    /** Texto do botão que troca o tema (mostra o tema para o qual vai mudar). */
    static String rotuloDoBotao() { return Ui.escuro() ? "Modo claro" : "Modo escuro"; }
}
