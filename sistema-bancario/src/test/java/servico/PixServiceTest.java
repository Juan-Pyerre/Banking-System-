package servico;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.BancoException;
import domain.ChavePix;
import domain.Conta;
import domain.DestinoPix;
import domain.ResultadoPix;
import domain.TipoChavePix;
import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import persistence.ConexaoJdbc;

class PixServiceTest {
    private Aplicacao app;
    private Conta maria;   // Maria Souza Lima
    private Conta joao;

    private static BigDecimal v(String s) { return new BigDecimal(s); }

    @BeforeEach
    void preparar() {
        app = new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
        maria = app.banco.criarClienteEConta("Maria Souza Lima", "CORRENTE", v("1000.00"), "1234", "987654");
        joao = app.banco.criarClienteEConta("João Pedro Alves", "CORRENTE", v("1000.00"), "1234", "987654");
    }

    private static String msg(Runnable r) {
        return assertThrows(BancoException.OperacaoInvalida.class, r::run).getMessage();
    }

    @Test
    void cadastraChavesDeTodosOsTipos() {
        ChavePix cpf = app.pix.cadastrarChave(maria.getId(), TipoChavePix.CPF, "529.982.247-25");
        assertEquals("52998224725", cpf.valor());
        assertEquals("529.982.247-25", cpf.valorFormatado());
        ChavePix email = app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, " Maria@Exemplo.com ");
        assertEquals("maria@exemplo.com", email.valor());
        ChavePix cel = app.pix.cadastrarChave(maria.getId(), TipoChavePix.CELULAR, "(11) 98765-4321");
        assertEquals("+5511987654321", cel.valor());
        assertEquals("(11) 98765-4321", cel.valorFormatado());
        ChavePix aleatoria = app.pix.cadastrarChave(maria.getId(), TipoChavePix.ALEATORIA, null);
        assertDoesNotThrow(() -> UUID.fromString(aleatoria.valor()));
        assertEquals(4, app.pix.chavesDaConta(maria.getId()).size());
        assertEquals(TipoChavePix.CPF, app.pix.chavesDaConta(maria.getId()).get(0).tipo());
    }

    @Test
    void rejeitaChavesInvalidasComMensagemEspecifica() {
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.CPF, "123.456.789-00")).contains("dígitos verificadores"));
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.CPF, "1234")).contains("11 dígitos"));
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, "sem-arroba")).contains("@"));
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, "a@b")).contains("domínio"));
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.CELULAR, "1198765")).contains("Celular inválido"));
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.CELULAR, "(11) 38765-4321")).contains("começa com 9"));
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, "")).contains("Informe"));
    }

    @Test
    void chaveDuplicadaNaMesmaContaOuEmOutra() {
        app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, "m@x.com");
        assertTrue(msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, "M@X.com")).contains("já está cadastrada nesta conta"));
        assertTrue(msg(() -> app.pix.cadastrarChave(joao.getId(), TipoChavePix.EMAIL, "m@x.com")).contains("outra conta"));
    }

    @Test
    void limiteDeCincoChaves() {
        for (int i = 0; i < 5; i++) app.pix.cadastrarChave(maria.getId(), TipoChavePix.ALEATORIA, null);
        String erro = msg(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.ALEATORIA, null));
        assertTrue(erro.contains("5 chaves"), erro);
        // remover libera espaço
        String primeira = app.pix.chavesDaConta(maria.getId()).get(0).valor();
        app.pix.removerChave(maria.getId(), primeira);
        assertEquals(4, app.pix.chavesDaConta(maria.getId()).size());
        assertDoesNotThrow(() -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.ALEATORIA, null));
    }

    @Test
    void removerAceitaValorFormatadoEExigeSerDaConta() {
        app.pix.cadastrarChave(maria.getId(), TipoChavePix.CPF, "52998224725");
        assertTrue(msg(() -> app.pix.removerChave(joao.getId(), "529.982.247-25")).contains("não tem a chave"));
        app.pix.removerChave(maria.getId(), "529.982.247-25");
        assertTrue(app.pix.chavesDaConta(maria.getId()).isEmpty());
    }

    @Test
    void soContaAtivaCadastraChave() {
        app.banco.bloquear(maria.getId());
        assertThrows(BancoException.ContaIndisponivel.class, () -> app.pix.cadastrarChave(maria.getId(), TipoChavePix.ALEATORIA, null));
    }

    @Test
    void consultaMostraNomeMascaradoComOuSemMascara() {
        app.pix.cadastrarChave(maria.getId(), TipoChavePix.CPF, "52998224725");
        app.pix.cadastrarChave(maria.getId(), TipoChavePix.CELULAR, "11987654321");
        DestinoPix d1 = app.pix.consultarChave("529.982.247-25");
        assertEquals("Maria L. ••••", d1.nomeMascarado());
        assertEquals("Conta corrente", d1.tipoConta());
        assertEquals(maria.getId(), d1.contaId());
        assertEquals(d1.chave(), app.pix.consultarChave("52998224725").chave());
        assertEquals(TipoChavePix.CELULAR, app.pix.consultarChave("(11) 98765-4321").chave().tipo());
        assertTrue(msg(() -> app.pix.consultarChave("naoexiste@x.com")).contains("Não encontrei"));
        assertTrue(msg(() -> app.pix.consultarChave("  ")).contains("Informe a chave"));
    }

    @Test
    void enviaPixLigandoAsDuasPernas() {
        app.pix.cadastrarChave(joao.getId(), TipoChavePix.EMAIL, "joao@x.com");
        ResultadoPix r = app.pix.enviar(maria.getId(), "JOAO@x.com", v("150.00"), null, "Almoço");
        assertEquals(TipoTransacao.PIX_ENVIADO, r.enviada().tipo());
        assertEquals(joao.getId(), r.enviada().contaRelacionadaId());
        assertEquals(v("850.00"), maria.getSaldo());
        assertEquals(v("1150.00"), joao.getSaldo());
        Transacao recebida = app.banco.buscarTransacao(r.enviada().protocoloRelacionado()).orElseThrow();
        assertEquals(TipoTransacao.PIX_RECEBIDO, recebida.tipo());
        assertEquals(r.enviada().protocolo(), recebida.protocoloRelacionado());
        assertTrue(r.mensagem().contains("R$ 150,00") && r.mensagem().contains("João A. ••••"), r.mensagem());
        assertTrue(recebida.descricao().contains("Maria L. ••••") && recebida.descricao().contains("Almoço"));
    }

    @Test
    void pixParaAPropriaContaEhRecusado() {
        app.pix.cadastrarChave(maria.getId(), TipoChavePix.EMAIL, "m@x.com");
        String erro = msg(() -> app.pix.enviar(maria.getId(), "m@x.com", v("10.00"), null, null));
        assertTrue(erro.contains("própria conta"), erro);
        assertEquals(v("1000.00"), maria.getSaldo());
    }

    @Test
    void mensagemLongaESaldoInsuficiente() {
        app.pix.cadastrarChave(joao.getId(), TipoChavePix.EMAIL, "joao@x.com");
        String longa = "x".repeat(141);
        assertTrue(msg(() -> app.pix.enviar(maria.getId(), "joao@x.com", v("10.00"), null, longa)).contains("141"));
        assertThrows(BancoException.SaldoInsuficiente.class, () -> app.pix.enviar(maria.getId(), "joao@x.com", v("4000.00"), "987654", null));
        assertTrue(msg(() -> app.pix.enviar(maria.getId(), "joao@x.com", null, null, null)).contains("valor do Pix"));
    }

    @Test
    void valorAltoExigeSenhaDeTransacao() {
        app.banco.depositar(maria.getId(), v("9000.00"));
        app.pix.cadastrarChave(joao.getId(), TipoChavePix.EMAIL, "joao@x.com");
        assertTrue(app.banco.exigeSenhaReforcada(v("5000.00")));
        assertThrows(BancoException.Autenticacao.class, () -> app.pix.enviar(maria.getId(), "joao@x.com", v("5000.00"), null, null));
        assertThrows(BancoException.Autenticacao.class, () -> app.pix.enviar(maria.getId(), "joao@x.com", v("5000.00"), "000000", null));
        assertEquals(v("10000.00"), maria.getSaldo());
        assertDoesNotThrow(() -> app.pix.enviar(maria.getId(), "joao@x.com", v("5000.00"), "987654", null));
        assertEquals(v("5000.00"), maria.getSaldo());
    }

    @Test
    void pixIdenticoSeguidoEhBarradoPelaDuplicidade() {
        app.pix.cadastrarChave(joao.getId(), TipoChavePix.EMAIL, "joao@x.com");
        app.pix.enviar(maria.getId(), "joao@x.com", v("20.00"), null, null);
        assertThrows(BancoException.Duplicidade.class, () -> app.pix.enviar(maria.getId(), "joao@x.com", v("20.00"), null, null));
    }

    @Test
    void estornoDePixSeComportaComoTransferencia() {
        app.pix.cadastrarChave(joao.getId(), TipoChavePix.EMAIL, "joao@x.com");
        ResultadoPix r = app.pix.enviar(maria.getId(), "joao@x.com", v("200.00"), null, null);
        // estornar pela perna "recebida" também funciona
        Transacao estorno = app.banco.estornar(r.enviada().protocoloRelacionado());
        assertEquals(TipoTransacao.ESTORNO_CREDITO, estorno.tipo());
        assertEquals(v("1000.00"), maria.getSaldo());
        assertEquals(v("1000.00"), joao.getSaldo());
        String erro = msg(() -> app.banco.estornar(r.enviada().protocolo()));
        assertTrue(erro.contains("já foi estornad"), erro);
    }

    @Test
    void pixEnviadoContaComoGastoParaPlanejamento() {
        assertTrue(TipoTransacao.PIX_ENVIADO.ehGasto());
        assertTrue(TipoTransacao.COMPRA_CARTAO.ehGasto());
        assertFalse(TipoTransacao.PIX_RECEBIDO.ehGasto());
        assertTrue(TipoTransacao.PIX_RECEBIDO.ehCredito());
    }
}
