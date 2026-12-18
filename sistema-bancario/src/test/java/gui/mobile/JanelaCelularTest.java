package gui.mobile;

import static gui.mobile.Apoio.*;
import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.Conta;
import gui.ds.Alternador;
import gui.ds.Tema;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import javax.swing.JLayer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import servico.SessaoCliente;

/** Monta o app celular com e sem conta, nos dois temas, e usa as telas (precisa de um ambiente gráfico). */
class JanelaCelularTest {
    private JanelaCelular janela;

    @AfterEach
    void limpar() {
        naTela(() -> {
            if (janela != null) janela.descartar();
            janela = null;
            JanelaCelular.fechar();
            JanelaCelular.escalaForcada = 0;
            Tema.definir(false);
        });
    }

    private Tela topo() {
        Navegador n = achar(janela, Navegador.class).stream().filter(Component::isVisible).findFirst().orElseThrow();
        return n.topo();
    }

    private static void pintar(Component c) {
        layout(c);
        BufferedImage img = new BufferedImage(Corpo.LARGURA, Corpo.ALTURA, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        c.paint(g);
        g.dispose();
    }

    private static boolean temTexto(Component raiz, String trecho) {
        return achar(raiz, javax.swing.JLabel.class).stream().anyMatch(l -> l.getText() != null && l.getText().contains(trecho))
                || achar(raiz, BotaoApp.class).stream().anyMatch(b -> b.getText().contains(trecho));
    }

    private static void tocar(Component raiz, String rotulo) {
        BotaoApp b = achar(raiz, BotaoApp.class).stream().filter(x -> x.getText().equals(rotulo)).findFirst()
                .orElseThrow(() -> new AssertionError("Sem botão \"" + rotulo + "\""));
        b.doClick(0);
    }

    @Test
    void semContaMostraAcessoNosDoisTemas() {
        Aplicacao app = novaAplicacao();
        for (boolean escuro : new boolean[] {false, true}) {
            naTela(() -> {
                Tema.definir(escuro);
                janela = JanelaCelular.criar(app, 1.0);
                janela.celular().irParaAcesso(null);
                assertInstanceOf(TelaAcesso.class, topo());
                assertFalse(janela.celular().logado());
                assertFalse(achar(janela, BarraAbas.class).get(0).isVisible(), "sem conta não há abas");
                pintar(janela.getContentPane());
                janela.descartar();
                janela = null;
            });
        }
    }

    @Test
    void comContaNavegaPelasCincoAbasNosDoisTemas() {
        Aplicacao app = novaAplicacao();
        Conta conta = cenarioCompleto(app);
        for (boolean escuro : new boolean[] {false, true}) {
            naTela(() -> {
                Tema.definir(escuro);
                janela = JanelaCelular.criar(app, 1.0);
                janela.celular().entrar(conta);
                assertTrue(achar(janela, BarraAbas.class).get(0).isVisible());
            });
            Class<?>[] telas = {TelaInicio.class, TelaPix.class, TelaCartoes.class, TelaExtrato.class, TelaPerfil.class};
            String[] esperado = {"Últimas transações", "Consultar chave", "Limite do mês", "Hoje", "Sair da conta"};
            for (Aba a : Aba.values()) {
                naTela(() -> janela.celular().abrirAba(a));
                esperar("conteúdo da aba " + a, () -> temTexto(topo(), esperado[a.ordinal()]));
                naTela(() -> {
                    assertInstanceOf(telas[a.ordinal()], topo());
                    pintar(janela.getContentPane());
                });
            }
            naTela(() -> {
                janela.descartar();
                janela = null;
            });
        }
    }

    @Test
    void acessoComPinErradoExplicaEComPinCertoEntra() {
        Aplicacao app = novaAplicacao();
        Conta conta = conta(app, "Ana Souza", "CORRENTE", "100.00");
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().irParaAcesso(null);
            var campos = achar(topo(), CampoApp.class);
            campos.get(0).texto(String.valueOf(conta.getId()));
            campos.get(1).texto("0000");
            tocar(topo(), "Entrar");
        });
        esperar("mensagem de PIN incorreto", () -> temTexto(topo(), "PIN incorreto"));
        naTela(() -> {
            achar(topo(), CampoApp.class).get(1).texto(PIN);
            tocar(topo(), "Entrar");
        });
        esperar("entrar no app", () -> janela.celular().logado() && topo() instanceof TelaInicio);
    }

    @Test
    void depositoPeloAppVaiParaOComprovanteEValeNoBanco() {
        Aplicacao app = novaAplicacao();
        Conta conta = conta(app, "Ana Souza", "CORRENTE", "100.00");
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().entrar(conta);
            janela.celular().empilhar(new TelaDepositar(janela.celular()));
            assertFalse(achar(janela, BarraAbas.class).get(0).isVisible(), "telas de passo escondem as abas");
            TelaValor t = (TelaValor) topo();
            for (char d : "2550".toCharArray()) t.tecla(String.valueOf(d));
            assertEquals(new BigDecimal("25.50"), t.valorAtual());
            tocar(t, "Continuar");
            tocar(janela.celular(), "Depositar");
        });
        esperar("comprovante", () -> topo() instanceof TelaComprovante && temTexto(topo(), "Exportar PDF"));
        assertEquals(0, new BigDecimal("125.50").compareTo(conta.getSaldo()));
        naTela(() -> {
            pintar(janela.getContentPane());
            janela.celular().voltar();
            assertInstanceOf(TelaInicio.class, topo(), "voltar do comprovante não retorna ao passo do valor");
        });
    }

    @Test
    void pixAcimaDoLimiteDeValorPedeSenhaDeTransacao() {
        Aplicacao app = novaAplicacao();
        Conta origem = conta(app, "Ana Souza", "CORRENTE", "9000.00");
        Conta destino = conta(app, "Bruno Lima", "CORRENTE", "0.00");
        app.pix.cadastrarChave(destino.getId(), domain.TipoChavePix.EMAIL, "bruno@exemplo.com");
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().entrar(origem);
            janela.celular().abrirAba(Aba.PIX);
            achar(topo(), CampoApp.class).get(0).texto("bruno@exemplo.com");
            tocar(topo(), "Consultar chave");
        });
        esperar("passo do valor", () -> topo() instanceof TelaValor);
        naTela(() -> {
            TelaValor t = (TelaValor) topo();
            for (char d : "600000".toCharArray()) t.tecla(String.valueOf(d));
            tocar(t, "Continuar");
            tocar(janela.celular(), "Enviar Pix");
            assertTrue(temTexto(janela.celular(), "Senha de transação"));
        });
        assertEquals(0, new BigDecimal("9000.00").compareTo(origem.getSaldo()), "nada sai antes da senha");
    }

    @Test
    void sessaoAvisaAntesEExpiraVoltandoAoAcesso() {
        Aplicacao app = novaAplicacao();
        Conta conta = conta(app, "Ana Souza", "CORRENTE", "100.00");
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().sessao().fabrica = () -> new SessaoCliente(Duration.ofSeconds(3), Duration.ofSeconds(2), Clock.systemUTC());
            janela.celular().entrar(conta);
        });
        esperar("aviso de sessão", () -> temTexto(janela.celular(), "Continuar conectado"));
        esperar("sessão expirada", () -> !janela.celular().logado() && temTexto(topo(), "Sua sessão foi encerrada"));
        naTela(() -> {
            assertFalse(janela.celular().folhaAberta() && temTexto(janela.celular(), "Continuar conectado"));
            janela.celular().concluirComComprovante("qualquer");
            assertInstanceOf(TelaAcesso.class, topo(), "resposta atrasada não reabre telas");
        });
    }

    @Test
    void trocarOTemaPeloPerfilRepintaAsTelasAbertas() {
        Aplicacao app = novaAplicacao();
        Conta conta = cenarioCompleto(app);
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().entrar(conta);
            janela.celular().abrirAba(Aba.PERFIL);
            assertFalse(Tema.escuro());
            achar(topo(), Alternador.class).get(0).getMouseListeners()[0].mouseClicked(
                    new MouseEvent(topo(), MouseEvent.MOUSE_CLICKED, 0, 0, 1, 1, 1, false));
            assertTrue(Tema.escuro());
            janela.celular().abrirAba(Aba.INICIO);
        });
        esperar("início no tema escuro", () -> temTexto(topo(), "Últimas transações"));
        naTela(() -> pintar(janela.getContentPane()));
    }

    @Test
    void abrirReaproveitaAJanelaEFecharEncerra() {
        Aplicacao app = novaAplicacao();
        Conta conta = conta(app, "Ana Souza", "POUPANCA", "10.00");
        naTela(() -> {
            JanelaCelular a = JanelaCelular.abrir(app, null);
            assertTrue(JanelaCelular.aberta());
            assertFalse(a.celular().logado());
            JanelaCelular b = JanelaCelular.abrir(app, conta);
            assertSame(a, b, "uma janela por vez");
            assertTrue(b.celular().logado());
            b.celular().abrirAba(Aba.CARTOES);
            assertTrue(temTexto(b, "Cartões"));
            JanelaCelular.fechar();
            assertFalse(JanelaCelular.aberta());
        });
    }

    @Test
    void emTelaBaixaAJanelaEncolheEOsToquesContinuamValendo() {
        Aplicacao app = novaAplicacao();
        Conta conta = conta(app, "Ana Souza", "CORRENTE", "100.00");
        naTela(() -> {
            janela = JanelaCelular.criar(app, 0.7);
            janela.celular().entrar(conta);
            layout(janela.getContentPane());
            assertEquals((int) Math.round(Corpo.ALTURA * 0.7), janela.getHeight());
            JLayer<?> camada = (JLayer<?>) janela.getContentPane();
            BarraAbas abas = achar(janela, BarraAbas.class).get(0);
            // toca na aba "Extrato" (4ª de 5), convertendo para as coordenadas reduzidas
            java.awt.Point p = SwingUtilities.convertPoint(abas, abas.getWidth() * 7 / 10, 20, camada.getView());
            JPanel vidro = camada.getGlassPane();
            int x = (int) Math.round(p.x * 0.7), y = (int) Math.round(p.y * 0.7);
            vidro.dispatchEvent(new MouseEvent(vidro, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, x, y, 1, false, MouseEvent.BUTTON1));
            vidro.dispatchEvent(new MouseEvent(vidro, MouseEvent.MOUSE_RELEASED, 0, 0, x, y, x, y, 1, false, MouseEvent.BUTTON1));
            assertEquals(Aba.EXTRATO, janela.celular().abaAtual());

            // o desenho reduzido ocupa a janela inteira: a barra de abas aparece perto da base
            BufferedImage img = new BufferedImage(camada.getWidth(), camada.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            camada.paint(g);
            g.dispose();
            int xDireita = (int) ((Corpo.MARGEM_X + Corpo.BORDA + 300) * 0.7);
            int yBase = (int) ((Corpo.MARGEM_TOPO + Corpo.BORDA + 820) * 0.7);
            assertEquals(255, img.getRGB(xDireita, yBase) >>> 24, "conteúdo cortado na janela reduzida");
        });
    }
}
