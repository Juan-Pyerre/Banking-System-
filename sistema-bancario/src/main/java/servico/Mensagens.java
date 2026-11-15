package servico;

import config.Configuracao;
import domain.Conta;
import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import util.Dinheiro;

/**
 * Textos de confirmação das operações. Em vez de um "Operação realizada" genérico, cada mensagem conta o que aconteceu de verdade:
 * novo saldo, tarifa cobrada, quanto ainda dá para sacar hoje, o que foi mantido no histórico.
 */
public final class Mensagens {
    private Mensagens() { }

    private static String moeda(BigDecimal v) { return Dinheiro.formatar(v); }

    private static String curto(String protocolo) { return protocolo.substring(0, 8); }

    public static String deposito(Conta conta, Transacao t) {
        BigDecimal saldo = conta.getSaldo();
        StringBuilder sb = new StringBuilder("Depósito de ").append(moeda(t.valor())).append(" realizado. Novo saldo: ").append(moeda(saldo)).append('.');
        if (saldo.signum() < 0) {
            sb.append(" Você ainda está ").append(moeda(saldo.negate())).append(" no cheque especial.");
        }
        return sb.append(" Comprovante ").append(curto(t.protocolo())).append(" (completo no extrato).").toString();
    }

    public static String saque(BancoService banco, Conta conta, Transacao t) {
        StringBuilder sb = new StringBuilder("Saque de ").append(moeda(t.valor())).append(" realizado. ");
        sb.append(textoDaTarifa(banco, t));
        sb.append("Novo saldo: ").append(moeda(conta.getSaldo())).append(". ");
        sb.append("Hoje você ainda pode sacar ").append(moeda(conta.limiteDiarioRestante())).append(" (limite diário de ")
          .append(moeda(conta.getLimiteDiarioSaque())).append(").");
        return sb.toString();
    }

    public static String transferencia(BancoService banco, Conta origem, int destinoId, Transacao t) {
        StringBuilder sb = new StringBuilder("Transferência de ").append(moeda(t.valor())).append(" para a conta #").append(destinoId).append(" realizada. ");
        sb.append(textoDaTarifa(banco, t));
        sb.append("Seu novo saldo: ").append(moeda(origem.getSaldo())).append(". O valor já está disponível para o destinatário.");
        return sb.toString();
    }

    public static String estorno(Conta conta, Transacao estorno) {
        String efeito = estorno.tipo() == TipoTransacao.ESTORNO_CREDITO
                ? moeda(estorno.valor()) + " voltaram para a conta"
                : moeda(estorno.valor()) + " foram retirados da conta";
        return "Estorno realizado: " + efeito + ". A transação original continua no extrato, ligada a este estorno. Novo saldo: "
                + moeda(conta.getSaldo()) + ".";
    }

    public static String contaCriada(String nomeDoCliente, Conta conta) {
        String tipo = conta.tipo().equals("POUPANCA") ? "poupança" : "corrente";
        return "Conta " + tipo + " #" + conta.getId() + " criada para " + nomeDoCliente + " com saldo de " + moeda(conta.getSaldo())
                + ". Guarde o número da conta: você vai precisar dele e do PIN para entrar.";
    }

    private static String textoDaTarifa(BancoService banco, Transacao principal) {
        Optional<Transacao> tarifa = banco.tarifaDe(principal.protocolo());
        if (tarifa.isEmpty()) return "";
        BigDecimal usado = tarifa.get().valor().divide(Configuracao.TARIFA_CREDITO_PERCENTUAL, 2, RoundingMode.HALF_UP);
        return "Como o saldo não cobria tudo, cerca de " + moeda(usado) + " saíram do cheque especial e foi cobrada tarifa de "
                + moeda(tarifa.get().valor()) + " ("
                + Configuracao.TARIFA_CREDITO_PERCENTUAL.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%). ";
    }
}
