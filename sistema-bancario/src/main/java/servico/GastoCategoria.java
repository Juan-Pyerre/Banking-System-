package servico;

import domain.TipoTransacao;
import java.math.BigDecimal;

public record GastoCategoria(TipoTransacao categoria, BigDecimal total, int quantidade) { }
