package domain;

/** Tipo de uma {@link Transacao}. Cada tipo sabe se é crédito (entra dinheiro) ou débito. */
public enum TipoTransacao {
    DEPOSITO(true, "Depósito"),
    SAQUE(false, "Saque"),
    TRANSFERENCIA_ENVIADA(false, "Transferência enviada"),
    TRANSFERENCIA_RECEBIDA(true, "Transferência recebida"),
    TARIFA(false, "Tarifa"),
    RENDIMENTO(true, "Rendimento"),
    ESTORNO_CREDITO(true, "Estorno (crédito)"),
    ESTORNO_DEBITO(false, "Estorno (débito)");

    private final boolean credito;
    private final String rotulo;

    TipoTransacao(boolean credito, String rotulo) {
        this.credito = credito;
        this.rotulo = rotulo;
    }

    /** Nome em português, para mensagens e telas. */
    public String rotulo() { return rotulo; }

    public boolean ehCredito() { return credito; }

    /** Tipos que contam como "gasto" no planejamento financeiro. */
    public boolean ehGasto() {
        return this == SAQUE || this == TRANSFERENCIA_ENVIADA || this == TARIFA;
    }
}
