package gui;

import app.Aplicacao;
import domain.Conta;
import domain.TipoChavePix;
import gui.ds.Tema;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import persistence.ConexaoJdbc;

/**
 * Grava PNGs das telas do desktop nos dois temas em {@code build/front/previas/}.
 * Rodar com: scripts\testar.ps1 -Saida build\front -Abrir -Classe gui.GeradorPrevias
 */
public final class GeradorPrevias {
    private GeradorPrevias() { }

    static Aplicacao aplicacaoComDados(Conta[] contas) {
        Aplicacao app = new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
        Conta a = app.banco.abrirConta(app.banco.criarCliente("Maria Souza").getId(), "CORRENTE", new BigDecimal("2500.00"), "1234", "987654");
        Conta b = app.banco.abrirConta(app.banco.criarCliente("João Pereira").getId(), "CORRENTE", new BigDecimal("300.00"), "4321", "456789");
        app.pix.cadastrarChave(a.getId(), TipoChavePix.EMAIL, "maria@exemplo.com");
        app.pix.cadastrarChave(a.getId(), TipoChavePix.ALEATORIA, null);
        app.pix.cadastrarChave(b.getId(), TipoChavePix.EMAIL, "joao@exemplo.com");
        var cartao = app.cartoes.criar(a.getId(), "Compras online", new BigDecimal("1500.00"));
        app.cartoes.criar(a.getId(), "Streaming", new BigDecimal("200.00"));
        app.banco.depositar(a.getId(), new BigDecimal("450.00"));
        app.banco.sacar(a.getId(), new BigDecimal("120.00"), null);
        app.banco.transferir(a.getId(), b.getId(), new BigDecimal("200.00"), null);
        app.pix.enviar(a.getId(), "joao@exemplo.com", new BigDecimal("85.50"), null, "Almoço de ontem");
        app.pix.enviar(b.getId(), "maria@exemplo.com", new BigDecimal("40.00"), null, null);
        app.cartoes.comprar(cartao.id(), new BigDecimal("329.90"), "Livraria Central");
        app.cartoes.comprar(cartao.id(), new BigDecimal("59.90"), "Streaming Plus");
        if (contas != null) {
            contas[0] = a;
            contas[1] = b;
        }
        return app;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("file.encoding", "UTF-8");
        Path pasta = Path.of("build", "front", "previas");
        Files.createDirectories(pasta);
        Conta[] contas = new Conta[2];
        Aplicacao app = aplicacaoComDados(contas);
        Conta conta = contas[0];
        app.admin.definirSenha("segredo1", "segredo1");
        app.notificador.adicionar(n -> { });
        SwingUtilities.invokeAndWait(() -> Temas.carregar(app));

        for (boolean escuro : new boolean[] {false, true}) {
            String sufixo = escuro ? "escuro" : "claro";
            SwingUtilities.invokeAndWait(() -> Tema.definir(escuro));
            SwingUtilities.invokeAndWait(() -> {
                JanelaPrincipal j = new JanelaPrincipal(app);
                j.setLocation(-3000, 0);
                j.setSize(1240, 820);
                j.setVisible(true);
                j.validate();
                gravar(pasta, "janela_principal_" + sufixo, j.getContentPane(), j.getContentPane().getWidth(), j.getContentPane().getHeight());
                Janelas.remover(j);
                j.dispose();
            });
            capturar(pasta, "inicio_" + sufixo, () -> new TelaInicio(() -> { }, () -> { }), 1200, 720);
            capturar(pasta, "cliente_intro_" + sufixo, () -> new TelaUsuario(app, c -> { }, () -> { }), 1200, 760);
            capturar(pasta, "cliente_acesso_expirado_" + sufixo,
                    () -> new TelaUsuario(app, c -> { }, () -> { }, "Sua sessão foi encerrada após 5 min sem uso. Entre de novo com o número da conta e o PIN."), 1200, 520);
            capturar(pasta, "admin_acesso_" + sufixo, () -> new TelaAdminLogin(app, () -> { }, () -> { }), 1200, 600);
            for (String secao : new String[] {"visao", "contas", "alertas", "simulacao", "config"}) {
                capturar(pasta, "admin_" + secao + "_" + sufixo, () -> new TelaAdmin(app, secao, s -> { }), 1200, 720);
            }
            for (String secao : new String[] {"inicio", "pix", "cartoes", "operacoes", "extrato", "agenda", "planejamento", "contas", "notificacoes"}) {
                capturar(pasta, "conta_" + secao + "_" + sufixo, () -> new PainelConta(app, conta, null, secao), 1200, 760);
            }
            capturar(pasta, "inicio_completo_" + sufixo, () -> new PainelConta(app, conta, null, "inicio"), 1240, 1500);
            // janela estreita (mínimo suportado)
            capturar(pasta, "conta_inicio_estreita_" + sufixo, () -> new PainelConta(app, conta, null, "inicio"), 1040, 700);
            capturar(pasta, "admin_simulacao_estreita_" + sufixo, () -> new TelaAdmin(app, "simulacao", s -> { }), 1040, 700);
            String protocolo = app.dashboard.ultimasTransacoes(conta.getId(), 1).get(0).protocolo();
            SwingUtilities.invokeAndWait(() -> {
                DialogoComprovante d = DialogoComprovante.criar(null, app, app.comprovantes.gerar(protocolo));
                gravar(pasta, "comprovante_" + sufixo, d.getContentPane(), d.getContentPane().getWidth(), d.getContentPane().getHeight());
                d.dispose();
            });
        }
        SwingUtilities.invokeAndWait(() -> Tema.definir(false));
        System.out.println("Prévias gravadas em " + pasta.toAbsolutePath());
        app.agendador.encerrar();
        System.exit(0);
    }

    private static void capturar(Path pasta, String nome, java.util.function.Supplier<JComponent> tela, int largura, int altura) throws Exception {
        JComponent[] ref = new JComponent[1];
        JFrame[] janela = new JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            JComponent c = tela.get();
            Ui.estilizar(c);
            ref[0] = c;
            JPanel raiz = new JPanel(new BorderLayout());
            raiz.setBackground(Tokens.fundo());
            raiz.add(c, BorderLayout.CENTER);
            JFrame f = new JFrame(nome);
            f.setContentPane(raiz);
            f.setUndecorated(true);
            f.setSize(new Dimension(largura, altura));
            f.setLocation(-3000, 0);
            f.setVisible(true);
            janela[0] = f;
        });
        Thread.sleep(1300); // dados carregados em segundo plano e animações curtas
        SwingUtilities.invokeAndWait(() -> {
            gravar(pasta, nome, janela[0].getContentPane(), largura, altura);
            if (ref[0] instanceof PainelConta p) p.parar();
            janela[0].dispose();
        });
    }

    private static void gravar(Path pasta, String nome, java.awt.Container c, int largura, int altura) {
        try {
            c.setSize(largura, altura);
            c.doLayout();
            BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g);
            g.dispose();
            ImageIO.write(img, "png", pasta.resolve(nome + ".png").toFile());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
