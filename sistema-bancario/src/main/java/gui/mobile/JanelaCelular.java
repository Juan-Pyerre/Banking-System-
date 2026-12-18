package gui.mobile;

import app.Aplicacao;
import domain.Conta;
import gui.ds.Tema;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * A janela do "Ver como app": um smartphone desenhado (moldura, ilha, barra de status) com a tela do app do cliente
 * dentro, 390 x 844 px, funcionando com os mesmos serviços do desktop. Uma janela por vez.
 */
public final class JanelaCelular extends JFrame {
    /** Altura mínima de tela útil para mostrar o celular em tamanho natural (Q9). */
    static final int ALTURA_NATURAL = 940;

    private static JanelaCelular instancia;
    /** Só para testes: força uma escala (0 = automática). */
    static double escalaForcada = 0;

    private final AppCelular celular;
    private final Runnable ouvinteTema;
    private final double escala;

    private JanelaCelular(Aplicacao app, double escala) {
        super("JY Bank — App");
        this.escala = escala;
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setIconImages(icones());
        setResizable(false);

        this.celular = new AppCelular(app, this);
        Corpo corpo = new Corpo(celular, JanelaCelular::fechar);
        JComponent conteudo = escala < 0.999 ? Escala.de(corpo, escala, Corpo.LARGURA, Corpo.ALTURA) : corpo;
        setContentPane(conteudo);
        getRootPane().setOpaque(false);
        getLayeredPane().setOpaque(false);
        pack();
        setSize(new Dimension((int) Math.round(Corpo.LARGURA * escala), (int) Math.round(Corpo.ALTURA * escala)));

        ouvinteTema = () -> SwingUtilities.invokeLater(celular::temaMudou);
        Tema.ouvir(ouvinteTema);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { fechar(); }
            @Override public void windowActivated(WindowEvent e) { celular.atualizarAoVoltar(); }
        });
    }

    // ------------------------------------------------------------------ API pública (contrato)
    /** Abre (ou traz para frente) a janela do app. {@code contaOuNull == null} abre na tela de acesso do app. */
    public static JanelaCelular abrir(Aplicacao app, Conta contaOuNull) {
        if (!SwingUtilities.isEventDispatchThread()) {
            JanelaCelular[] r = new JanelaCelular[1];
            try {
                SwingUtilities.invokeAndWait(() -> r[0] = abrir(app, contaOuNull));
            } catch (Exception e) {
                throw new IllegalStateException("Não foi possível abrir o app: " + e.getMessage(), e);
            }
            return r[0];
        }
        if (instancia == null) {
            double escala = escalaForcada > 0 ? escalaForcada : escalaDaTela();
            instancia = new JanelaCelular(app, escala);
            instancia.posicionar();
            if (contaOuNull != null) instancia.celular.entrar(contaOuNull);
            else instancia.celular.irParaAcesso(null);
            instancia.setVisible(true);
        } else {
            JanelaCelular j = instancia;
            if (contaOuNull != null && (j.celular.conta() == null || j.celular.conta().getId() != contaOuNull.getId())) {
                j.celular.entrar(contaOuNull);
            }
            if ((j.getExtendedState() & ICONIFIED) != 0) j.setExtendedState(NORMAL);
            j.toFront();
            j.requestFocus();
        }
        return instancia;
    }

    public static boolean aberta() { return instancia != null && instancia.isDisplayable(); }

    public static void fechar() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(JanelaCelular::fechar);
            return;
        }
        JanelaCelular j = instancia;
        instancia = null;
        if (j != null) j.descartar();
    }

    // ------------------------------------------------------------------ detalhes
    /** O app dentro da moldura (usado pelos testes e pelo gerador de prévias). */
    AppCelular celular() { return celular; }

    double escala() { return escala; }

    static JanelaCelular instancia() { return instancia; }

    /** Monta a janela sem mostrar (testes e gerador de prévias). Encerre com {@link #descartar()}. */
    static JanelaCelular criar(Aplicacao app, double escala) {
        JanelaCelular j = new JanelaCelular(app, escala);
        j.validate();
        return j;
    }

    void descartar() {
        celular.aoFechar();
        Tema.pararDeOuvir(ouvinteTema);
        dispose();
    }

    private static double escalaDaTela() {
        if (GraphicsEnvironment.isHeadless()) return 1.0;
        GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        Rectangle b = gc.getBounds();
        int util = b.height - in.top - in.bottom;
        if (util >= ALTURA_NATURAL) return 1.0;
        return Math.max(0.5, util / (double) ALTURA_NATURAL);
    }

    private void posicionar() {
        GraphicsConfiguration gc = getGraphicsConfiguration();
        Rectangle b = gc.getBounds();
        Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        int x = b.x + b.width - getWidth() - 60;
        int y = b.y + in.top + Math.max(0, (b.height - in.top - in.bottom - getHeight()) / 2);
        setLocation(Math.max(b.x, x), y);
    }

    private static List<Image> icones() {
        List<Image> lista = new ArrayList<>();
        for (int t : new int[] {32, 64, 128}) {
            try (InputStream in = JanelaCelular.class.getResourceAsStream("/imagens/icone-" + t + ".png")) {
                if (in != null) lista.add(ImageIO.read(in));
            } catch (IOException ignorada) {
                // sem ícone: a janela usa o padrão
            }
        }
        return lista;
    }
}
