package gui;

import gui.ds.Icones;
import gui.ds.Tokens;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Menu lateral com ícones: um item por seção; o selecionado fica destacado. Navegável pelo teclado (Tab, Enter, setas). */
class PainelMenuLateral extends JPanel {
    private final Map<String, Item> itens = new LinkedHashMap<>();
    private final Consumer<String> aoEscolher;
    private String selecionado;

    PainelMenuLateral(Consumer<String> aoEscolher) {
        this.aoEscolher = aoEscolher;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_3, Tokens.ESP_2, Tokens.ESP_3, Tokens.ESP_2));
    }

    /** Adiciona um componente qualquer (cabeçalho, separador) no fluxo do menu. */
    void adicionar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        add(c);
    }

    void espaco(int px) { add(Box.createVerticalStrut(px)); }

    void item(String chave, String rotulo, Icones.Nome icone) {
        Item i = new Item(chave, rotulo, icone);
        itens.put(chave, i);
        i.setAlignmentX(LEFT_ALIGNMENT);
        add(i);
        add(Box.createVerticalStrut(2));
    }

    void selecionar(String chave) {
        selecionado = chave;
        repaint();
    }

    String selecionado() { return selecionado; }

    private void mover(String chave, int passo) {
        String[] chaves = itens.keySet().toArray(new String[0]);
        for (int i = 0; i < chaves.length; i++) {
            if (chaves[i].equals(chave)) {
                int novo = Math.max(0, Math.min(chaves.length - 1, i + passo));
                itens.get(chaves[novo]).focoTeclado = true;
                itens.get(chaves[novo]).requestFocusInWindow();
                return;
            }
        }
    }

    @Override public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width, 212), d.height);
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(Tokens.superficie());
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(Tokens.divisor());
        g.fillRect(getWidth() - 1, 0, 1, getHeight());
    }

    @Override public boolean isOpaque() { return true; }

    private final class Item extends JComponent {
        private final String chave, rotulo;
        private final Icones.Nome icone;
        private boolean sobre;
        private boolean focoTeclado;

        Item(String chave, String rotulo, Icones.Nome icone) {
            this.chave = chave;
            this.rotulo = rotulo;
            this.icone = icone;
            setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { sobre = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { aoEscolher.accept(chave); }
            });
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    focoTeclado = true;
                    repaint();
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> aoEscolher.accept(chave);
                        case KeyEvent.VK_DOWN -> mover(chave, 1);
                        case KeyEvent.VK_UP -> mover(chave, -1);
                        default -> { }
                    }
                }
            });
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) {
                    focoTeclado = e.getCause().name().startsWith("TRAVERSAL") || e.getCause() == java.awt.event.FocusEvent.Cause.UNKNOWN && focoTeclado;
                    repaint();
                }
                @Override public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
            });
        }

        @Override public Dimension getPreferredSize() { return new Dimension(196, 42); }

        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 42); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean ativo = chave.equals(selecionado);
            int w = getWidth(), h = getHeight();
            if (ativo) {
                g.setColor(Tokens.selecao());
                g.fillRoundRect(0, 0, w, h, Tokens.RAIO_M, Tokens.RAIO_M);
                g.setColor(Tokens.primaria());
                g.fillRoundRect(0, 9, 4, h - 18, 4, 4);
            } else if (sobre) {
                Color c = Tokens.selecao();
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 110));
                g.fillRoundRect(0, 0, w, h, Tokens.RAIO_M, Tokens.RAIO_M);
            }
            if (isFocusOwner() && focoTeclado) {
                g.setColor(Tokens.primaria());
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(1, 1, w - 3, h - 3, Tokens.RAIO_M, Tokens.RAIO_M);
            }
            Color cor = ativo ? Tokens.primaria() : Tokens.textoSuave();
            Icones.icone(icone, 20, ativo ? Tokens.acento() : Tokens.texto()).paintIcon(this, g, 14, (h - 20) / 2);
            g.setFont(Tokens.fonte(ativo ? Tokens.Tipo.CORPO_FORTE : Tokens.Tipo.CORPO));
            g.setColor(ativo ? Tokens.texto() : Tokens.texto());
            java.awt.FontMetrics fm = g.getFontMetrics();
            g.drawString(rotulo, 14 + 20 + 12, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }
}
