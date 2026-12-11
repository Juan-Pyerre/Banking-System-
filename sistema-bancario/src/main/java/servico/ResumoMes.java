package servico;

import java.math.BigDecimal;
import java.time.YearMonth;

public record ResumoMes(YearMonth mes, BigDecimal entradas, BigDecimal saidas, BigDecimal resultado, int operacoes) { }
