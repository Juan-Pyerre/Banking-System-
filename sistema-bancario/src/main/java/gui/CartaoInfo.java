package gui;

import java.awt.BorderLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Cartão informativo: ícone à esquerda, título e texto explicativo. */
class CartaoInfo extends gui.ds.Cartao {

    CartaoInfo(IconeMarca.Tipo icone, String titulo, String htmlDescricao) {
        super();
        setLayout(new BorderLayout(16, 0));
        comPadding(14);

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setOpaque(false);
        lateral.add(new IconeMarca(icone, 52), BorderLayout.NORTH);

        JLabel t = gui.ds.Textos.subtitulo(titulo);
        t.setForeground(Ui.DESTAQUE);
        JLabel d = gui.ds.Textos.corpo("<html><div style='width:330px'>" + htmlDescricao + "</div></html>");
        d.setVerticalAlignment(SwingConstants.TOP);

        JPanel texto = new JPanel(new BorderLayout(0, 6));
        texto.setOpaque(false);
        texto.add(t, BorderLayout.NORTH);
        texto.add(d, BorderLayout.CENTER);

        add(lateral, BorderLayout.WEST);
        add(texto, BorderLayout.CENTER);
    }
}
