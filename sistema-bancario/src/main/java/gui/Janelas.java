package gui;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Lista das janelas abertas, para que a troca de tema valha em todas ao mesmo tempo. */
final class Janelas {
    private static final List<Reconstruivel> ABERTAS = new CopyOnWriteArrayList<>();

    private Janelas() { }

    static void registrar(Reconstruivel janela) { ABERTAS.add(janela); }

    static void remover(Reconstruivel janela) { ABERTAS.remove(janela); }

    static void reconstruirTodas() {
        for (Reconstruivel j : ABERTAS) j.reconstruir();
    }
}
