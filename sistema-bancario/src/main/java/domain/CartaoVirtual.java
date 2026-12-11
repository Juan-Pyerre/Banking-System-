package domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/** Cartão virtual (dados sensíveis ficam fora do registro: veja {@link DadosCartao}). */
public record CartaoVirtual(int id, int contaId, String apelido, String final4, YearMonth validade,
                            BigDecimal limiteMensal, BigDecimal gastoNoMes, StatusCartao status, LocalDateTime criadoEm) {
    private static final DateTimeFormatter MM_AA = DateTimeFormatter.ofPattern("MM/yy");

    /** "•••• •••• •••• 1234" */
    public String numeroMascarado() { return "•••• •••• •••• " + final4; }

    /** "12/31" */
    public String validadeFormatada() { return validade.format(MM_AA); }

    /** limite - gasto no mês (mínimo 0). */
    public BigDecimal disponivelNoMes() { return limiteMensal.subtract(gastoNoMes).max(BigDecimal.ZERO); }
}
