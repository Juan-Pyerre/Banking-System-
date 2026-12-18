package gui;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.Conta;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.util.UUID;
import javax.swing.JComponent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import persistence.ConexaoJdbc;

/** Garante que todas as telas são montadas sem erro, nos dois temas (roda sem monitor, em modo headless). */
class TelasTest {

    @AfterEach
    void voltarAoTemaClaro() {
        Ui.definirTema(false);
        Ui.instalarTema();
    }

    private static Aplicacao novaAplicacao() {
        return new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
    }

    @Test
    void todasAsTelasSaoMontadasNosDoisTemas() {
        System.setProperty("java.awt.headless", "true");
        Conta[] contas = new Conta[2];
        Aplicacao app = GeradorPrevias.aplicacaoComDados(contas);
        Conta rica = contas[0];
        app.admin.definirSenha("segredo1", "segredo1");

        for (boolean escuro : new boolean[] {false, true}) {
            Ui.definirTema(escuro);
            Ui.instalarTema();

            assertNotNull(new TelaInicio(() -> { }, () -> { }));
            assertNotNull(new TelaUsuario(app, c -> { }, () -> { }));
            assertNotNull(new TelaAdminLogin(app, () -> { }, () -> { }));

            TelaAdmin admin = new TelaAdmin(app, "visao", s -> { });
            for (String[] secao : TelaAdmin.SECOES) {
                JComponent c = admin.criarSecao(secao[0]);
                assertNotNull(c, "seção " + secao[0] + " no tema " + (escuro ? "escuro" : "claro"));
            }

            for (String secao : new String[] {"inicio", "pix", "cartoes", "operacoes", "extrato", "agenda", "planejamento", "contas", "notificacoes"}) {
                PainelConta painel = new PainelConta(app, rica, null, secao);
                assertEquals(secao, painel.secaoSelecionada());
                painel.setSize(1100, 740);
                painel.doLayout();
                pintar(painel);
                painel.parar();
            }
            pintar(new PainelInicio(app, rica, s -> { }));
            pintar(new PainelPix(app, rica, () -> { }));
            pintar(new PainelCartoes(app, rica, () -> { }));
            String protocolo = app.dashboard.ultimasTransacoes(rica.getId(), 1).get(0).protocolo();
            DialogoComprovante d = DialogoComprovante.criar(null, app, app.comprovantes.gerar(protocolo));
            assertNotNull(d.getContentPane());
            d.dispose();
        }
        app.agendador.encerrar();
    }

    private static void pintar(JComponent c) {
        c.setSize(1000, 700);
        c.doLayout();
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(1000, 700, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        c.printAll(g);
        g.dispose();
    }

    @Test
    void sessaoExpiraPorInatividadeEAvisaAntes() {
        long[] agora = {0};
        java.time.Clock relogio = new java.time.Clock() {
            @Override public java.time.ZoneId getZone() { return java.time.ZoneOffset.UTC; }
            @Override public java.time.Clock withZone(java.time.ZoneId z) { return this; }
            @Override public java.time.Instant instant() { return java.time.Instant.ofEpochSecond(agora[0]); }
        };
        servico.SessaoCliente sessao = new servico.SessaoCliente(java.time.Duration.ofSeconds(300), java.time.Duration.ofSeconds(30), relogio);
        agora[0] = 280;
        assertTrue(sessao.emAviso());
        sessao.registrarAtividade();
        assertFalse(sessao.emAviso());
        agora[0] = 280 + 301;
        assertTrue(sessao.expirou());
        assertTrue(sessao.mensagemExpirada().contains("5 min"));
        MonitorInatividade m = new MonitorInatividade(new javax.swing.JPanel(), sessao, () -> { }, () -> { });
        m.iniciar();
        m.continuar();
        m.parar(); // sem vazar o listener global
        assertFalse(sessao.expirou());
    }

    @Test
    void temaEscolhidoFicaGravadoEVoltaNaProximaAbertura() {
        Aplicacao app = novaAplicacao();
        assertFalse(Ui.escuro());
        Temas.definir(app, true);
        assertTrue(Ui.escuro());
        assertEquals("escuro", app.config.ler("tema").orElseThrow());

        Ui.definirTema(false);                // simula "abrir o programa de novo"
        Temas.carregar(app);
        assertTrue(Ui.escuro(), "o tema escuro gravado deve voltar");
        Temas.alternar(app);
        assertEquals("claro", app.config.ler("tema").orElseThrow());
        app.agendador.encerrar();
    }

    @Test
    void paletaDoTemaEscuroTemFundoEscuroETextoClaro() {
        Ui.definirTema(true);
        assertTrue(Ui.FUNDO.getRed() < 60 && Ui.TEXTO.getRed() > 200);
        Ui.definirTema(false);
        assertTrue(Ui.FUNDO.getRed() > 200 && Ui.TEXTO.getRed() < 60);
    }
}
