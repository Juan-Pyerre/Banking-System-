package gui.ds;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import util.Dinheiro;

/** Gráfico de rosca (pizza com furo) com texto no centro e legenda pronta. */
public class GraficoRosca extends JComponent {
    public record Fatia(String rotulo, double valor, Color cor) { }

    private List<Fatia> fatias = List.of();
    private String tituloCentral = "", valorCentral = "";
    private final EntradaAnimada anim = new EntradaAnimada(this);
    private Legenda legenda;

    public GraficoRosca() { setOpaque(false); }

    public void dados(List<Fatia> f) {
        fatias = f == null ? List.of() : List.copyOf(f);
        anim.iniciar();
        if (legenda != null) legenda.montar();
        repaint();
    }

    public void textoCentral(String titulo, String valor) {
        tituloCentral = titulo == null ? "" : titulo;
        valorCentral = valor == null ? "" : valor;
        repaint();
    }

    private double total() { return fatias.stream().mapToDouble(Fatia::valor).filter(v -> v > 0).sum(); }

    @Override public Dimension getPreferredSize() { return new Dimension(200, 200); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Desenho.g2(g0);
        int d = Math.min(getWidth(), getHeight()) - 8;
        if (d < 20) { g.dispose(); return; }
        double x = (getWidth() - d) / 2.0, y = (getHeight() - d) / 2.0;
        float espessura = Math.max(14f, d * 0.17f);
        double inset = espessura / 2;
        double tot = total();
        if (tot <= 0) {
            g.setColor(Tokens.trilho());
            g.setStroke(new BasicStroke(espessura));
            g.draw(new Arc2D.Double(x + inset, y + inset, d - espessura, d - espessura, 0, 360, Arc2D.OPEN));
        } else {
            double inicio = 90;
            double lacuna = fatias.stream().filter(f -> f.valor() > 0).count() > 1 ? 2.5 : 0;
            double prog = anim.valor();
            for (Fatia f : fatias) {
                if (f.valor() <= 0) continue;
                double ang = -360.0 * f.valor() / tot * prog;
                g.setColor(f.cor());
                g.setStroke(new BasicStroke(espessura, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                double extensao = ang + (ang < -lacuna * 2 ? lacuna : 0);
                g.draw(new Arc2D.Double(x + inset, y + inset, d - espessura, d - espessura, inicio, extensao, Arc2D.OPEN));
                inicio += ang;
            }
        }
        if (!valorCentral.isEmpty() || !tituloCentral.isEmpty()) {
            g.setFont(Tokens.fonte(Font.BOLD, Math.max(12f, d * 0.11f)));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Tokens.texto());
            int cy = getHeight() / 2;
            int livre = (int) (d - 2 * espessura - 8);
            while (fm.stringWidth(valorCentral) > livre && g.getFont().getSize2D() > 9) {
                g.setFont(g.getFont().deriveFont(g.getFont().getSize2D() - 1f));
                fm = g.getFontMetrics();
            }
            String v = Desenho.cortar(valorCentral, fm, livre);
            g.drawString(v, (getWidth() - fm.stringWidth(v)) / 2f, cy + (tituloCentral.isEmpty() ? fm.getAscent() / 2f - 2 : fm.getAscent() / 2f + 6));
            if (!tituloCentral.isEmpty()) {
                g.setFont(Tokens.fonte(Font.PLAIN, Math.max(10f, d * 0.065f)));
                fm = g.getFontMetrics();
                g.setColor(Tokens.textoSuave());
                String t = Desenho.cortar(tituloCentral, fm, (int) (d - 2 * espessura - 8));
                g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2f, cy - fm.getDescent() - 6);
            }
        }
        g.dispose();
    }

    /** Legenda pronta: bolinha de cor, rótulo, valor e percentual. Atualiza sozinha quando os dados mudam. */
    public JComponent legenda() {
        if (legenda == null) legenda = new Legenda();
        legenda.montar();
        return legenda;
    }

    private final class Legenda extends JPanel {
        Legenda() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        void montar() {
            removeAll();
            double tot = total();
            List<Fatia> lista = new ArrayList<>(fatias);
            for (Fatia f : lista) {
                JPanel linha = new JPanel(new java.awt.BorderLayout(10, 0));
                linha.setOpaque(false);
                linha.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 0, 4, 0));
                JComponent ponto = new JComponent() {
                    @Override public Dimension getPreferredSize() { return new Dimension(12, 12); }
                    @Override protected void paintComponent(Graphics g0) {
                        Graphics2D g = Desenho.g2(g0);
                        g.setColor(f.cor());
                        g.fill(Desenho.rr(0, 0, 12, 12, 4));
                        g.dispose();
                    }
                };
                JPanel ptWrap = new JPanel(new java.awt.GridBagLayout());
                ptWrap.setOpaque(false);
                ptWrap.add(ponto);
                JLabel nome = Textos.corpo(f.rotulo());
                int pct = tot > 0 ? (int) Math.round(f.valor() / tot * 100) : 0;
                JLabel dir = Textos.suave(Dinheiro.formatar(java.math.BigDecimal.valueOf(f.valor())) + "  ·  " + pct + "%");
                // nome em cima e valor embaixo: continua legível em cartões estreitos
                dir.setFont(Tokens.fonte(Tokens.Tipo.LEGENDA));
                JPanel textos = new JPanel(new java.awt.GridLayout(2, 1));
                textos.setOpaque(false);
                textos.add(nome);
                textos.add(dir);
                linha.add(ptWrap, java.awt.BorderLayout.WEST);
                linha.add(textos, java.awt.BorderLayout.CENTER);
                linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, linha.getPreferredSize().height));
                add(linha);
            }
            if (lista.isEmpty()) add(Textos.suave("Sem dados no período."));
            add(Box.createVerticalGlue());
            revalidate();
            repaint();
        }
    }
}
