package gui.mobile;

import gui.ds.Icones;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Ícone dentro de um círculo colorido (resultado de operação, itens de lista, ações). */
final class Emblema extends JComponent {
    private final Icones.Nome icone;
    private final Supplier<Color> fundo, cor;
    private final int tamanho;

    Emblema(Icones.Nome icone, Supplier<Color> fundo, Supplier<Color> cor, int tamanho) {
        this.icone = icone;
        this.fundo = fundo;
        this.cor = cor;
        this.tamanho = tamanho;
        setOpaque(false);
    }

    @Override public Dimension getPreferredSize() { return new Dimension(tamanho, tamanho); }
    @Override public Dimension getMinimumSize() { return getPreferredSize(); }
    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Tela.qualidade(g);
        g.setColor(fundo.get());
        g.fillOval(0, 0, tamanho, tamanho);
        int ic = Math.round(tamanho * 0.5f);
        Icones.icone(icone, ic, cor.get()).paintIcon(this, g, (tamanho - ic) / 2, (tamanho - ic) / 2);
        g.dispose();
    }
}
