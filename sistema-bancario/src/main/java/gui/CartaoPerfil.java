package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Cartão grande e clicável (escolha de perfil, escolha entre criar/entrar): ícone, título, explicação e botão. */
class CartaoPerfil extends JPanel {
    private boolean sobre;

    CartaoPerfil(IconeMarca.Tipo icone, String titulo, String descricao, String textoBotao, Runnable acao) {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 26, 24));
        setPreferredSize(new Dimension(330, 320));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel topo = new JPanel(new BorderLayout(0, 12));
        topo.setOpaque(false);
        JPanel linhaIcone = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        linhaIcone.setOpaque(false);
        linhaIcone.add(new IconeMarca(icone, 64));
        JLabel t = new JLabel(titulo);
        t.setFont(Ui.fonte(Font.BOLD, 22));
        t.setForeground(Ui.TEXTO);
        topo.add(linhaIcone, BorderLayout.NORTH);
        topo.add(t, BorderLayout.CENTER);

        JLabel d = new JLabel("<html><div style='width:222px'>" + descricao + "</div></html>");
        d.setFont(Ui.fonte(Font.PLAIN, 14));
        d.setForeground(Ui.TEXTO_SUAVE);
        d.setVerticalAlignment(javax.swing.SwingConstants.TOP);

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.add(Ui.botao(textoBotao, acao), BorderLayout.CENTER);

        add(topo, BorderLayout.NORTH);
        add(d, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }

            @Override public void mouseExited(MouseEvent e) {
                java.awt.Point p = javax.swing.SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), CartaoPerfil.this);
                if (!CartaoPerfil.this.contains(p)) { sobre = false; repaint(); }
            }

            @Override public void mouseClicked(MouseEvent e) { if (e.getComponent() == CartaoPerfil.this) acao.run(); }
        };
        addMouseListener(mouse);
        for (java.awt.Component c : new java.awt.Component[] {topo, d}) c.addMouseListener(mouse);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (!sobre) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Ui.ACENTO);
        g.setStroke(new java.awt.BasicStroke(2f));
        g.draw(new java.awt.geom.RoundRectangle2D.Double(7, 7, getWidth() - 14, getHeight() - 16, 30, 30));
        g.dispose();
    }
}
