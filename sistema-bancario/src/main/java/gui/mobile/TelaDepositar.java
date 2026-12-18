package gui.mobile;

import domain.Conta;
import gui.ds.Icones;

/** Depósito na própria conta, com confirmação e comprovante. */
final class TelaDepositar extends TelaValor {
    TelaDepositar(AppCelular app) { this(app, new TelaDepositar[1]); }

    private TelaDepositar(AppCelular app, TelaDepositar[] eu) {
        super(app, "Depositar", new CartaoInfoApp(Icones.Nome.DEPOSITO, "Sua conta", Fmt.tipoConta(app.conta()) + " · conta " + app.conta().getId()),
                null, "Continuar", v -> eu[0].confirmar(v));
        eu[0] = this;
    }

    @Override void aoMostrar() {
        super.aoMostrar();
        Conta c = app.conta();
        if (c != null) apoio("Saldo atual: " + Fmt.moeda(c.getSaldo()));
    }

    private void confirmar(java.math.BigDecimal v) {
        app.confirmar("Confirmar depósito", "Depositar " + Fmt.moeda(v) + " na conta " + app.conta().getId() + "?", "Depositar", false, () -> {
            botao().ocupado(true);
            int id = app.conta().getId();
            app.executar(() -> app.app.banco.depositar(id, v),
                    t -> { botao().ocupado(false); app.concluirComComprovante(t.protocolo()); },
                    m -> { botao().ocupado(false); app.mensagem("Depósito não realizado", m, Tipo.ERRO); });
        });
    }
}
