package gui.mobile;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.PlainDocument;

/** Campo de texto do app: rótulo acima, caixa arredondada de 52 px, placeholder e mensagem de erro embaixo. */
final class CampoApp extends JPanel {
    private final Rotulo rotulo;
    private final Rotulo mensagem = new Rotulo("", 12, false, Cores::erro);
    private final JTextField campo;
    private final Caixa caixa = new Caixa();
    private String placeholder = "";
    private String erro;
    private boolean foco;

    CampoApp(String rotuloTexto, String placeholder, boolean senha) {
        this.placeholder = placeholder == null ? "" : placeholder;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        rotulo = new Rotulo(rotuloTexto == null ? "" : rotuloTexto, 13, true, Cores::textoSuave);
        rotulo.setAlignmentX(LEFT_ALIGNMENT);
        rotulo.setBorder(BorderFactory.createEmptyBorder(0, 4, 6, 0));
        if (rotuloTexto != null && !rotuloTexto.isEmpty()) add(rotulo);

        campo = senha ? new CampoDeSenha() : new CampoDeTexto();
        init(campo);
        campo.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { foco = true; caixa.repaint(); }
            @Override public void focusLost(FocusEvent e) { foco = false; caixa.repaint(); }
        });
        caixa.setLayout(new BorderLayout());
        caixa.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        caixa.add(campo, BorderLayout.CENTER);
        caixa.setAlignmentX(LEFT_ALIGNMENT);
        add(caixa);

        mensagem.setAlignmentX(LEFT_ALIGNMENT);
        mensagem.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 0));
        mensagem.setVisible(false);
        add(mensagem);
    }

    /** Campo sem a pintura do Nimbus (a caixa arredondada é desenhada por fora) e com cores do tema. */
    private static final class CampoDeTexto extends JTextField {
        @Override public void updateUI() { setUI(new BasicTextFieldUI()); }
        @Override public Color getForeground() { return Cores.texto(); }
        @Override public Color getCaretColor() { return Cores.texto(); }
    }

    private static final class CampoDeSenha extends JPasswordField {
        @Override public void updateUI() {
            setUI(new BasicPasswordFieldUI());
            setEchoChar('\u2022');
        }
        @Override public Color getForeground() { return Cores.texto(); }
        @Override public Color getCaretColor() { return Cores.texto(); }
    }

    private static void init(JTextField f) {
        f.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        f.setOpaque(false);
        f.setBorder(BorderFactory.createEmptyBorder());
        f.setFont(Cores.fonte(17, false));
        f.setSelectionColor(Cores.alfa(Cores.primaria(), 90));
    }

    JTextField campo() { return campo; }

    String texto() {
        return campo instanceof JPasswordField p ? new String(p.getPassword()) : campo.getText();
    }

    void texto(String t) { campo.setText(t); }

    CampoApp aceitaSomenteDigitos(int maximo) {
        ((PlainDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                String limpo = s == null ? "" : s.replaceAll("\\D", "");
                int atual = fb.getDocument().getLength() - len;
                if (atual + limpo.length() > maximo) limpo = limpo.substring(0, Math.max(0, maximo - atual));
                if (!limpo.isEmpty() || (s == null || s.isEmpty())) super.replace(fb, off, len, limpo, a);
            }

            @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                replace(fb, off, 0, s, a);
            }
        });
        return this;
    }

    CampoApp limite(int maximo) {
        ((PlainDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                int atual = fb.getDocument().getLength() - len;
                String t = s == null ? "" : s;
                if (atual + t.length() > maximo) t = t.substring(0, Math.max(0, maximo - atual));
                super.replace(fb, off, len, t, a);
            }

            @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                replace(fb, off, 0, s, a);
            }
        });
        return this;
    }

    /** Mostra (ou, com null, limpa) a mensagem de erro e a borda vermelha. */
    void erro(String texto) {
        this.erro = texto;
        mensagem.setText(texto == null ? "" : Rotulo.html(texto, 320));
        mensagem.setVisible(texto != null);
        caixa.repaint();
        revalidate();
    }

    void pedirFoco() { campo.requestFocusInWindow(); }

    /** Desenha a caixa arredondada atrás do campo. */
    private final class Caixa extends JPanel {
        Caixa() { setOpaque(false); }

        @Override public Dimension getPreferredSize() { return new Dimension(super.getPreferredSize().width, 52); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 52); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Cores.campo());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            if (erro != null) {
                g.setColor(Cores.erro());
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 28, 28);
            } else if (foco) {
                g.setColor(Cores.primaria());
                g.setStroke(new java.awt.BasicStroke(2f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 28, 28);
            }
            if (!placeholder.isEmpty() && campo.getDocument().getLength() == 0) {
                g.setFont(campo.getFont());
                g.setColor(Cores.alfa(Cores.textoSuave(), 200));
                int y = (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent();
                g.drawString(placeholder, 16, y);
            }
            g.dispose();
        }
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    /** Útil para teste: o componente raiz. */
    JComponent componente() { return this; }
}
