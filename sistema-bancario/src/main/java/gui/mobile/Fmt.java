package gui.mobile;

import domain.TipoTransacao;
import domain.Transacao;
import gui.ds.Icones;
import java.awt.Color;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import util.Dinheiro;

/** Formatação de valores e datas e aparência de cada tipo de transação. */
final class Fmt {
    static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA_CURTO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_LONGO = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR);
    private static final DateTimeFormatter COMPLETO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", PT_BR);

    private Fmt() { }

    static String tipoConta(domain.Conta c) { return c instanceof domain.ContaPoupanca ? "Conta poupança" : "Conta corrente"; }

    static String moeda(BigDecimal v) { return Dinheiro.formatar(v); }

    /** "+ R$ 10,00" para entradas e "- R$ 10,00" para saídas. */
    static String moedaComSinal(Transacao t) {
        return (t.tipo().ehCredito() ? "+ " : "- ") + Dinheiro.formatar(t.valor());
    }

    static String hora(LocalDateTime d) { return d.format(HORA); }

    static String dataCompleta(LocalDateTime d) { return d.format(COMPLETO); }

    /** "Hoje", "Ontem" ou "quarta-feira, 3 de dezembro". */
    static String rotuloDoDia(LocalDate dia) {
        LocalDate hoje = LocalDate.now();
        if (dia.equals(hoje)) return "Hoje";
        if (dia.equals(hoje.minusDays(1))) return "Ontem";
        String s = dia.format(DIA_LONGO);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1) + (dia.getYear() != hoje.getYear() ? " de " + dia.getYear() : "");
    }

    static String dataCurta(LocalDate d) { return d.format(DIA_CURTO); }

    static Icones.Nome icone(TipoTransacao tipo) {
        return switch (tipo) {
            case DEPOSITO -> Icones.Nome.DEPOSITO;
            case SAQUE -> Icones.Nome.SAQUE;
            case TRANSFERENCIA_ENVIADA, TRANSFERENCIA_RECEBIDA -> Icones.Nome.TRANSFERIR;
            case PIX_ENVIADO, PIX_RECEBIDO -> Icones.Nome.PIX;
            case COMPRA_CARTAO -> Icones.Nome.COMPRA;
            case ESTORNO_CREDITO, ESTORNO_DEBITO -> Icones.Nome.ESTORNO;
            case RENDIMENTO -> Icones.Nome.GRAFICO;
            case TARIFA -> Icones.Nome.RECIBO;
        };
    }

    static Color corDoValor(Transacao t) { return t.tipo().ehCredito() ? Cores.sucesso() : Cores.texto(); }

    /** Texto de apoio da linha: descrição da operação, sem repetir o rótulo do tipo. */
    static String detalhe(Transacao t) {
        String d = t.descricao();
        if (d == null || d.isBlank()) return hora(t.dataHora());
        if (d.equalsIgnoreCase(t.tipo().rotulo())) return hora(t.dataHora());
        return hora(t.dataHora()) + " · " + d;
    }
}
