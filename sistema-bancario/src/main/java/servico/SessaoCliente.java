package servico;

import config.Configuracao;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Controle da sessão por inatividade (Q7). Thread-safe. */
public class SessaoCliente {
    private final Duration limite;
    private final Duration aviso;
    private final Clock relogio;
    private volatile Instant ultimaAtividade;

    public SessaoCliente() {
        this(Duration.ofMinutes(Configuracao.SESSAO_INATIVIDADE_MINUTOS), Duration.ofSeconds(Configuracao.SESSAO_AVISO_SEGUNDOS), Clock.systemDefaultZone());
    }

    public SessaoCliente(Duration limite, Duration aviso, Clock relogio) {
        this.limite = limite;
        this.aviso = aviso;
        this.relogio = relogio;
        this.ultimaAtividade = relogio.instant();
    }

    public void registrarAtividade() { ultimaAtividade = relogio.instant(); }

    public boolean expirou() { return restante().isZero(); }

    /** Faltam {@code aviso} ou menos e ainda não expirou. */
    public boolean emAviso() {
        Duration r = restante();
        return !r.isZero() && r.compareTo(aviso) <= 0;
    }

    /** Tempo até expirar; nunca negativo. */
    public Duration restante() {
        Duration r = limite.minus(Duration.between(ultimaAtividade, relogio.instant()));
        return r.isNegative() ? Duration.ZERO : r;
    }

    public Duration limite() { return limite; }

    public String mensagemExpirada() {
        String tempo = limite.toSeconds() % 60 == 0 ? limite.toMinutes() + " min" : limite.toSeconds() + " s";
        return "Sua sessão foi encerrada após " + tempo + " sem uso. Entre de novo com o número da conta e o PIN.";
    }
}
