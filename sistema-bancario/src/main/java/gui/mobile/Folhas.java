package gui.mobile;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Conteúdos prontos para a folha inferior: mensagem, confirmação e senha de transação com teclado. */
final class Folhas {
    static final int LARGURA = 342;

    private Folhas() { }

    static JPanel coluna() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    static JComponent mensagem(AppCelular a, String titulo, String texto, Tipo tipo, String botao, Runnable aoOk) {
        JPanel p = coluna();
        p.add(Tela.centrado(new Emblema(tipo.icone, tipo::fundo, tipo::cor, 60)));
        p.add(Tela.espaco(14));
        p.add(Tela.centrado(Rotulo.subtitulo(titulo)));
        p.add(Tela.espaco(8));
        if (texto != null && !texto.isEmpty()) {
            p.add(Tela.centrado(Rotulo.suave(Rotulo.html(texto, LARGURA - 20, true))));
        }
        p.add(Tela.espaco(22));
        p.add(Tela.esticar(BotaoApp.primario(botao, () -> { a.fecharFolha(); if (aoOk != null) aoOk.run(); })));
        return p;
    }

    static JComponent confirmar(AppCelular a, String titulo, String texto, String rotuloOk, boolean perigo, Runnable aoConfirmar) {
        JPanel p = coluna();
        Rotulo t = Rotulo.subtitulo(titulo);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(t);
        p.add(Tela.espaco(8));
        Rotulo d = Rotulo.suave(Rotulo.html(texto, LARGURA));
        d.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(d);
        p.add(Tela.espaco(22));
        BotaoApp ok = perigo ? BotaoApp.perigo(rotuloOk, () -> { a.fecharFolha(); aoConfirmar.run(); })
                : BotaoApp.primario(rotuloOk, () -> { a.fecharFolha(); aoConfirmar.run(); });
        p.add(Tela.esticar(ok));
        p.add(Tela.espaco(8));
        p.add(Tela.esticar(BotaoApp.fantasma("Cancelar", a::fecharFolha)));
        return p;
    }

    /** Pede a senha (4 a 8 dígitos) com teclado na tela. */
    static JComponent senha(AppCelular a, String titulo, String texto, String rotuloOk, Consumer<String> aoOk) {
        JPanel p = coluna();
        Rotulo t = Rotulo.subtitulo(titulo);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(t);
        if (texto != null && !texto.isEmpty()) {
            p.add(Tela.espaco(6));
            Rotulo d = Rotulo.suave(Rotulo.html(texto, LARGURA));
            d.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(d);
        }
        p.add(Tela.espaco(14));
        StringBuilder digitos = new StringBuilder();
        Pontos pontos = new Pontos();
        pontos.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(pontos);
        p.add(Tela.espaco(14));
        BotaoApp ok = BotaoApp.primario(rotuloOk, null);
        ok.setEnabled(false);
        Consumer<String> tecla = k -> {
            if (k.equals("<")) { if (digitos.length() > 0) digitos.setLength(digitos.length() - 1); }
            else if (digitos.length() < 8) digitos.append(k);
            pontos.quantidade(digitos.length());
            ok.setEnabled(digitos.length() >= 4);
        };
        Teclado teclado = new Teclado(tecla, 50);
        teclado.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(teclado);
        p.add(Tela.espaco(14));
        ok.addActionListener(e -> {
            if (digitos.length() < 4) return;
            String senha = digitos.toString();
            a.fecharFolha();
            aoOk.accept(senha);
        });
        p.add(Tela.esticar(ok));
        return p;
    }

    /** Bolinhas da senha digitada. */
    private static final class Pontos extends JComponent {
        private int n;

        void quantidade(int q) { n = q; repaint(); }

        @Override public Dimension getPreferredSize() { return new Dimension(LARGURA, 36); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 36); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tela.qualidade(g);
            int total = Math.max(6, n);
            int d = 16, gap = 14;
            int largura = total * d + (total - 1) * gap;
            int x = (getWidth() - largura) / 2;
            for (int i = 0; i < total; i++) {
                if (i < n) {
                    g.setColor(Cores.primaria());
                    g.fillOval(x + i * (d + gap), (getHeight() - d) / 2, d, d);
                } else {
                    g.setColor(Cores.alfa(Cores.textoSuave(), 110));
                    g.fillOval(x + i * (d + gap) + 3, (getHeight() - 10) / 2, 10, 10);
                }
            }
            g.dispose();
        }
    }

    /** Estado vazio de uma lista: ícone, título e explicação centralizados. */
    static JComponent vazio(gui.ds.Icones.Nome icone, String titulo, String texto) {
        JPanel p = coluna();
        p.add(Tela.centrado(new Emblema(icone, Cores::infoFundo, Cores::primaria, 68)));
        p.add(Tela.espaco(16));
        p.add(Tela.centrado(Rotulo.subtitulo(titulo)));
        p.add(Tela.espaco(6));
        p.add(Tela.centrado(Rotulo.suave(Rotulo.html(texto, 280, true))));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }
}
