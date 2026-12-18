package gui.ds;

import domain.TipoTransacao;
import domain.Transacao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Monta uma "vitrine" com todos os componentes e grava PNGs nos dois temas (build/design/previas). */
public class Vitrine {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        File pasta = new File(args.length > 0 ? args[0] : "build/design/previas");
        pasta.mkdirs();
        for (boolean escuro : new boolean[] {false, true}) {
            Tema.definir(escuro);
            String sufixo = escuro ? "escuro" : "claro";
            ImageIO.write(renderizar(montar(), 1040), "png", new File(pasta, "vitrine-" + sufixo + ".png"));
            ImageIO.write(renderizar(iconesPainel(), 760), "png", new File(pasta, "icones-" + sufixo + ".png"));
        }
        System.out.println("Prévias em " + pasta.getAbsolutePath());
    }

    static void layout(Component c) {
        if (c instanceof Container ct) {
            ct.doLayout();
            for (Component f : ct.getComponents()) layout(f);
        }
    }

    public static BufferedImage renderizar(JComponent c, int largura) {
        c.setSize(largura, 10);
        layout(c);
        int altura = c.getPreferredSize().height;
        c.setSize(largura, altura);
        layout(c);
        layout(c);
        BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        c.printAll(g);
        g.dispose();
        return img;
    }

    static JPanel fundo() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(java.awt.Graphics g) {
                g.setColor(Tokens.fundo());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setOpaque(true);
        return p;
    }

    static JPanel linha(Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        p.setOpaque(false);
        for (Component c : cs) p.add(c);
        return p;
    }

    public static JComponent iconesPainel() {
        JPanel p = fundo();
        p.setLayout(new GridLayout(0, 10, 4, 4));
        p.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        for (Icones.Nome n : Icones.Nome.values()) {
            JPanel c = new JPanel(new BorderLayout(0, 4));
            c.setOpaque(false);
            JLabel i = new JLabel(Icones.icone(n, 32), JLabel.CENTER);
            c.add(i, BorderLayout.CENTER);
            JLabel t = Textos.legenda(n.name().toLowerCase());
            t.setFont(Tokens.fonte(java.awt.Font.PLAIN, 9));
            t.setHorizontalAlignment(JLabel.CENTER);
            c.add(t, BorderLayout.SOUTH);
            c.setPreferredSize(new Dimension(70, 70));
            p.add(c);
        }
        return p;
    }

    public static JComponent montar() {
        JPanel p = fundo();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));

        for (JLabel l : new JLabel[] {Textos.display("Display 32"), Textos.titulo("Título 22 — JY Bank"), Textos.subtitulo("Subtítulo 17"),
                Textos.corpo("Corpo 14 — texto normal da aplicação"), Textos.suave("Texto suave 14"), Textos.legenda("Legenda 12")}) {
            l.setAlignmentX(0f);
            p.add(l);
        }
        p.add(linha(Textos.valor(new BigDecimal("1234.56")), Textos.valor(new BigDecimal("-89.90")), Textos.valor(BigDecimal.ZERO)));

        Botao desab = Botao.primario("Desabilitado", () -> { });
        desab.setEnabled(false);
        Botao desabSec = Botao.secundario("Desabilitado", () -> { });
        desabSec.setEnabled(false);
        p.add(linha(Botao.primario("Primário", () -> { }), Botao.secundario("Secundário", () -> { }),
                Botao.fantasma("Fantasma", () -> { }), Botao.perigo("Perigo", () -> { }),
                new Botao("Sucesso").estilo(Botao.Estilo.SUCESSO), desab, desabSec));
        p.add(linha(Botao.primario("Com ícone", () -> { }).comIcone(Icones.Nome.PIX).tamanho(Botao.Tamanho.GRANDE),
                Botao.secundario("Pequeno", () -> { }).tamanho(Botao.Tamanho.PEQUENO),
                Botao.icone(Icones.Nome.SINO, "Avisos", () -> { }), Botao.icone(Icones.Nome.CONFIG, "Config", () -> { }),
                Botao.primario("Copiar", () -> { }).comIcone(Icones.Nome.COPIAR).tamanho(Botao.Tamanho.PEQUENO)));

        p.add(linha(new AcaoRapida(Icones.Nome.PIX, "Pix", () -> { }), new AcaoRapida(Icones.Nome.TRANSFERIR, "Transferir", () -> { }),
                new AcaoRapida(Icones.Nome.CARTAO, "Cartões", () -> { }), new AcaoRapida(Icones.Nome.RECIBO, "Comprovante", () -> { }),
                new Avatar("Maria Souza", 48), new Avatar("Juan", 36),
                new Alternador(true, b -> { }), new Alternador(false, b -> { })));

        CampoTexto c1 = new CampoTexto("Número da conta", Icones.Nome.PERFIL);
        CampoTexto c2 = new CampoTexto("Digitando", Icones.Nome.BUSCA);
        c2.texto("Maria Souza");
        CampoSenha c3 = new CampoSenha("PIN de 4 dígitos");
        CampoValor c4 = new CampoValor();
        c4.valor(new BigDecimal("1250.5"));
        CampoTexto c5 = new CampoTexto("Chave Pix", Icones.Nome.CHAVE).erro("Chave inválida. Confira o CPF.");
        c5.texto("123");
        JPanel campos = new JPanel(new GridLayout(1, 3, 12, 0));
        campos.setOpaque(false);
        JPanel col1 = new JPanel(new GridLayout(0, 1, 0, 10)); col1.setOpaque(false); col1.add(c1); col1.add(c2);
        JPanel col2 = new JPanel(new GridLayout(0, 1, 0, 10)); col2.setOpaque(false); col2.add(c3); col2.add(c4);
        JPanel col3 = new JPanel(new GridLayout(0, 1, 0, 10)); col3.setOpaque(false); col3.add(c5); col3.add(new CampoValor());
        campos.add(col1); campos.add(col2); campos.add(col3);
        p.add(campos);
        p.add(javax.swing.Box.createVerticalStrut(8));

        p.add(linha(new Chip("Ativa", Chip.Tipo.SUCESSO), new Chip("Bloqueada", Chip.Tipo.ERRO), new Chip("Pendente", Chip.Tipo.AVISO),
                new Chip("Info", Chip.Tipo.INFO), new Chip("Marca", Chip.Tipo.MARCA), new Chip("Neutro", Chip.Tipo.NEUTRO),
                Chip.filtro("Todos", true, b -> { }), Chip.filtro("Pix", false, b -> { }), Chip.filtro("Saques", false, b -> { })));

        BarraProgresso bp = new BarraProgresso();
        bp.valor(0.62);
        BarraProgresso bp2 = new BarraProgresso();
        bp2.valor(0.9);
        bp2.cor(Tokens.erro());
        JPanel barras = new JPanel(new GridLayout(2, 1, 0, 8));
        barras.setOpaque(false);
        barras.add(bp);
        barras.add(bp2);
        barras.setPreferredSize(new Dimension(300, 30));
        p.add(linha(barras));

        // cartões e lista
        JPanel listaPanel = new JPanel();
        listaPanel.setOpaque(false);
        listaPanel.setLayout(new BoxLayout(listaPanel, BoxLayout.Y_AXIS));
        listaPanel.add(ItemLista.transacao(Transacao.nova(1, TipoTransacao.DEPOSITO, new BigDecimal("500.00"), null, null, "Salário")));
        listaPanel.add(ItemLista.transacao(Transacao.nova(1, TipoTransacao.SAQUE, new BigDecimal("80.00"), null, null, null)));
        listaPanel.add(ItemLista.transacao(Transacao.nova(1, TipoTransacao.TRANSFERENCIA_ENVIADA, new BigDecimal("120.00"), 2, null, "Aluguel")));
        listaPanel.add(ItemLista.transacao(Transacao.nova(1, TipoTransacao.ESTORNO_CREDITO, new BigDecimal("15.90"), null, null, null)));

        Cartao saldo = new Cartao("Saldo disponível").destaque(true).elevacao(2);
        JLabel valor = Textos.display("R$ 12.480,35");
        valor.setForeground(Color.WHITE);
        saldo.comConteudo(valor);
        Cartao ultimas = new Cartao("Últimas transações", Botao.fantasma("Ver tudo", () -> { }).tamanho(Botao.Tamanho.PEQUENO)).comConteudo(listaPanel);
        Cartao vazio = new Cartao().comConteudo(new EstadoVazio(Icones.Nome.EXTRATO, "Nenhuma transação", "Quando você movimentar a conta, tudo aparece aqui.",
                Botao.primario("Fazer um Pix", () -> { })));
        JPanel col = new JPanel(new GridLayout(0, 1, 0, 6));
        col.setOpaque(false);
        col.add(saldo);
        col.add(vazio);
        JPanel duas = new JPanel(new GridLayout(1, 2, 8, 0));
        duas.setOpaque(false);
        duas.add(col);
        duas.add(ultimas);
        p.add(duas);

        CartaoVisual cv = new CartaoVisual("Compras online", "•••• •••• •••• 4821", "12/31", "Juan Pierre");
        CartaoVisual cv2 = new CartaoVisual("Viagem", "•••• •••• •••• 1034", "03/30", "Juan Pierre");
        cv2.bloqueado(true);
        CartaoVisual cv3 = new CartaoVisual("Antigo", "•••• •••• •••• 9911", "01/29", "Juan Pierre");
        cv3.cancelado(true);
        p.add(linha(cv, cv2, cv3));

        // gráficos
        GraficoRosca rosca = new GraficoRosca();
        Color[] cat = Tokens.categorias();
        rosca.dados(List.of(new GraficoRosca.Fatia("Pix enviado", 820, cat[0]), new GraficoRosca.Fatia("Compras no cartão", 540, cat[1]),
                new GraficoRosca.Fatia("Saques", 300, cat[2]), new GraficoRosca.Fatia("Tarifas", 45, cat[3])));
        rosca.textoCentral("Gastos do mês", "R$ 1.705");
        rosca.setPreferredSize(new Dimension(190, 190));
        JPanel roscaBox = new JPanel(new BorderLayout(12, 0));
        roscaBox.setOpaque(false);
        roscaBox.add(rosca, BorderLayout.WEST);
        roscaBox.add(rosca.legenda(), BorderLayout.CENTER);
        Cartao cRosca = new Cartao("Gastos por categoria").comConteudo(roscaBox);

        GraficoBarras barrasG = new GraficoBarras();
        barrasG.dados(List.of(new GraficoBarras.Barra("Entradas", 4200, Tokens.sucesso()), new GraficoBarras.Barra("Saídas", 1705, Tokens.erro()),
                new GraficoBarras.Barra("Saldo", 2495, null)));
        Cartao cBarras = new Cartao("Entradas x saídas").comConteudo(barrasG);

        GraficoLinha linhaG = new GraficoLinha();
        java.util.ArrayList<GraficoLinha.Ponto> pts = new java.util.ArrayList<>();
        double v = 3000;
        for (int i = 0; i < 30; i++) { v += Math.sin(i / 3.0) * 400 + (i % 5 - 2) * 120; pts.add(new GraficoLinha.Ponto(String.format("%02d/11", i + 1), v)); }
        linhaG.pontos(pts);
        Cartao cLinha = new Cartao("Evolução do saldo (30 dias)").comConteudo(linhaG);

        GraficoBarras horiz = new GraficoBarras();
        horiz.horizontal(true);
        horiz.dados(List.of(new GraficoBarras.Barra("Pix enviado", 820, cat[0]), new GraficoBarras.Barra("Cartão", 540, cat[1]),
                new GraficoBarras.Barra("Saques", 300, cat[2])));
        Cartao cHoriz = new Cartao("Barras horizontais").comConteudo(horiz);

        JPanel g1 = new JPanel(new GridLayout(1, 2, 8, 0));
        g1.setOpaque(false);
        g1.add(cRosca);
        g1.add(cBarras);
        JPanel g2 = new JPanel(new GridLayout(1, 2, 8, 0));
        g2.setOpaque(false);
        g2.add(cLinha);
        g2.add(cHoriz);
        p.add(g1);
        p.add(g2);
        return p;
    }
}
