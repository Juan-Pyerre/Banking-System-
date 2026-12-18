package gui.ds;

import java.awt.Color;
import java.awt.Font;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/** Tema claro/escuro. A troca reinstala o visual base e avisa quem estiver ouvindo. */
public final class Tema {
    private static volatile boolean escuro;
    private static final List<Runnable> PRIMEIROS = new CopyOnWriteArrayList<>();
    private static final List<Runnable> OUVINTES = new CopyOnWriteArrayList<>();
    private static volatile Consumer<Boolean> gravador;

    private Tema() { }

    public static boolean escuro() { return escuro; }

    /** Muda só a paleta (sem avisar ninguém nem mexer no visual base). Usado na carga da preferência gravada. */
    public static void definirSilencioso(boolean modoEscuro) { escuro = modoEscuro; }

    /** Troca a paleta, reinstala o visual base e avisa os ouvintes (na thread da interface). */
    public static void definir(boolean modoEscuro) {
        Runnable r = () -> {
            escuro = modoEscuro;
            for (Runnable p : PRIMEIROS) executar(p);
            instalarVisual();
            for (Runnable o : OUVINTES) executar(o);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(r);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (InvocationTargetException e) {
                throw new IllegalStateException(e.getCause());
            }
        }
    }

    /** Inverte o tema e grava a preferência (se alguém registrou o gravador). */
    public static void alternar() {
        boolean novo = !escuro;
        definir(novo);
        Consumer<Boolean> g = gravador;
        if (g != null) {
            try {
                g.accept(novo);
            } catch (RuntimeException ignorada) {
                // não gravou: o tema vale só nesta sessão
            }
        }
    }

    /** Registra quem grava a preferência de tema (feito por gui.Temas). */
    public static void registrarGravador(Consumer<Boolean> quemGrava) { gravador = quemGrava; }

    public static void ouvir(Runnable aoMudar) { if (!OUVINTES.contains(aoMudar)) OUVINTES.add(aoMudar); }

    public static void pararDeOuvir(Runnable aoMudar) { OUVINTES.remove(aoMudar); PRIMEIROS.remove(aoMudar); }

    /** Ouvinte que roda antes dos demais (para quem guarda cores em cache, como gui.Ui). */
    public static void ouvirAntes(Runnable aoMudar) { if (!PRIMEIROS.contains(aoMudar)) PRIMEIROS.add(aoMudar); }

    private static void executar(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException ex) {
            ex.printStackTrace();
        }
    }

    /** Instala o Nimbus com a paleta atual (cores base e fonte). */
    public static void instalarVisual() {
        Tokens.carregarFontes();
        boolean e = escuro;
        UIManager.put("control", Tokens.fundo());
        UIManager.put("nimbusBase", e ? new Color(0x2A2E31) : Tokens.GRAFITE);
        UIManager.put("nimbusBlueGrey", e ? new Color(0x3A3E42) : new Color(0x9EA29E));
        UIManager.put("nimbusSelectionBackground", Tokens.primaria());
        UIManager.put("nimbusFocus", Tokens.VERDE_CLARO);
        UIManager.put("nimbusLightBackground", Tokens.campo());
        UIManager.put("nimbusOrange", Tokens.primaria());
        UIManager.put("nimbusDisabledText", e ? new Color(0x7C8185) : new Color(0x8E9290));
        UIManager.put("text", Tokens.texto());
        UIManager.put("nimbusSelectedText", Color.WHITE);
        UIManager.put("info", Tokens.superficieAlta());
        UIManager.put("ToolTip.background", Tokens.superficieAlta());
        UIManager.put("ToolTip.foreground", Tokens.texto());
        UIManager.put("OptionPane.background", Tokens.fundo());
        UIManager.put("Panel.background", Tokens.fundo());
        UIManager.put("OptionPane.messageForeground", Tokens.texto());
        try {
            UIManager.setLookAndFeel(new javax.swing.plaf.nimbus.NimbusLookAndFeel());
        } catch (Exception ignorada) {
            // segue com o visual padrão do Java
        }
        FontUIResource base = new FontUIResource(Tokens.fonte(Font.PLAIN, 14));
        UIManager.put("defaultFont", base);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", base);
        UIManager.put("ToolTip.font", base);
    }
}
