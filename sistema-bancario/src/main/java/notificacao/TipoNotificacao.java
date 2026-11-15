package notificacao;

public enum TipoNotificacao {
    SALDO_BAIXO("Saldo baixo"), VALOR_ALTO("Valor alto"), FRAUDE_SUSPEITA("Fraude suspeita"), DUPLICIDADE("Operação duplicada"),
    LEMBRETE_PAGAMENTO("Lembrete de pagamento"), META_ATINGIDA("Meta atingida"), LIMITE_GASTO("Limite de gasto"),
    CONTA_BLOQUEADA("Conta bloqueada"), TRANSFERENCIA_AGENDADA("Transferência agendada");

    private final String rotulo;

    TipoNotificacao(String rotulo) { this.rotulo = rotulo; }

    /** Nome em português para telas e mensagens. */
    public String rotulo() { return rotulo; }

    /** Avisos que merecem atenção do administrador (segurança). */
    public boolean ehDeSeguranca() {
        return this == FRAUDE_SUSPEITA || this == DUPLICIDADE || this == CONTA_BLOQUEADA || this == VALOR_ALTO;
    }
}
