package gui.mobile;

import app.Aplicacao;
import domain.Conta;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import javax.swing.SwingUtilities;
import persistence.ConexaoJdbc;

/** Cenário e utilidades comuns aos testes e ao gerador de prévias do app celular. */
final class Apoio {
    static final String PIN = "1234";
    static final String SENHA = "987654";

    private Apoio() { }

    static Aplicacao novaAplicacao() {
        return new Aplicacao(new ConexaoJdbc("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), false, null);
    }

    static Conta conta(Aplicacao app, String nome, String tipo, String saldo) {
        return app.banco.abrirConta(app.banco.criarCliente(nome).getId(), tipo, new BigDecimal(saldo), PIN, SENHA);
    }

    /** Duas contas com Pix, cartões e movimentações, para telas com conteúdo. Devolve a conta principal. */
    static Conta cenarioCompleto(Aplicacao app) {
        Conta marina = conta(app, "Marina Costa", "CORRENTE", "3250.40");
        Conta joao = conta(app, "João Pedro Alves", "CORRENTE", "900.00");
        app.pix.cadastrarChave(joao.getId(), domain.TipoChavePix.EMAIL, "joao.alves@exemplo.com");
        app.pix.cadastrarChave(marina.getId(), domain.TipoChavePix.CPF, "529.982.247-25");
        app.pix.cadastrarChave(marina.getId(), domain.TipoChavePix.CELULAR, "11987654321");
        app.banco.depositar(marina.getId(), new BigDecimal("1500.00"));
        app.banco.sacar(marina.getId(), new BigDecimal("200.00"), null);
        app.banco.transferir(marina.getId(), joao.getId(), new BigDecimal("180.00"), null);
        app.pix.enviar(marina.getId(), "joao.alves@exemplo.com", new BigDecimal("75.50"), null, "Almoço de sexta");
        domain.CartaoVirtual assinaturas = app.cartoes.criar(marina.getId(), "Assinaturas", new BigDecimal("800.00"));
        app.cartoes.comprar(assinaturas.id(), new BigDecimal("59.90"), "Música on-line");
        app.cartoes.comprar(assinaturas.id(), new BigDecimal("649.00"), "Livraria Central");
        domain.CartaoVirtual viagem = app.cartoes.criar(marina.getId(), "Viagem", new BigDecimal("2500.00"));
        app.cartoes.bloquear(viagem.id());
        return marina;
    }

    static <T extends Component> List<T> achar(Component raiz, Class<T> tipo) {
        List<T> r = new ArrayList<>();
        percorrer(raiz, tipo, r);
        return r;
    }

    private static <T extends Component> void percorrer(Component c, Class<T> tipo, List<T> r) {
        if (tipo.isInstance(c)) r.add(tipo.cast(c));
        if (c instanceof Container k) for (Component f : k.getComponents()) percorrer(f, tipo, r);
    }

    static void layout(Component c) {
        if (c instanceof Container k) {
            k.doLayout();
            for (Component f : k.getComponents()) layout(f);
        }
    }

    static void naTela(Runnable r) {
        try {
            SwingUtilities.invokeAndWait(r);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new AssertionError("Erro na thread da tela", e.getCause());
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
    }

    /** Espera (até 5 s) uma condição que depende de um trabalho em segundo plano. */
    static void esperar(String oque, BooleanSupplier condicao) {
        long fim = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < fim) {
            boolean[] ok = new boolean[1];
            naTela(() -> ok[0] = condicao.getAsBoolean());
            if (ok[0]) return;
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
        throw new AssertionError("Não aconteceu em 5 s: " + oque);
    }
}
