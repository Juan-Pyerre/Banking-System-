package servico;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.BancoException;
import domain.CartaoVirtual;
import domain.Conta;
import domain.DadosCartao;
import domain.StatusCartao;
import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import persistence.ConexaoJdbc;

class CartaoServiceTest {
    private Aplicacao app;
    private Conta conta;

    private static BigDecimal v(String s) { return new BigDecimal(s); }

    @BeforeEach
    void preparar() {
        app = new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
        conta = app.banco.criarClienteEConta("Ana Beatriz Costa", "CORRENTE", v("2000.00"), "1234", "987654");
    }

    private static String msg(Runnable r) {
        return assertThrows(BancoException.class, r::run).getMessage();
    }

    @Test
    void criaCartaoComPadroes() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "Compras online", null);
        assertEquals(StatusCartao.ATIVO, c.status());
        assertEquals(v("1000.00"), c.limiteMensal());
        assertEquals(v("0.00"), c.gastoNoMes());
        assertEquals(v("1000.00"), c.disponivelNoMes());
        assertEquals(YearMonth.now().plusYears(5), c.validade());
        assertEquals("•••• •••• •••• " + c.final4(), c.numeroMascarado());
        assertEquals(5, c.validadeFormatada().length());
        assertEquals(4, c.final4().length());
    }

    @Test
    void numeroTemPrefixoELuhnValido() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "Teste", v("200.00"));
        DadosCartao d = app.cartoes.revelarDados(c.id(), "987654");
        assertEquals(16, d.numeroCompleto().length());
        assertTrue(d.numeroCompleto().startsWith("5399"));
        assertTrue(CartaoService.luhnValido(d.numeroCompleto()));
        assertEquals(d.numeroCompleto().substring(0, 4) + " " + d.numeroCompleto().substring(4, 8) + " "
                + d.numeroCompleto().substring(8, 12) + " " + d.numeroCompleto().substring(12), d.numeroFormatado());
        assertTrue(d.cvv().matches("\\d{3}"));
        assertEquals(c.validadeFormatada(), d.validade());
        assertTrue(d.numeroCompleto().endsWith(c.final4()));
    }

    @Test
    void revelarDadosExigeSenhaDeTransacaoCorreta() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "Teste", null);
        String errada = msg(() -> app.cartoes.revelarDados(c.id(), "000000"));
        assertTrue(errada.contains("Senha de transação incorreta") && errada.contains(c.final4()), errada);
        assertTrue(msg(() -> app.cartoes.revelarDados(c.id(), null)).contains("Informe a senha"));
        assertTrue(msg(() -> app.cartoes.revelarDados(c.id(), "1234")).contains("incorreta")); // o PIN não vale
        assertDoesNotThrow(() -> app.cartoes.revelarDados(c.id(), "987654"));
    }

    @Test
    void poupancaNaoTemCartao() {
        Conta poupanca = app.banco.criarClienteEConta("Carlos Dias", "POUPANCA", v("100.00"), "1234", "987654");
        String erro = msg(() -> app.cartoes.criar(poupanca.getId(), "X", null));
        assertTrue(erro.contains("só existem para conta corrente") && erro.contains("poupança"), erro);
    }

    @Test
    void validaApelidoELimite() {
        assertTrue(msg(() -> app.cartoes.criar(conta.getId(), " ", null)).contains("apelido"));
        assertTrue(msg(() -> app.cartoes.criar(conta.getId(), "x".repeat(41), null)).contains("41"));
        assertTrue(msg(() -> app.cartoes.criar(conta.getId(), "A", v("49.99"))).contains("entre R$ 50,00 e R$ 10.000,00"));
        assertTrue(msg(() -> app.cartoes.criar(conta.getId(), "A", v("10000.01"))).contains("entre"));
        assertDoesNotThrow(() -> app.cartoes.criar(conta.getId(), "A", v("50.00")));
        assertDoesNotThrow(() -> app.cartoes.criar(conta.getId(), "B", v("10000.00")));
    }

    @Test
    void maximoDeCincoCartoesNaoCancelados() {
        for (int i = 0; i < 5; i++) app.cartoes.criar(conta.getId(), "C" + i, null);
        assertTrue(msg(() -> app.cartoes.criar(conta.getId(), "C6", null)).contains("5 cartões"));
        app.cartoes.cancelar(app.cartoes.cartoesDaConta(conta.getId()).get(0).id());
        assertDoesNotThrow(() -> app.cartoes.criar(conta.getId(), "C6", null));
        // cancelados ficam no fim da lista
        List<CartaoVirtual> lista = app.cartoes.cartoesDaConta(conta.getId());
        assertEquals(6, lista.size());
        assertEquals(StatusCartao.CANCELADO, lista.get(5).status());
    }

    @Test
    void bloquearDesbloquearCancelar() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", null);
        assertEquals(StatusCartao.BLOQUEADO, app.cartoes.bloquear(c.id()).status());
        assertTrue(msg(() -> app.cartoes.bloquear(c.id())).contains("já está bloqueado"));
        assertTrue(msg(() -> app.cartoes.comprar(c.id(), v("10.00"), "Loja")).contains("bloqueado"));
        assertEquals(StatusCartao.ATIVO, app.cartoes.desbloquear(c.id()).status());
        assertTrue(msg(() -> app.cartoes.desbloquear(c.id())).contains("já está ativo"));
        assertEquals(StatusCartao.CANCELADO, app.cartoes.cancelar(c.id()).status());
        assertTrue(msg(() -> app.cartoes.cancelar(c.id())).contains("já foi cancelado"));
        assertTrue(msg(() -> app.cartoes.desbloquear(c.id())).contains("cancelado definitivamente"));
        assertTrue(msg(() -> app.cartoes.bloquear(c.id())).contains("cancelado definitivamente"));
        assertTrue(msg(() -> app.cartoes.alterarLimite(c.id(), v("100.00"))).contains("cancelado"));
        assertTrue(msg(() -> app.cartoes.comprar(c.id(), v("10.00"), "Loja")).contains("cancelado"));
        assertTrue(msg(() -> app.cartoes.revelarDados(c.id(), "987654")).contains("cancelado"));
    }

    @Test
    void alterarLimite() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", null);
        assertEquals(v("2500.00"), app.cartoes.alterarLimite(c.id(), v("2500")).limiteMensal());
        assertTrue(msg(() -> app.cartoes.alterarLimite(c.id(), v("20"))).contains("entre"));
        assertTrue(msg(() -> app.cartoes.obter(9999)).contains("não existe"));
    }

    @Test
    void compraDebitaContaEAtualizaGastoDoCartao() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", v("500.00"));
        Transacao t = app.cartoes.comprar(c.id(), v("120.00"), "Mercado Central");
        assertEquals(TipoTransacao.COMPRA_CARTAO, t.tipo());
        assertEquals(v("1880.00"), conta.getSaldo());
        assertTrue(t.descricao().contains("Mercado Central") && t.descricao().contains("Cartão #" + c.id()));
        CartaoVirtual depois = app.cartoes.obter(c.id());
        assertEquals(v("120.00"), depois.gastoNoMes());
        assertEquals(v("380.00"), depois.disponivelNoMes());
    }

    @Test
    void limiteMensalEstouradoDaMensagemComNumeros() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", v("500.00"));
        app.cartoes.comprar(c.id(), v("300.00"), "Loja A");
        BancoException e = assertThrows(BancoException.LimiteExcedido.class, () -> app.cartoes.comprar(c.id(), v("250.00"), "Loja B"));
        assertTrue(e.getMessage().contains("R$ 500,00") && e.getMessage().contains("R$ 300,00")
                && e.getMessage().contains("R$ 200,00") && e.getMessage().contains("R$ 250,00"), e.getMessage());
        assertEquals(v("1700.00"), conta.getSaldo());
        assertDoesNotThrow(() -> app.cartoes.comprar(c.id(), v("200.00"), "Loja C"));
    }

    @Test
    void compraRespeitaSaldoEChequeEspecialENaoContaNoLimiteDeSaque() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", v("10000.00"));
        // 2000 de saldo + 500 de cheque especial; compra de 2.400 usa o limite e paga tarifa
        app.cartoes.comprar(c.id(), v("2400.00"), "Eletrônicos");
        assertTrue(conta.getSaldo().signum() < 0);
        assertThrows(BancoException.SaldoInsuficiente.class, () -> app.cartoes.comprar(c.id(), v("900.00"), "Outra loja"));
        assertEquals(v("2000.00"), conta.limiteDiarioRestante());
    }

    @Test
    void valorEEstabelecimentoInvalidos() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", null);
        assertTrue(msg(() -> app.cartoes.comprar(c.id(), v("0"), "Loja")).contains("maior que zero"));
        assertTrue(msg(() -> app.cartoes.comprar(c.id(), null, "Loja")).contains("valor da compra"));
        assertTrue(msg(() -> app.cartoes.comprar(c.id(), v("10"), " ")).contains("estabelecimento"));
    }

    @Test
    void estornoDaCompraDevolveOValorEAbateOGasto() {
        CartaoVirtual c = app.cartoes.criar(conta.getId(), "T", v("500.00"));
        Transacao t = app.cartoes.comprar(c.id(), v("100.00"), "Loja");
        assertEquals(v("1900.00"), conta.getSaldo());
        Transacao estorno = app.banco.estornar(t.protocolo());
        assertEquals(TipoTransacao.ESTORNO_CREDITO, estorno.tipo());
        assertEquals(v("2000.00"), conta.getSaldo());
        assertEquals(v("0.00"), app.cartoes.obter(c.id()).gastoNoMes());
    }

    @Test
    void cartaoSobreviveAUmaNovaAplicacaoSobreOMesmoBanco() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        Aplicacao a1 = new Aplicacao(new ConexaoJdbc(url), false, null);
        Conta c1 = a1.banco.criarClienteEConta("Ana Beatriz Costa", "CORRENTE", v("500.00"), "1234", "987654");
        CartaoVirtual cartao = a1.cartoes.criar(c1.getId(), "Persistente", null);
        a1.cartoes.comprar(cartao.id(), v("50.00"), "Padaria");
        Aplicacao a2 = new Aplicacao(new ConexaoJdbc(url), false, null);
        CartaoVirtual lido = a2.cartoes.obter(cartao.id());
        assertEquals("Persistente", lido.apelido());
        assertEquals(v("50.00"), lido.gastoNoMes());
    }
}
