package gui;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.Conta;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.util.UUID;
import javax.swing.JComponent;
import javax.swing.JTabbedPane;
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

    private static JTabbedPane primeiraAba(Container c) {
        for (Component f : c.getComponents()) {
            if (f instanceof JTabbedPane t) return t;
            if (f instanceof Container k) {
                JTabbedPane r = primeiraAba(k);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static Aplicacao novaAplicacao() {
        return new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
    }

    @Test
    void todasAsTelasSaoMontadasNosDoisTemas() {
        System.setProperty("java.awt.headless", "true");
        Aplicacao app = novaAplicacao();
        Conta conta = app.banco.abrirConta(app.banco.criarCliente("Teste Silva").getId(), "CORRENTE", new BigDecimal("100.00"), "1234", "987654");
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

            PainelConta painel = new PainelConta(app, conta);
            assertEquals(6, primeiraAba(painel).getTabCount());
            painel.parar();
        }
        app.agendador.encerrar();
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
