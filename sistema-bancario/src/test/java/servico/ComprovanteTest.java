package servico;

import static org.junit.jupiter.api.Assertions.*;

import app.Aplicacao;
import arquivo.ExportadorComprovante;
import domain.BancoException;
import domain.CartaoVirtual;
import domain.Comprovante;
import domain.Conta;
import domain.ResultadoPix;
import domain.TipoChavePix;
import domain.Transacao;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import persistence.ConexaoJdbc;

class ComprovanteTest {
    private Aplicacao app;
    private Conta ana;
    private Conta bruno;

    private static BigDecimal v(String s) { return new BigDecimal(s); }

    @BeforeEach
    void preparar() {
        app = new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
        ana = app.banco.criarClienteEConta("Ana Beatriz Costa", "CORRENTE", v("1000.00"), "1234", "987654");
        bruno = app.banco.criarClienteEConta("Bruno Lima", "CORRENTE", v("0.00"), "1234", "987654");
        app.pix.cadastrarChave(bruno.getId(), TipoChavePix.EMAIL, "bruno@x.com");
    }

    @Test
    void comprovanteDePixEnviadoTemChaveMensagemESaldoApos() {
        ResultadoPix r = app.pix.enviar(ana.getId(), "bruno@x.com", v("250.00"), null, "Aluguel (parte 1)");
        Comprovante c = app.comprovantes.gerar(r.enviada().protocolo());
        assertEquals("Comprovante de Pix enviado", c.titulo());
        assertEquals(v("250.00"), c.valor());
        assertEquals(0, c.tarifa().signum());
        assertEquals(r.enviada().dataHora(), c.dataHora());
        assertTrue(c.autenticacao().matches("[0-9A-F]{16}"), c.autenticacao());
        String texto = app.comprovantes.comoTexto(c);
        assertTrue(texto.contains("Ana Beatriz Costa") && texto.contains("Bruno L. ••••") && texto.contains("bruno@x.com"), texto);
        assertTrue(texto.contains("Aluguel (parte 1)") && texto.contains("R$ 750,00") && texto.contains(c.protocolo()), texto);
        // a perna recebida também gera comprovante
        Comprovante recebido = app.comprovantes.gerar(r.enviada().protocoloRelacionado());
        assertEquals("Comprovante de Pix recebido", recebido.titulo());
        assertTrue(app.comprovantes.comoTexto(recebido).contains("R$ 250,00"));
    }

    @Test
    void comprovanteDeTodosOsTiposDeTransacao() {
        Transacao dep = app.banco.depositar(ana.getId(), v("10.00"));
        Transacao saque = app.banco.sacar(ana.getId(), v("5.00"), null);
        Transacao transf = app.banco.transferir(ana.getId(), bruno.getId(), v("20.00"), null);
        CartaoVirtual cartao = app.cartoes.criar(ana.getId(), "T", null);
        Transacao compra = app.cartoes.comprar(cartao.id(), v("30.00"), "Loja");
        Transacao estorno = app.banco.estornar(saque.protocolo());
        for (Transacao t : new Transacao[] {dep, saque, transf, compra, estorno}) {
            Comprovante c = app.comprovantes.gerar(t.protocolo());
            assertEquals(t.valor(), c.valor());
            assertFalse(c.detalhes().isEmpty());
            assertEquals(t.protocolo(), c.protocolo());
        }
        assertEquals("Comprovante de compra no cartão", app.comprovantes.gerar(compra.protocolo()).titulo());
        // saldo após: 1000 + 10 - 5 - 20 - 30 + 5 (estorno) = 960; o depósito deixou 1010
        assertTrue(app.comprovantes.comoTexto(app.comprovantes.gerar(dep.protocolo())).contains("R$ 1.010,00"));
        assertTrue(app.comprovantes.comoTexto(app.comprovantes.gerar(estorno.protocolo())).contains("R$ 960,00"));
    }

    @Test
    void comprovanteMostraATarifaDoChequeEspecial() {
        Transacao t = app.banco.sacar(ana.getId(), v("1200.00"), null);   // usa R$ 200 do limite: tarifa de 2% = R$ 4,00
        Comprovante c = app.comprovantes.gerar(t.protocolo());
        assertEquals(v("4.00"), c.tarifa());
        String texto = app.comprovantes.comoTexto(c);
        assertTrue(texto.contains("R$ 4,00") && texto.contains("-R$ 204,00"), texto);
    }

    @Test
    void protocoloInexistenteOuVazioDaErroEspecifico() {
        assertTrue(assertThrows(BancoException.OperacaoInvalida.class, () -> app.comprovantes.gerar("naoexiste")).getMessage().contains("naoexiste"));
        assertTrue(assertThrows(BancoException.OperacaoInvalida.class, () -> app.comprovantes.gerar(" ")).getMessage().contains("Selecione"));
    }

    @Test
    void autenticacaoEhEstavel() {
        Transacao t = app.banco.depositar(ana.getId(), v("10.00"));
        assertEquals(app.comprovantes.gerar(t.protocolo()).autenticacao(), app.comprovantes.gerar(t.protocolo()).autenticacao());
        Transacao t2 = app.banco.depositar(ana.getId(), v("11.00"));
        assertNotEquals(app.comprovantes.gerar(t.protocolo()).autenticacao(), app.comprovantes.gerar(t2.protocolo()).autenticacao());
    }

    @Test
    void exportaTxtEPdfNaPasta(@TempDir Path pasta) throws IOException {
        ResultadoPix r = app.pix.enviar(ana.getId(), "bruno@x.com", v("99.90"), null, "Ação (café) \\ teste");
        Comprovante c = app.comprovantes.gerar(r.enviada().protocolo());
        Path destino = pasta.resolve("sub");
        Path txt = ExportadorComprovante.exportarTxt(c, destino);
        Path pdf = ExportadorComprovante.exportarPdf(c, destino);

        String base = "comprovante_" + c.protocolo().substring(0, 8);
        assertEquals(base + ".txt", txt.getFileName().toString());
        assertEquals(base + ".pdf", pdf.getFileName().toString());
        String conteudoTxt = Files.readString(txt, StandardCharsets.UTF_8);
        assertTrue(conteudoTxt.contains("Comprovante de Pix enviado") && conteudoTxt.contains("Ação (café)") && conteudoTxt.contains(c.autenticacao()));

        byte[] bytes = Files.readAllBytes(pdf);
        String cabecalho = new String(bytes, 0, 8, StandardCharsets.ISO_8859_1);
        assertTrue(cabecalho.startsWith("%PDF-1.4"), cabecalho);
        String todo = new String(bytes, StandardCharsets.ISO_8859_1);
        assertTrue(todo.contains("/WinAnsiEncoding") && todo.contains("%%EOF") && todo.contains("startxref"));
        assertTrue(todo.contains("A\u00E7\u00E3o \\(caf\u00E9\\) \\\\ teste"), "acentos em WinAnsi e escape de ( ) \\");
        // o offset do xref aponta para a palavra "xref"
        int pos = Integer.parseInt(todo.substring(todo.lastIndexOf("startxref") + 10).trim().split("\\s")[0]);
        assertEquals("xref", todo.substring(pos, pos + 4));
        assertTrue(todo.contains("/Length "));
    }
}
