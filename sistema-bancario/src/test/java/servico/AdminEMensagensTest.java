package servico;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import domain.BancoException;
import domain.Conta;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import persistence.ConexaoJdbc;

/** Senha do administrador e qualidade das mensagens (específicas, com números e próximo passo). */
class AdminEMensagensTest {
    private Aplicacao app;

    private static BigDecimal v(String valor) { return new BigDecimal(valor); }

    @BeforeEach
    void preparar() {
        app = new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
    }

    private Conta conta(String tipo, String saldo) {
        return app.banco.abrirConta(app.banco.criarCliente("Maria Souza").getId(), tipo, v(saldo), "1234", "987654");
    }

    // ------------------------------------------------------------------ administrador

    @Test
    void primeiroAcessoDefineASenhaQueFicaGravadaSoComoHash() {
        assertFalse(app.admin.temSenha());
        BancoException curta = assertThrows(BancoException.OperacaoInvalida.class, () -> app.admin.definirSenha("123", "123"));
        assertTrue(curta.getMessage().contains("6") && curta.getMessage().contains("3"), curta.getMessage()); // diz o mínimo e quanto digitou
        assertThrows(BancoException.OperacaoInvalida.class, () -> app.admin.definirSenha("segredo1", "segredo2"));

        app.admin.definirSenha("segredo1", "segredo1");
        assertTrue(app.admin.temSenha());
        assertFalse(app.config.ler("admin.hash").orElseThrow().contains("segredo1"));
        assertDoesNotThrow(() -> app.admin.autenticar("segredo1"));
        assertThrows(BancoException.OperacaoInvalida.class, () -> app.admin.definirSenha("outra123", "outra123")); // não sobrescreve
    }

    @Test
    void senhaErradaMostraTentativasRestantesEDepoisBloqueiaTemporariamente() {
        app.admin.definirSenha("segredo1", "segredo1");
        BancoException primeira = assertThrows(BancoException.Autenticacao.class, () -> app.admin.autenticar("errada"));
        assertTrue(primeira.getMessage().contains("Restam 4"), primeira.getMessage());
        for (int i = 0; i < 3; i++) assertThrows(BancoException.Autenticacao.class, () -> app.admin.autenticar("errada"));
        BancoException quinta = assertThrows(BancoException.Autenticacao.class, () -> app.admin.autenticar("errada"));
        assertTrue(quinta.getMessage().contains("bloqueado"), quinta.getMessage());
        // mesmo com a senha certa, durante o bloqueio o acesso é recusado e informa quanto falta
        BancoException durante = assertThrows(BancoException.Autenticacao.class, () -> app.admin.autenticar("segredo1"));
        assertTrue(durante.getMessage().contains(" s."), durante.getMessage());
    }

    @Test
    void trocarSenhaExigeASenhaAtual() {
        app.admin.definirSenha("segredo1", "segredo1");
        assertThrows(BancoException.Autenticacao.class, () -> app.admin.alterarSenha("errada", "novasenha", "novasenha"));
        app.admin.alterarSenha("segredo1", "novasenha", "novasenha");
        assertDoesNotThrow(() -> app.admin.autenticar("novasenha"));
    }

    // ------------------------------------------------------------------ mensagens específicas

    @Test
    void saldoInsuficienteExplicaSaldoLimiteQuantoFaltaEOMaximoPossivel() {
        Conta c = conta("CORRENTE", "100.00");
        String msg = assertThrows(BancoException.SaldoInsuficiente.class, () -> c.sacar(v("900.00"))).getMessage();
        assertTrue(msg.contains("R$ 100,00") && msg.contains("R$ 500,00"), msg);      // saldo e cheque especial
        assertTrue(msg.contains("Faltam"), msg);
        assertTrue(msg.contains("Reduza o valor para até R$ 590,19"), msg);           // máximo já descontando a tarifa
    }

    @Test
    void poupancaExplicaQueNaoTemChequeEspecial() {
        Conta p = conta("POUPANCA", "50.00");
        String msg = assertThrows(BancoException.SaldoInsuficiente.class, () -> p.sacar(v("80.00"))).getMessage();
        assertTrue(msg.contains("poupança não tem cheque especial") && msg.contains("Faltam R$ 30,00"), msg);
    }

