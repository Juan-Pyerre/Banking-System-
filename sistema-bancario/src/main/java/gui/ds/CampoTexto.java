package gui.ds;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;

/** Campo arredondado com ícone opcional, texto de ajuda (placeholder) e mensagem de erro. */
public class CampoTexto extends JPanel {
    private final JTextField campo;
    private final Caixa caixa;
    private final JLabel erroRotulo = Textos.legenda("");
    private boolean comErro;
    private boolean foco;

    public CampoTexto(String placeholder) { this(placeholder, null); }

    public CampoTexto(String placeholder, Icones.Nome icone) { this(placeholder, icone, new TextoComDica(placeholder)); }

    protected CampoTexto(String placeholder, Icones.Nome icone, JTextField campo) {
        super(new BorderLayout(0, 4));
        this.campo = campo;
        setOpaque(false);
        campo.setOpaque(false);
        campo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        campo.setFont(Tokens.fonte(Tokens.Tipo.CORPO));
        campo.putClientProperty("dica", placeholder);
        campo.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { foco = true; caixa.repaint(); }
            @Override public void focusLost(FocusEvent e) { foco = false; caixa.repaint(); }
        });
        caixa = new Caixa(icone);
        caixa.add(campo, BorderLayout.CENTER);
        add(caixa, BorderLayout.CENTER);
        erroRotulo.setForeground(Tokens.erro());
        erroRotulo.setVisible(false);
        add(erroRotulo, BorderLayout.SOUTH);
        atualizarCores();
    }

    private void atualizarCores() {
        campo.setForeground(Tokens.texto());
        campo.setCaretColor(Tokens.acento());
        campo.setSelectionColor(Tokens.ROXO);
        campo.setSelectedTextColor(Color.WHITE);
        campo.setDisabledTextColor(Tokens.textoSuave());
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (campo != null) atualizarCores();
    }

    /** Área de entrada (onde ficam o campo e o ícone). */
    protected JPanel caixa() { return caixa; }

    public JTextField campo() { return campo; }

    public String texto() { return campo.getText(); }

    public void texto(String t) { campo.setText(t); }

    public CampoTexto erro(String mensagemOuNull) {
        comErro = mensagemOuNull != null && !mensagemOuNull.isBlank();
        erroRotulo.setText(comErro ? mensagemOuNull : "");
        erroRotulo.setForeground(Tokens.erro());
        erroRotulo.setVisible(comErro);
        caixa.repaint();
        revalidate();
        return this;
    }

    @Override
    public void setEnabled(boolean e) {
        super.setEnabled(e);
        campo.setEnabled(e);
        caixa.repaint();
    }

    @Override
    public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    @Override
    public boolean requestFocusInWindow() { return campo.requestFocusInWindow(); }

    private final class Caixa extends JPanel {
        private final Icones.Nome icone;

        Caixa(Icones.Nome icone) {
            super(new BorderLayout(8, 0));
            this.icone = icone;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, icone != null ? 42 : 14, 0, 14));
        }

        @Override public Dimension getPreferredSize() { return new Dimension(super.getPreferredSize().width, 44); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = Desenho.g2(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(isEnabled() && campo.isEnabled() ? Tokens.campo() : Tokens.misturar(Tokens.campo(), Tokens.fundo(), 0.6));
            g.fill(Desenho.rr(0, 0, w, h, Tokens.RAIO_M));
            Color borda = comErro ? Tokens.erro() : foco ? Tokens.primaria() : Tokens.borda();
            g.setColor(borda);
            g.setStroke(new BasicStroke(foco || comErro ? 2f : 1f));
            double e = foco || comErro ? 1 : 0.5;
            g.draw(Desenho.rr(e, e, w - 2 * e, h - 2 * e, Tokens.RAIO_M));
            if (icone != null) {
                Icones.icone(icone, 20, comErro ? Tokens.erro() : foco ? Tokens.acento() : Tokens.textoSuave()).paintIcon(this, g, 13, (h - 20) / 2);
            }
            g.dispose();
        }
    }

    /** Pinta o texto de ajuda quando o campo está vazio. */
    static void pintarDica(JTextComponent c, Graphics g0) {
        Object dica = c.getClientProperty("dica");
        if (dica == null || c.getDocument().getLength() > 0) return;
        Graphics2D g = Desenho.g2(g0);
        g.setFont(c.getFont());
        g.setColor(Tokens.textoSuave());
        java.awt.FontMetrics fm = g.getFontMetrics();
        java.awt.Insets in = c.getInsets();
        g.drawString(String.valueOf(dica), in.left, (c.getHeight() - fm.getHeight()) / 2f + fm.getAscent());
        g.dispose();
    }

    private static final class TextoComDica extends JTextField {
        TextoComDica(String dica) { putClientProperty("dica", dica); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            pintarDica(this, g);
        }
    }

    static final class SenhaComDica extends JPasswordField {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            pintarDica(this, g);
        }
    }

    JComponent areaCampo() { return caixa; }
}
