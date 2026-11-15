package domain;

import config.Configuracao;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Conta corrente: pode ficar negativa até o limite do cheque especial e paga tarifa ao usar esse crédito. */
public class ContaCorrente extends Conta {
    private final BigDecimal limiteChequeEspecial;

    public ContaCorrente(int id, int clienteId, BigDecimal saldoInicial) {
        this(id, clienteId, saldoInicial, Configuracao.LIMITE_CHEQUE_ESPECIAL_PADRAO);
    }

    public ContaCorrente(int id, int clienteId, BigDecimal saldoInicial, BigDecimal limiteChequeEspecial) {
        super(id, clienteId, saldoInicial);
        this.limiteChequeEspecial = limiteChequeEspecial.setScale(2, RoundingMode.HALF_UP);
        // saldo negativo é permitido, mas só até o limite do cheque especial (também vale ao recarregar do banco)
        if (saldoInicial.add(this.limiteChequeEspecial).signum() < 0) {
            throw new BancoException.OperacaoInvalida("O saldo não pode ficar abaixo do limite do cheque especial.");
        }
    }

    @Override public String tipo() { return "CORRENTE"; }

    @Override public BigDecimal limiteChequeEspecial() { return limiteChequeEspecial; }

    /** Maior valor operável agora: valor + tarifa(valor) tem de caber em saldo + cheque especial. */
    @Override
    protected BigDecimal valorMaximoPossivel(BigDecimal saldoAtual) {
        BigDecimal taxa = Configuracao.TARIFA_CREDITO_PERCENTUAL;
        BigDecimal coberto = saldoAtual.max(BigDecimal.ZERO);
        BigDecimal disponivel = saldoAtual.add(limiteChequeEspecial);
        // valor + taxa * (valor - coberto) <= disponivel   =>   valor <= (disponivel + taxa * coberto) / (1 + taxa)
        return disponivel.add(taxa.multiply(coberto)).divide(BigDecimal.ONE.add(taxa), 2, RoundingMode.DOWN).max(BigDecimal.ZERO);
    }

    /** Tarifa = percentual sobre a parte do débito que NÃO é coberta pelo saldo positivo (ou seja, que usa o limite). */
    @Override
    protected BigDecimal calcularTarifaCredito(BigDecimal valor, BigDecimal saldoAtual) {
        BigDecimal coberto = saldoAtual.max(BigDecimal.ZERO);
        BigDecimal usoDoLimite = valor.subtract(coberto).max(BigDecimal.ZERO);
        return usoDoLimite.multiply(Configuracao.TARIFA_CREDITO_PERCENTUAL).setScale(2, RoundingMode.HALF_UP);
    }
}
