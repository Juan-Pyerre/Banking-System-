package domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Comprovante de uma transação, pronto para exibir ou exportar.
 * @param tarifa       ZERO se não houve tarifa
 * @param detalhes     origem, destino, chave, mensagem, saldo após… na ordem de exibição
 * @param autenticacao 16 caracteres hex (SHA-256 dos dados)
 */
public record Comprovante(String protocolo, String titulo, LocalDateTime dataHora, BigDecimal valor, BigDecimal tarifa,
                          List<Linha> detalhes, String autenticacao) {
    public record Linha(String rotulo, String valor) { }
}