    @Test
    void limiteDiarioDizQuantoJaFoiSacadoEQuantoAindaPode() {
        Conta c = conta("CORRENTE", "10000.00");
        c.sacar(v("1850.00"));
        String msg = assertThrows(BancoException.LimiteExcedido.class, () -> c.sacar(v("300.00"))).getMessage();
        assertTrue(msg.contains("R$ 1.850,00") && msg.contains("R$ 150,00") && msg.contains("transferência"), msg);
    }

    @Test
    void pinErradoAvisaQuantasTentativasRestamEAUltimaChance() {
        Conta c = conta("CORRENTE", "10.00");
        String primeira = assertThrows(BancoException.Autenticacao.class, () -> c.autenticar("0000")).getMessage();
        assertTrue(primeira.contains("2 tentativas"), primeira);
        String segunda = assertThrows(BancoException.Autenticacao.class, () -> c.autenticar("0000")).getMessage();
        assertTrue(segunda.contains("última tentativa"), segunda);
        String terceira = assertThrows(BancoException.Autenticacao.class, () -> c.autenticar("0000")).getMessage();
        assertTrue(terceira.contains("BLOQUEADA") && terceira.contains("administrador"), terceira);
    }

    @Test
    void duplicidadeDizOQueFoiDuplicadoEEmQuantoTempoPodeRepetir() {
        Conta c = conta("CORRENTE", "0.00");
        app.banco.depositar(c.getId(), v("77.00"));
        String msg = assertThrows(BancoException.Duplicidade.class, () -> app.banco.depositar(c.getId(), v("77.00"))).getMessage();
        assertTrue(msg.contains("depósito de R$ 77,00") && msg.contains("tente de novo em"), msg);
    }

    @Test
    void valorAltoSemSenhaEComSenhaErradaTemMensagensDiferentes() {
        Conta a = conta("CORRENTE", "20000.00");
        Conta b = conta("CORRENTE", "0.00");
        String sem = assertThrows(BancoException.Autenticacao.class, () -> app.banco.transferir(a.getId(), b.getId(), v("6000.00"), null)).getMessage();
        String errada = assertThrows(BancoException.Autenticacao.class, () -> app.banco.transferir(a.getId(), b.getId(), v("6000.00"), "000000")).getMessage();
        assertTrue(sem.contains("exigem a senha de transação") && sem.contains("R$ 6.000,00"), sem);
        assertTrue(errada.contains("incorreta") && errada.contains("nenhum valor foi movimentado"), errada);
    }

    @Test
    void encerrarContaComSaldoDizQuantoSobraEOQueFazer() {
        Conta c = conta("CORRENTE", "840.00");
        String msg = assertThrows(BancoException.OperacaoInvalida.class, c::encerrar).getMessage();
        assertTrue(msg.contains("R$ 840,00") && msg.contains("Saque ou transfira"), msg);
    }

    @Test
    void comprovanteDoSaqueMostraTarifaDoChequeEspecialENovoSaldo() {
        Conta c = conta("CORRENTE", "100.00");
        var saque = app.banco.sacar(c.getId(), v("300.00"), null);
        String msg = Mensagens.saque(app.banco, c, saque);
        assertTrue(msg.contains("Saque de R$ 300,00"), msg);
        assertTrue(msg.contains("cheque especial") && msg.contains("tarifa de R$ 4,00"), msg);   // 2% de R$ 200,00 usados
        assertTrue(msg.contains("Novo saldo: -R$ 204,00"), msg);                                  // 100 - 300 - 4 de tarifa
        assertTrue(msg.contains("ainda pode sacar R$ 1.700,00"), msg);
    }

    @Test
    void clienteNovoComNomeIncompletoNaoCriaCadastroOrfao() {
        assertThrows(BancoException.OperacaoInvalida.class, () -> app.banco.criarClienteEConta("Maria", "CORRENTE", v("0"), "1234", "987654"));
        assertThrows(BancoException.OperacaoInvalida.class, () -> app.banco.criarClienteEConta("Maria Souza", "CORRENTE", v("0"), "12", "987654"));
        assertEquals(0, app.clientes.listar().size(), "dados inválidos não podem deixar um cliente gravado");
        Conta ok = app.banco.criarClienteEConta("Maria Souza", "POUPANCA", v("10.00"), "1234", "987654");
        assertEquals(1, app.clientes.listar().size());
        assertTrue(Mensagens.contaCriada("Maria Souza", ok).contains("#" + ok.getId()));
    }
}
