package gui.ds;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;

/** Ícones vetoriais desenhados em código (grade de 24 px, traço de 1,75 px, pontas arredondadas). */
public final class Icones {
    private Icones() { }

    public enum Nome {
        INICIO, PIX, CARTAO, EXTRATO, TRANSFERIR, DEPOSITO, SAQUE, GRAFICO, PERFIL, CONFIG, SAIR,
        SOL, LUA, CELULAR, OLHO, OLHO_FECHADO, CADEADO, CADEADO_ABERTO, COPIAR, DOWNLOAD, MAIS,
        CHEVRON_DIREITA, CHEVRON_ESQUERDA, SINO, ALVO, CALENDARIO, BUSCA, CHECK, ALERTA, INFO,
        FECHAR, QRCODE, RECIBO, CARTEIRA, CHAVE, LIXEIRA, RELOGIO, COMPRA, ESTORNO
    }

    /** Ícone na cor do texto do tema atual (lida a cada pintura). */
    public static Icon icone(Nome nome, int tamanho) { return new Vetor(nome, tamanho, null); }

    public static Icon icone(Nome nome, int tamanho, Color cor) { return new Vetor(nome, tamanho, cor); }

    private record Vetor(Nome nome, int tamanho, Color cor) implements Icon {
        @Override public int getIconWidth() { return tamanho; }
        @Override public int getIconHeight() { return tamanho; }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = Desenho.g2(g0);
            g.translate(x, y);
            double s = tamanho / 24.0;
            g.scale(s, s);
            g.setColor(cor != null ? cor : (c != null && c.isEnabled() ? Tokens.texto() : Tokens.textoSuave()));
            g.setStroke(new BasicStroke(1.75f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            desenhar(g, nome);
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ primitivas (coordenadas 0..24)
    private static Path2D p() { return new Path2D.Double(); }

    private static Path2D poli(boolean fechar, double... xy) {
        Path2D p = p();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        if (fechar) p.closePath();
        return p;
    }

    private static void linha(Graphics2D g, double x1, double y1, double x2, double y2) { g.draw(new Line2D.Double(x1, y1, x2, y2)); }

    private static void circ(Graphics2D g, double cx, double cy, double r) { g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r)); }

