package domain;

public enum StatusCartao {
    ATIVO("Ativo"), BLOQUEADO("Bloqueado"), CANCELADO("Cancelado");

    private final String rotulo;
    StatusCartao(String rotulo) { this.rotulo = rotulo; }

    public String rotulo() { return rotulo; }
}
