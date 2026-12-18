package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import javax.swing.JComponent;

/** Ícone branco (de gui.ds) num círculo com o gradiente da marca. */
final class IconeMarca extends JComponent {
    enum Tipo { PESSOA, ESCUDO, CORRENTE, POUPANCA, SEGURANCA, FERRAMENTAS }

    private final Tipo tipo;
    private final int tamanho;

    IconeMarca(Tipo tipo, int tamanho) {
        this.tipo = tipo;
        this.tamanho = tamanho;
        setOpaque(false);
    }

    @Override public Dimension getPreferredSize() { return new Dimension(tamanho, tamanho); }

    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = Math.min(getWidth(), getHeight());
        g.setPaint(gui.ds.Tokens.gradienteMarca(0, 0, s, s));
        g.fill(new Ellipse2D.Double(0, 0, s - 1, s - 1));
        int lado = Math.round(s * 0.54f);
        gui.ds.Icones.Nome nome = switch (tipo) {
            case PESSOA -> gui.ds.Icones.Nome.PERFIL;
            case ESCUDO -> gui.ds.Icones.Nome.CADEADO;
            case CORRENTE -> gui.ds.Icones.Nome.CARTAO;
            case POUPANCA -> gui.ds.Icones.Nome.CARTEIRA;
            case SEGURANCA -> gui.ds.Icones.Nome.CADEADO;
            case FERRAMENTAS -> gui.ds.Icones.Nome.EXTRATO;
        };
        gui.ds.Icones.icone(nome, lado, Color.WHITE).paintIcon(this, g, (s - lado) / 2, (s - lado) / 2);
        g.dispose();
    }
}
