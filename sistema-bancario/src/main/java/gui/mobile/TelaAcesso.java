package gui.mobile;

import domain.Conta;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.text.JTextComponent;

/** Tela de acesso: número da conta + PIN, com teclado numérico na tela. */
final class TelaAcesso extends Tela {
    private final CampoApp campoConta = new CampoApp("Número da conta", "Ex.: 1", false).aceitaSomenteDigitos(9);
    private final CampoApp campoPin = new CampoApp("PIN", "4 a 8 dígitos", true).aceitaSomenteDigitos(8);
    private final BotaoApp entrar;
    private final JPanel faixa = new JPanel(new BorderLayout());
    private final Rotulo textoFaixa = new Rotulo("", 13.5f, false, Cores::texto);
    private Tipo tipoFaixa = Tipo.INFO;
    private JTextComponent ativo;

    TelaAcesso(AppCelular app, String mensagemInicial) {
        super(app);
        entrar = BotaoApp.primario("Entrar", this::entrar);

        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBorder(BorderFactory.createEmptyBorder(8, 24, 0, 24));

        col.add(Tela.esticar(new Marca()));
        col.add(Tela.espaco(14));

        faixa.setOpaque(false);
        faixa.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        faixa.add(textoFaixa, BorderLayout.CENTER);
        JPanel faixaPintada = new Superficie(16, () -> tipoFaixa.fundo(), new BorderLayout());
        faixaPintada.add(faixa, BorderLayout.CENTER);
        faixaPintada.setAlignmentX(LEFT_ALIGNMENT);
        faixaPintada.setVisible(false);
        faixaRef = faixaPintada;
        col.add(faixaPintada);
        col.add(Tela.espaco(12));

        campoConta.setAlignmentX(LEFT_ALIGNMENT);
        campoPin.setAlignmentX(LEFT_ALIGNMENT);
        col.add(campoConta);
        col.add(Tela.espaco(12));
        col.add(campoPin);
        col.add(Tela.espaco(16));
        col.add(Tela.esticar(entrar));
        col.add(Tela.espaco(16));
        Teclado teclado = new Teclado(this::tecla, 52);
        teclado.setAlignmentX(LEFT_ALIGNMENT);
        col.add(teclado);
        add(col, BorderLayout.CENTER);

        FocusAdapter foco = new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { ativo = (JTextComponent) e.getComponent(); }
        };
        campoConta.campo().addFocusListener(foco);
        campoPin.campo().addFocusListener(foco);
        campoConta.campo().addActionListener(e -> campoPin.pedirFoco());
        campoPin.campo().addActionListener(e -> entrar());
        ativo = campoConta.campo();
        if (mensagemInicial != null) mostrarFaixa(mensagemInicial, Tipo.AVISO);
    }

    private JPanel faixaRef;

    @Override void aoMostrar() {
        javax.swing.SwingUtilities.invokeLater(() -> campoConta.pedirFoco());
    }

    private void mostrarFaixa(String texto, Tipo tipo) {
        tipoFaixa = tipo;
        textoFaixa.setText(Rotulo.html(texto, 300));
        textoFaixa.cor(() -> tipo == Tipo.ERRO ? Cores.erro() : tipo == Tipo.AVISO ? Cores.aviso() : Cores.texto());
        faixaRef.setVisible(true);
        revalidate();
        repaint();
    }

    private void tecla(String t) {
        JTextComponent c = ativo != null ? ativo : campoConta.campo();
        try {
            int len = c.getDocument().getLength();
            if (t.equals("<")) {
                if (len > 0) c.getDocument().remove(len - 1, 1);
            } else {
                c.getDocument().insertString(len, t, null);
            }
        } catch (javax.swing.text.BadLocationException ignorada) {
            // posição sempre válida
        }
    }

    private void entrar() {
        campoConta.erro(null);
        campoPin.erro(null);
        faixaRef.setVisible(false);
        String c = campoConta.texto().trim();
        String pin = campoPin.texto();
        if (c.isEmpty()) {
            campoConta.erro("Digite o número da conta (só números).");
            campoConta.pedirFoco();
            return;
        }
        if (pin.length() < 4) {
            campoPin.erro(pin.isEmpty() ? "Digite o PIN da conta." : "O PIN tem de 4 a 8 dígitos; você digitou " + pin.length() + ".");
            campoPin.pedirFoco();
            return;
        }
        int id;
        try {
            id = Integer.parseInt(c);
        } catch (NumberFormatException e) {
            campoConta.erro("Número de conta inválido: use só números (até 9 dígitos).");
            return;
        }
        entrar.ocupado(true);
        app.executar(() -> app.app.banco.autenticar(id, pin),
                (Conta conta) -> {
                    entrar.ocupado(false);
                    campoPin.texto("");
                    app.entrar(conta);
                },
                msg -> {
                    entrar.ocupado(false);
                    campoPin.texto("");
                    mostrarFaixa(msg, Tipo.ERRO);
                });
    }

    /** Marca do banco: quadrado com gradiente e o nome. */
    private static final class Marca extends JComponent {
        @Override public Dimension getPreferredSize() { return new Dimension(342, 112); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 112); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tela.qualidade(g);
            int x = (getWidth() - 64) / 2;
            g.setPaint(Tokens.gradienteMarca(x, 0, x + 64, 64));
            g.fillRoundRect(x, 0, 64, 64, 22, 22);
            g.setColor(java.awt.Color.WHITE);
            g.setFont(Cores.fonte(26, true));
            FontMetrics fm = g.getFontMetrics();
            g.drawString("JY", x + (64 - fm.stringWidth("JY")) / 2, (64 - fm.getHeight()) / 2 + fm.getAscent());
            g.setColor(Cores.texto());
            g.setFont(Cores.fonte(24, true));
            fm = g.getFontMetrics();
            g.drawString("JY Bank", (getWidth() - fm.stringWidth("JY Bank")) / 2, 94);
            g.setColor(Cores.textoSuave());
            g.setFont(Cores.fonte(13.5f, false));
            fm = g.getFontMetrics();
            String s = "Entre com o número da conta e o PIN";
            g.drawString(s, (getWidth() - fm.stringWidth(s)) / 2, 112);
            g.dispose();
        }
    }
}
