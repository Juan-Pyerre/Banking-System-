package servico;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.CartaoVirtual;
import domain.Conta;
import domain.TipoChavePix;
import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import persistence.ConexaoJdbc;

class DashboardServiceTest {
    private Aplicacao app;
    private Conta conta;
    private Conta outra;

    private static BigDecimal v(String s) { return new BigDecimal(s); }

    @BeforeEach
    void preparar() {
        app = new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
        conta = app.banco.criarClienteEConta("Ana Beatriz Costa", "CORRENTE", v("1000.00"), "1234", "987654");
        outra = app.banco.criarClienteEConta("Bruno Lima", "CORRENTE", v("0.00"), "1234", "987654");
        app.pix.cadastrarChave(outra.getId(), TipoChavePix.EMAIL, "bruno@x.com");
    }

    private void movimentar() {
        app.banco.sacar(conta.getId(), v("100.00"), null);
        app.pix.enviar(conta.getId(), "bruno@x.com", v("300.00"), null, null);
        app.banco.transferir(conta.getId(), outra.getId(), v("50.00"), null);
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", null);
        app.cartoes.comprar(c.id(), v("80.00"), "Loja");
        app.cartoes.comprar(c.id(), v("20.00"), "Cafeteria");
    }

    @Test
    void gastosPorCategoriaOrdenadosEIgnorandoZeros() {
        movimentar();
        List<GastoCategoria> g = app.dashboard.gastosPorCategoria(conta.getId(), YearMonth.now());
        assertEquals(4, g.size());
        assertEquals(TipoTransacao.PIX_ENVIADO, g.get(0).categoria());
        assertEquals(v("300.00"), g.get(0).total());
        assertEquals(TipoTransacao.SAQUE, g.get(1).categoria());
        assertEquals(TipoTransacao.COMPRA_CARTAO, g.get(2).categoria());   // empata com o saque em R$ 100,00
        assertEquals(v("100.00"), g.get(2).total());
        assertEquals(2, g.get(2).quantidade());
        assertEquals(TipoTransacao.TRANSFERENCIA_ENVIADA, g.get(3).categoria());
        assertTrue(app.dashboard.gastosPorCategoria(conta.getId(), YearMonth.now().minusMonths(1)).isEmpty());
        // quem só recebeu não tem gastos
        assertTrue(app.dashboard.gastosPorCategoria(outra.getId(), YearMonth.now()).isEmpty());
    }

    @Test
    void estornoNaoEhGastoMasEntraNoResumo() {
        Transacao saque = app.banco.sacar(conta.getId(), v("100.00"), null);
        app.banco.estornar(saque.protocolo());
        assertEquals(v("100.00"), app.dashboard.gastosPorCategoria(conta.getId(), YearMonth.now()).get(0).total());
        ResumoMes r = app.dashboard.resumoDoMes(conta.getId(), YearMonth.now());
        assertEquals(v("1100.00"), r.entradas());   // saldo inicial + estorno
        assertEquals(v("100.00"), r.saidas());
        assertEquals(v("1000.00"), r.resultado());
        assertEquals(3, r.operacoes());
    }

    @Test
    void resumoDoMes() {
        movimentar();
        ResumoMes r = app.dashboard.resumoDoMes(conta.getId(), YearMonth.now());
        assertEquals(v("1000.00"), r.entradas());
        assertEquals(v("550.00"), r.saidas());
        assertEquals(v("450.00"), r.resultado());
        assertEquals(YearMonth.now(), r.mes());
        ResumoMes vazio = app.dashboard.resumoDoMes(conta.getId(), YearMonth.now().minusMonths(2));
        assertEquals(0, vazio.operacoes());
        assertEquals(0, vazio.resultado().signum());
    }

    @Test
    void evolucaoDoSaldoTemUmPontoPorDiaTerminandoNoSaldoAtual() {
        movimentar();
        List<SaldoDoDia> pontos = app.dashboard.evolucaoSaldo(conta.getId(), 30);
        assertEquals(30, pontos.size());
        assertEquals(LocalDate.now(), pontos.get(29).dia());
        assertEquals(LocalDate.now().minusDays(29), pontos.get(0).dia());
        assertEquals(conta.getSaldo(), pontos.get(29).saldo());
        assertEquals(0, pontos.get(0).saldo().signum());       // antes de abrir a conta
        assertEquals(1, app.dashboard.evolucaoSaldo(conta.getId(), 1).size());
    }

    @Test
    void ultimasTransacoesMaisRecentePrimeiro() {
        movimentar();
        List<Transacao> ult = app.dashboard.ultimasTransacoes(conta.getId(), 3);
        assertEquals(3, ult.size());
        assertEquals(TipoTransacao.COMPRA_CARTAO, ult.get(0).tipo());
        assertEquals(v("20.00"), ult.get(0).valor());
        assertEquals(v("80.00"), ult.get(1).valor());
        assertEquals(6, app.dashboard.ultimasTransacoes(conta.getId(), 100).size());   // depósito inicial + 5 operações
        assertTrue(app.dashboard.ultimasTransacoes(conta.getId(), 0).isEmpty());
    }
}
