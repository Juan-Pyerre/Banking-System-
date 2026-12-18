package gui.ds;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Mensagem amigável para listas sem itens: ícone grande, título, texto e uma ação opcional. */
public class EstadoVazio extends JPanel {
    public EstadoVazio(Icones.Nome icone, String titulo, String texto, JComponent acaoOuNull) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(Tokens.ESP_5, Tokens.ESP_5, Tokens.ESP_5, Tokens.ESP_5));
        JComponent bola = new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(72, 72); }
            @Override public Dimension getMaximumSize() { return getPreferredSize(); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Desenho.g2(g0);
                g.setColor(Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.10));
                g.fill(new Ellipse2D.Double(0, 0, 72, 72));
                g.setColor(Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.18));
                g.fill(new Ellipse2D.Double(10, 10, 52, 52));
                Icones.icone(icone, 28, Tokens.acento()).paintIcon(this, g, 22, 22);
                g.dispose();
            }
        };
        bola.setAlignmentX(CENTER_ALIGNMENT);
        add(bola);
        add(Box.createVerticalStrut(Tokens.ESP_3));
        JLabel t = Textos.subtitulo(titulo);
        t.setAlignmentX(CENTER_ALIGNMENT);
        add(t);
        if (texto != null && !texto.isBlank()) {
            add(Box.createVerticalStrut(Tokens.ESP_1));
            JLabel x = Textos.quebraLinha(texto, 280);
            x.setForeground(Tokens.textoSuave());
            x.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            x.setAlignmentX(CENTER_ALIGNMENT);
            add(x);
        }
        if (acaoOuNull != null) {
            add(Box.createVerticalStrut(Tokens.ESP_4));
            acaoOuNull.setAlignmentX(CENTER_ALIGNMENT);
            add(acaoOuNull);
        }
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    static Color cinza() { return Tokens.textoSuave(); }
}
