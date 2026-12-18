package gui;

import gui.ds.Textos;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Moldura de uma seção da área do administrador: título, uma linha explicando para que serve, e o conteúdo. */
final class Secao {
    private Secao() { }

    static JPanel com(String titulo, String subtitulo, JComponent conteudo) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        JLabel t = Textos.titulo(titulo);
        JLabel s = Textos.suave("<html><div style='width:540px'>" + subtitulo + "</div></html>");
        JPanel topo = new JPanel(new BorderLayout(0, 4));
        topo.setOpaque(false);
        topo.add(t, BorderLayout.NORTH);
        topo.add(s, BorderLayout.CENTER);
        p.add(topo, BorderLayout.NORTH);
        p.add(conteudo, BorderLayout.CENTER);
        return p;
    }
}
