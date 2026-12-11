package servico;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SessaoClienteTest {
    /** Relógio que anda só quando o teste manda. */
    private static class RelogioManual extends Clock {
        Instant agora = Instant.parse("2026-12-11T10:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
        void avancar(Duration d) { agora = agora.plus(d); }
    }

    private RelogioManual relogio;
    private SessaoCliente sessao;

    @BeforeEach
    void preparar() {
        relogio = new RelogioManual();
        sessao = new SessaoCliente(Duration.ofMinutes(5), Duration.ofSeconds(30), relogio);
    }

    @Test
    void comecaAtivaComTodoOTempo() {
        assertFalse(sessao.expirou());
        assertFalse(sessao.emAviso());
        assertEquals(Duration.ofMinutes(5), sessao.restante());
        assertEquals(Duration.ofMinutes(5), sessao.limite());
    }

    @Test
    void entraEmAvisoNosUltimos30Segundos() {
        relogio.avancar(Duration.ofSeconds(269));
        assertFalse(sessao.emAviso());
        relogio.avancar(Duration.ofSeconds(1));   // restam exatamente 30 s
        assertTrue(sessao.emAviso());
        assertFalse(sessao.expirou());
        assertEquals(Duration.ofSeconds(30), sessao.restante());
    }

    @Test
    void expiraAosCincoMinutosENuncaFicaNegativa() {
        relogio.avancar(Duration.ofMinutes(5));
        assertTrue(sessao.expirou());
        assertFalse(sessao.emAviso());
        relogio.avancar(Duration.ofHours(2));
        assertTrue(sessao.expirou());
        assertEquals(Duration.ZERO, sessao.restante());
    }

    @Test
    void atividadeReiniciaAContagem() {
        relogio.avancar(Duration.ofSeconds(280));
        assertTrue(sessao.emAviso());
        sessao.registrarAtividade();
        assertFalse(sessao.emAviso());
        assertEquals(Duration.ofMinutes(5), sessao.restante());
        relogio.avancar(Duration.ofSeconds(299));
        assertFalse(sessao.expirou());
    }

    @Test
    void mensagemUsaOsMinutosReais() {
        assertEquals("Sua sessão foi encerrada após 5 min sem uso. Entre de novo com o número da conta e o PIN.", sessao.mensagemExpirada());
        SessaoCliente curta = new SessaoCliente(Duration.ofMinutes(2), Duration.ofSeconds(10), relogio);
        assertTrue(curta.mensagemExpirada().contains("após 2 min"));
        assertTrue(new SessaoCliente(Duration.ofSeconds(45), Duration.ofSeconds(10), relogio).mensagemExpirada().contains("45 s"));
    }

    @Test
    void construtorPadraoUsaAConfiguracao() {
        SessaoCliente padrao = new SessaoCliente();
        assertEquals(Duration.ofMinutes(config.Configuracao.SESSAO_INATIVIDADE_MINUTOS), padrao.limite());
        assertFalse(padrao.expirou());
    }
}
