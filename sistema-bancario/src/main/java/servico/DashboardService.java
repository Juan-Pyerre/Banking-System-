package servico;

import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Números do painel "Início" (Q6). Só lê: usa o extrato da conta. */
public class DashboardService {
    private static final List<TipoTransacao> CATEGORIAS = List.of(TipoTransacao.PIX_ENVIADO, TipoTransacao.TRANSFERENCIA_ENVIADA,
            TipoTransacao.SAQUE, TipoTransacao.COMPRA_CARTAO, TipoTransacao.TARIFA);

    private final BancoService banco;

    public DashboardService(BancoService banco) { this.banco = banco; }

    /** Só categorias com total > 0, maior primeiro. Estornos não são gasto. */
    public List<GastoCategoria> gastosPorCategoria(int contaId, YearMonth mes) {
        Map<TipoTransacao, BigDecimal> totais = new EnumMap<>(TipoTransacao.class);
        Map<TipoTransacao, Integer> quantidades = new EnumMap<>(TipoTransacao.class);
        for (Transacao t : banco.extrato(contaId, null)) {
            if (!YearMonth.from(t.dataHora()).equals(mes) || !CATEGORIAS.contains(t.tipo())) continue;
            totais.merge(t.tipo(), t.valor(), BigDecimal::add);
            quantidades.merge(t.tipo(), 1, Integer::sum);
        }
        List<GastoCategoria> lista = new ArrayList<>();
        totais.forEach((tipo, total) -> {
            if (total.signum() > 0) lista.add(new GastoCategoria(tipo, total, quantidades.get(tipo)));
        });
        lista.sort(Comparator.comparing(GastoCategoria::total).reversed());
        return lista;
    }

    /** Um ponto por dia, do mais antigo até hoje (inclusive): saldo no fim de cada dia. */
    public List<SaldoDoDia> evolucaoSaldo(int contaId, int dias) {
        int n = Math.max(1, dias);
        List<Transacao> todas = banco.extrato(contaId, null);
        BigDecimal atual = banco.obterConta(contaId).getSaldo();
        LocalDate hoje = LocalDate.now();
        List<SaldoDoDia> pontos = new ArrayList<>(n);
        for (int i = n - 1; i >= 0; i--) {
            LocalDate dia = hoje.minusDays(i);
            BigDecimal depois = BigDecimal.ZERO;
            for (Transacao t : todas) {
                if (t.dataHora().toLocalDate().isAfter(dia)) depois = depois.add(t.valorComSinal());
            }
            pontos.add(new SaldoDoDia(dia, atual.subtract(depois)));
        }
        return pontos;
    }

    /** Estornos entram como entrada (crédito) ou saída (débito). */
    public ResumoMes resumoDoMes(int contaId, YearMonth mes) {
        BigDecimal entradas = BigDecimal.ZERO;
        BigDecimal saidas = BigDecimal.ZERO;
        int operacoes = 0;
        for (Transacao t : banco.extrato(contaId, null)) {
            if (!YearMonth.from(t.dataHora()).equals(mes)) continue;
            operacoes++;
            if (t.tipo().ehCredito()) entradas = entradas.add(t.valor()); else saidas = saidas.add(t.valor());
        }
        return new ResumoMes(mes, entradas, saidas, entradas.subtract(saidas), operacoes);
    }

    /** Mais recente primeiro. */
    public List<Transacao> ultimasTransacoes(int contaId, int quantidade) {
        List<Transacao> lista = new ArrayList<>(banco.extrato(contaId, null));
        java.util.Collections.reverse(lista);
        return lista.subList(0, Math.max(0, Math.min(quantidade, lista.size())));
    }
}