    private static void disco(Graphics2D g, double cx, double cy, double r) { g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r)); }

    private static void ret(Graphics2D g, double x, double y, double w, double h, double r) {
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
    }

    private static void seta(Graphics2D g, double x1, double y1, double x2, double y2, double tam) {
        linha(g, x1, y1, x2, y2);
        double a = Math.atan2(y2 - y1, x2 - x1);
        double k = Math.toRadians(40);
        linha(g, x2, y2, x2 - tam * Math.cos(a - k), y2 - tam * Math.sin(a - k));
        linha(g, x2, y2, x2 - tam * Math.cos(a + k), y2 - tam * Math.sin(a + k));
    }

    private static void desenhar(Graphics2D g, Nome n) {
        switch (n) {
            case INICIO -> {
                g.draw(poli(false, 3.5, 11, 12, 3.8, 20.5, 11));
                Path2D casa = p();
                casa.moveTo(5.5, 9.6); casa.lineTo(5.5, 19.2); casa.quadTo(5.5, 20.2, 6.5, 20.2); casa.lineTo(17.5, 20.2);
                casa.quadTo(18.5, 20.2, 18.5, 19.2); casa.lineTo(18.5, 9.6);
                g.draw(casa);
                g.draw(poli(false, 10, 20.2, 10, 14.5, 14, 14.5, 14, 20.2));
            }
            case PIX -> {
                // losango com folgas nas pontas e setas cruzadas dentro (inspirado no Pix, sem copiar a marca)
                double[][] seg = {{12, 2.6, 21.4, 12}, {21.4, 12, 12, 21.4}, {12, 21.4, 2.6, 12}, {2.6, 12, 12, 2.6}};
                for (double[] q : seg) {
                    double dx = q[2] - q[0], dy = q[3] - q[1], len = Math.hypot(dx, dy), ux = dx / len, uy = dy / len;
                    linha(g, q[0] + ux * 2.2, q[1] + uy * 2.2, q[2] - ux * 2.2, q[3] - uy * 2.2);
                }
                seta(g, 7.6, 10.2, 16.4, 10.2, 2.6);
                seta(g, 16.4, 13.8, 7.6, 13.8, 2.6);
            }
            case CARTAO -> {
                ret(g, 2.8, 5.5, 18.4, 13, 3);
                linha(g, 2.8, 10, 21.2, 10);
                linha(g, 6.5, 14.8, 10.5, 14.8);
            }
            case EXTRATO -> {
                ret(g, 4.8, 3, 14.4, 18, 2.6);
                linha(g, 8.4, 8, 15.6, 8); linha(g, 8.4, 12, 15.6, 12); linha(g, 8.4, 16, 12.6, 16);
            }
            case TRANSFERIR -> {
                seta(g, 4, 8, 20, 8, 4.2);
                seta(g, 20, 16, 4, 16, 4.2);
            }
            case DEPOSITO -> {
                seta(g, 12, 3.5, 12, 15, 4.5);
                g.draw(poli(false, 4, 14.5, 4, 19.5, 20, 19.5, 20, 14.5));
            }
            case SAQUE -> {
                seta(g, 12, 15, 12, 3.5, 4.5);
                g.draw(poli(false, 4, 14.5, 4, 19.5, 20, 19.5, 20, 14.5));
            }
            case GRAFICO -> {
                g.draw(poli(false, 3.5, 3.8, 3.5, 20.5, 20.5, 20.5));
                ret(g, 7.2, 12, 3, 5.8, 1); ret(g, 12.2, 8, 3, 9.8, 1); ret(g, 17.2, 4.8, 3, 13, 1);
            }
            case PERFIL -> {
                circ(g, 12, 8, 4);
                Path2D corpo = p();
                corpo.moveTo(4.2, 20.5); corpo.curveTo(4.2, 15.4, 8, 14, 12, 14); corpo.curveTo(16, 14, 19.8, 15.4, 19.8, 20.5);
                g.draw(corpo);
            }
            case CONFIG -> {
                circ(g, 12, 12, 3.2);
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    linha(g, 12 + Math.cos(a) * 6.8, 12 + Math.sin(a) * 6.8, 12 + Math.cos(a) * 9, 12 + Math.sin(a) * 9);
                }
                circ(g, 12, 12, 6.8);
            }
            case SAIR -> {
                Path2D porta = p();
                porta.moveTo(10, 3.8); porta.lineTo(6, 3.8); porta.quadTo(4, 3.8, 4, 5.8); porta.lineTo(4, 18.2);
                porta.quadTo(4, 20.2, 6, 20.2); porta.lineTo(10, 20.2);
                g.draw(porta);
                seta(g, 9.5, 12, 20, 12, 4.2);
            }
            case SOL -> {
                circ(g, 12, 12, 4.2);
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    linha(g, 12 + Math.cos(a) * 7.2, 12 + Math.sin(a) * 7.2, 12 + Math.cos(a) * 9.4, 12 + Math.sin(a) * 9.4);
                }
            }
            case LUA -> {
                Path2D lua = p();
                lua.moveTo(19.8, 14.6);
                lua.curveTo(18.6, 15.1, 17.4, 15.4, 16.1, 15.4);
                lua.curveTo(11.9, 15.4, 8.6, 12.1, 8.6, 7.9);
                lua.curveTo(8.6, 6.6, 8.9, 5.4, 9.4, 4.2);
                lua.curveTo(5.9, 5.3, 3.4, 8.6, 3.4, 12.5);
                lua.curveTo(3.4, 17.3, 7.2, 21.1, 12, 21.1);
                lua.curveTo(15.5, 21.1, 18.6, 18.8, 19.8, 14.6);
                lua.closePath();
                g.draw(lua);
            }
            case CELULAR -> {
                ret(g, 6.5, 2.5, 11, 19, 3);
                linha(g, 10.2, 5.6, 13.8, 5.6);
                linha(g, 10.5, 18.6, 13.5, 18.6);
            }
            case OLHO -> { olho(g); disco(g, 12, 12, 1.6); circ(g, 12, 12, 3.2); }
            case OLHO_FECHADO -> { olho(g); linha(g, 4, 20, 20, 4); }
            case CADEADO -> {
                ret(g, 5, 10.5, 14, 10, 2.6);
                Path2D arco = p(); arco.moveTo(8, 10.5); arco.lineTo(8, 7.8); arco.curveTo(8, 2.9, 16, 2.9, 16, 7.8); arco.lineTo(16, 10.5);
                g.draw(arco);
                disco(g, 12, 15.5, 1.4);
            }
            case CADEADO_ABERTO -> {
                ret(g, 5, 10.5, 14, 10, 2.6);
                Path2D arco = p(); arco.moveTo(8, 10.5); arco.lineTo(8, 7.8); arco.curveTo(8, 2.9, 16, 2.9, 16, 6);
                g.draw(arco);
                disco(g, 12, 15.5, 1.4);
            }
            case COPIAR -> {
                ret(g, 8.5, 8.5, 12, 12, 2.6);
                Path2D t = p(); t.moveTo(15.5, 8.5); t.lineTo(15.5, 6.2); t.quadTo(15.5, 3.5, 12.8, 3.5); t.lineTo(6.2, 3.5);
                t.quadTo(3.5, 3.5, 3.5, 6.2); t.lineTo(3.5, 12.8); t.quadTo(3.5, 15.5, 6.2, 15.5); t.lineTo(8.5, 15.5);
                g.draw(t);
            }
            case DOWNLOAD -> {
                seta(g, 12, 3.5, 12, 15, 4.5);
                g.draw(poli(false, 4, 14.5, 4, 19.5, 20, 19.5, 20, 14.5));
            }
            case MAIS -> { linha(g, 12, 5, 12, 19); linha(g, 5, 12, 19, 12); }
            case CHEVRON_DIREITA -> g.draw(poli(false, 9, 5, 16, 12, 9, 19));
            case CHEVRON_ESQUERDA -> g.draw(poli(false, 15, 5, 8, 12, 15, 19));
            case SINO -> {
                Path2D sino = p();
                sino.moveTo(5.2, 17.6); sino.lineTo(18.8, 17.6);
                sino.curveTo(17.4, 16.4, 17, 15, 17, 11.5); sino.curveTo(17, 7.9, 14.8, 5.6, 12, 5.6);
                sino.curveTo(9.2, 5.6, 7, 7.9, 7, 11.5); sino.curveTo(7, 15, 6.6, 16.4, 5.2, 17.6); sino.closePath();
                g.draw(sino);
                linha(g, 12, 3.2, 12, 5.6);
                g.draw(new Arc2D.Double(9.4, 17, 5.2, 4.6, 180, 180, Arc2D.OPEN));
            }
            case ALVO -> { circ(g, 12, 12, 9); circ(g, 12, 12, 5.2); disco(g, 12, 12, 1.5); }
            case CALENDARIO -> {
                ret(g, 3.5, 5, 17, 15.5, 3);
                linha(g, 3.5, 10, 20.5, 10); linha(g, 8, 3, 8, 6.8); linha(g, 16, 3, 16, 6.8);
                disco(g, 8, 14, 0.9); disco(g, 12, 14, 0.9); disco(g, 16, 14, 0.9);
            }
            case BUSCA -> { circ(g, 10.5, 10.5, 6.5); linha(g, 15.4, 15.4, 20.5, 20.5); }
            case CHECK -> g.draw(poli(false, 4.5, 12.8, 9.7, 18, 19.5, 6.6));
            case ALERTA -> {
                Path2D tri = p();
                tri.moveTo(12, 3.8); tri.lineTo(21, 19.5); tri.lineTo(3, 19.5); tri.closePath();
                g.draw(tri);
                linha(g, 12, 9.8, 12, 14.4); disco(g, 12, 17, 1);
            }
            case INFO -> { circ(g, 12, 12, 9); linha(g, 12, 11, 12, 16.6); disco(g, 12, 7.8, 1.05); }
            case FECHAR -> { linha(g, 6, 6, 18, 18); linha(g, 18, 6, 6, 18); }
            case QRCODE -> {
                ret(g, 3.8, 3.8, 6.4, 6.4, 1.4); ret(g, 13.8, 3.8, 6.4, 6.4, 1.4); ret(g, 3.8, 13.8, 6.4, 6.4, 1.4);
                disco(g, 7, 7, 0.9); disco(g, 17, 7, 0.9); disco(g, 7, 17, 0.9);
                linha(g, 14, 14, 14, 14.1); linha(g, 17.5, 14, 20.2, 14); linha(g, 14, 17.5, 14, 20.2); linha(g, 17.5, 17.5, 20.2, 20.2);
            }
            case RECIBO -> {
                Path2D r = p();
                r.moveTo(5.5, 3.5); r.lineTo(18.5, 3.5); r.lineTo(18.5, 20.5); r.lineTo(16, 18.8); r.lineTo(14, 20.5);
                r.lineTo(12, 18.8); r.lineTo(10, 20.5); r.lineTo(8, 18.8); r.lineTo(5.5, 20.5); r.closePath();
                g.draw(r);
                linha(g, 8.6, 8, 15.4, 8); linha(g, 8.6, 11.6, 15.4, 11.6);
            }
            case CARTEIRA -> {
                ret(g, 3, 6.5, 18, 13.5, 3);
                Path2D t = p(); t.moveTo(6, 6.5); t.lineTo(16.5, 3.8); t.quadTo(17.6, 3.6, 17.8, 4.7); t.lineTo(17.8, 6.5);
                g.draw(t);
                g.draw(new RoundRectangle2D.Double(14.5, 11.3, 6.5, 4.4, 4, 4));
                disco(g, 16.8, 13.5, 0.8);
            }
            case CHAVE -> {
                circ(g, 7.6, 15.4, 4);
                linha(g, 10.5, 12.5, 20, 3.5);
                linha(g, 16.5, 7, 19, 9.5);
                linha(g, 13.8, 9.8, 15.6, 11.6);
            }
            case LIXEIRA -> {
                linha(g, 4, 6.5, 20, 6.5);
                g.draw(poli(false, 9.5, 6.5, 9.5, 4, 14.5, 4, 14.5, 6.5));
                Path2D c = p(); c.moveTo(6, 6.5); c.lineTo(7, 19); c.quadTo(7.1, 20.4, 8.5, 20.4); c.lineTo(15.5, 20.4);
                c.quadTo(16.9, 20.4, 17, 19); c.lineTo(18, 6.5);
                g.draw(c);
                linha(g, 10.3, 10.5, 10.3, 16); linha(g, 13.7, 10.5, 13.7, 16);
            }
            case RELOGIO -> { circ(g, 12, 12, 9); g.draw(poli(false, 12, 6.8, 12, 12, 15.6, 14.2)); }
            case COMPRA -> {
                Path2D sacola = p();
                sacola.moveTo(5.2, 8); sacola.lineTo(18.8, 8); sacola.lineTo(19.8, 19.2); sacola.quadTo(19.9, 20.5, 18.6, 20.5);
                sacola.lineTo(5.4, 20.5); sacola.quadTo(4.1, 20.5, 4.2, 19.2); sacola.closePath();
                g.draw(sacola);
                Path2D alca = p(); alca.moveTo(8.5, 10.5); alca.lineTo(8.5, 7); alca.curveTo(8.5, 2.6, 15.5, 2.6, 15.5, 7); alca.lineTo(15.5, 10.5);
                g.draw(alca);
            }
            case ESTORNO -> {
                Path2D arco = p();
                arco.moveTo(20, 12); arco.curveTo(20, 7.6, 16.4, 4.5, 12, 4.5); arco.curveTo(8.3, 4.5, 5.5, 6.7, 4.4, 9.8);
                g.draw(arco);
                Path2D arco2 = p();
                arco2.moveTo(4, 12); arco2.curveTo(4, 16.4, 7.6, 19.5, 12, 19.5); arco2.curveTo(15.7, 19.5, 18.5, 17.3, 19.6, 14.2);
                g.draw(arco2);
                g.draw(poli(false, 3.6, 4.6, 4.4, 9.8, 9.6, 9));
            }
        }
    }

    private static void olho(Graphics2D g) {
        Path2D o = p();
        o.moveTo(2.5, 12); o.curveTo(5, 6.6, 8.5, 5.4, 12, 5.4); o.curveTo(15.5, 5.4, 19, 6.6, 21.5, 12);
        o.curveTo(19, 17.4, 15.5, 18.6, 12, 18.6); o.curveTo(8.5, 18.6, 5, 17.4, 2.5, 12); o.closePath();
        g.draw(o);
    }
}
