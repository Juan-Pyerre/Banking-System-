package gui.mobile;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Passo de digitação de valor: número grande, teclado na tela (ou do computador) e botão para seguir. */
class TelaValor extends Tela {
    private static final long MAXIMO_CENTAVOS = 99_999_999_999L;

    private long centavos;
    private final Rotulo valor = new Rotulo("R$ 0,00", 40, true, Cores::texto);
    private final Rotulo apoio = new Rotulo(" ", 13, false, Cores::textoSuave);
    private final BotaoApp continuar;

    /**
     * @param topo  cartão com o contexto (destino, conta…), ou null
     * @param extra campo opcional abaixo do valor (mensagem do Pix), ou null
     */
    TelaValor(AppCelular app, String titulo, JComponent topo, JComponent extra, String rotuloBotao, Consumer<BigDecimal> aoContinuar) {
        super(app);
        add(cabecalho(titulo), BorderLayout.NORTH);
        setFocusable(true);

        JPanel meio = new JPanel();
        meio.setOpaque(false);
        meio.setLayout(new BoxLayout(meio, BoxLayout.Y_AXIS));
        meio.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 24));
        if (topo != null) {
            topo.setAlignmentX(Component.LEFT_ALIGNMENT);
            meio.add(topo);
        }
        meio.add(javax.swing.Box.createVerticalGlue());
        valor.setAlignmentX(Component.CENTER_ALIGNMENT);
        apoio.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel bloco = new JPanel();
        bloco.setOpaque(false);
        bloco.setLayout(new BoxLayout(bloco, BoxLayout.Y_AXIS));
        bloco.setAlignmentX(Component.LEFT_ALIGNMENT);
        bloco.add(valor);
        bloco.add(Tela.espaco(4));
        bloco.add(apoio);
        meio.add(bloco);
        meio.add(javax.swing.Box.createVerticalGlue());
        if (extra != null) {
            extra.setAlignmentX(Component.LEFT_ALIGNMENT);
            meio.add(extra);
            meio.add(Tela.espaco(12));
        }
        add(meio, BorderLayout.CENTER);

        continuar = BotaoApp.primario(rotuloBotao, () -> aoContinuar.accept(valorAtual()));
        continuar.setEnabled(false);
        JPanel base = new JPanel();
        base.setOpaque(false);
        base.setLayout(new BoxLayout(base, BoxLayout.Y_AXIS));
        base.setBorder(BorderFactory.createEmptyBorder(0, 24, 26, 24));
        base.add(Tela.esticar(continuar));
        base.add(Tela.espaco(14));
        Teclado t = new Teclado(this::tecla, 52);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        base.add(t);
        add(base, BorderLayout.SOUTH);

        addKeyListener(new KeyAdapter() {
            @Override public void keyTyped(KeyEvent e) {
                if (Character.isDigit(e.getKeyChar())) tecla(String.valueOf(e.getKeyChar()));
            }
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE) tecla("<");
                else if (e.getKeyCode() == KeyEvent.VK_ENTER && continuar.isEnabled()) continuar.doClick();
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }
        });
    }

    @Override boolean mostraAbas() { return false; }

    @Override void aoMostrar() { SwingUtilities.invokeLater(this::requestFocusInWindow); }

    /** Texto pequeno abaixo do valor (ex.: saldo disponível). */
    void apoio(String texto) { apoio.setText(texto); }

    BigDecimal valorAtual() { return BigDecimal.valueOf(centavos, 2); }

    BotaoApp botao() { return continuar; }

    void tecla(String t) {
        if (t.equals("<")) centavos /= 10;
        else if (centavos * 10 + (t.charAt(0) - '0') <= MAXIMO_CENTAVOS) centavos = centavos * 10 + (t.charAt(0) - '0');
        valor.setText(Fmt.moeda(valorAtual()));
        continuar.setEnabled(centavos > 0);
    }
}
