package gui.mobile;

import gui.ds.Icones;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

/** Cartão pequeno de contexto: ícone, título e subtítulo (destino de uma operação, conta usada…). */
final class CartaoInfoApp extends Superficie {
    CartaoInfoApp(Icones.Nome icone, String titulo, String subtitulo) {
        super(20, Cores::superficie, new BorderLayout(14, 0));
        comBorda();
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel oi = new JPanel(new BorderLayout());
        oi.setOpaque(false);
        oi.add(new Emblema(icone, Cores::infoFundo, Cores::primaria, 44), BorderLayout.NORTH);
        add(oi, BorderLayout.WEST);
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(Rotulo.forte(titulo));
        t.add(Tela.espaco(3));
        t.add(Rotulo.legenda(subtitulo));
        add(t, BorderLayout.CENTER);
    }

    @Override public java.awt.Dimension getMaximumSize() { return new java.awt.Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
}
