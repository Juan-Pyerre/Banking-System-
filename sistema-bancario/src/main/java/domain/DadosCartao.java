package domain;

/** Dados completos do cartão, só entregues depois de conferir a senha de transação. */
public record DadosCartao(String numeroCompleto, String numeroFormatado, String cvv, String validade) { }
