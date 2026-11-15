package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Cartão informativo: ícone à esquerda, título e texto explicativo. */
class CartaoInfo extends JPanel {

    CartaoInfo(IconeMarca.Tipo icone, String titulo, String htmlDescricao) {
        super(new BorderLayout(16, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 22, 20));

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setOpaque(false);
        lateral.add(new IconeMarca(icone, 52), BorderLayout.NORTH);

        JLabel t = new JLabel(titulo);
        t.setFont(Ui.fonte(Font.BOLD, 17));
        t.setForeground(Ui.DESTAQUE);
        JLabel d = new JLabel("<html><div style='width:330px'>" + htmlDescricao + "</div></html>");
        d.setFont(Ui.fonte(Font.PLAIN, 14));
        d.setForeground(Ui.TEXTO);
        d.setVerticalAlignment(SwingConstants.TOP);

        JPanel texto = new JPanel(new BorderLayout(0, 6));
        texto.setOpaque(false);
        texto.add(t, BorderLayout.NORTH);
        texto.add(d, BorderLayout.CENTER);

        add(lateral, BorderLayout.WEST);
        add(texto, BorderLayout.CENTER);
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setColor(Ui.SOMBRA);
        g.fillRoundRect(2, 4, w - 5, h - 7, 20, 20);
        g.setColor(Ui.CARTAO);
        g.fillRoundRect(0, 0, w - 4, h - 6, 18, 18);
        g.setColor(Ui.BORDA);
        g.drawRoundRect(0, 0, w - 5, h - 7, 18, 18);
        g.dispose();
    }
}
