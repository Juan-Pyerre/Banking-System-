package gui;

import app.Aplicacao;
import gui.ds.Tema;

/** Escolha entre tema claro e escuro; a preferência fica gravada no banco e vale na próxima abertura. */
final class Temas {
    private static boolean ouvindo;

    private Temas() { }

    /** Lê a preferência gravada e instala o visual. Chamar antes de criar qualquer tela. */
    static void carregar(Aplicacao app) {
        try {
            app.config.ler("tema").ifPresent(t -> Tema.definirSilencioso("escuro".equals(t)));
        } catch (RuntimeException ignorada) {
            // sem preferência gravada: tema claro
        }
        registrar(app);
        Ui.sincronizar();
        Ui.instalarTema();
    }

    /** Liga a gravação da preferência e a reconstrução das janelas a qualquer troca (inclusive a feita no app celular). */
    private static void registrar(Aplicacao app) {
        Tema.registrarGravador(escuro -> app.config.gravar("tema", escuro ? "escuro" : "claro"));
        if (!ouvindo) {
            ouvindo = true;
            Tema.ouvir(Janelas::reconstruirTodas);
        }
    }

    static void alternar(Aplicacao app) {
        registrar(app);
        Tema.alternar();
    }

    static void definir(Aplicacao app, boolean escuro) {
        if (Tema.escuro() == escuro) return;
        registrar(app);
        Tema.alternar();
    }

    /** Texto do botão que troca o tema (mostra o tema para o qual vai mudar). */
    static String rotuloDoBotao() { return Tema.escuro() ? "Modo claro" : "Modo escuro"; }
}
