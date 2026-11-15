package seguranca;

import domain.BancoException;
import domain.Conta;
import java.math.BigDecimal;
import notificacao.Notificador;
import notificacao.TipoNotificacao;
import util.Dinheiro;

/** Autenticação reforçada: acima do limite, a operação só passa com a senha de transação correta. */
public class PoliticaExigirSenha implements PoliticaDeValorAlto {
    private final BigDecimal limite;
    private final Notificador notificador;

    public PoliticaExigirSenha(BigDecimal limite, Notificador notificador) {
        this.limite = limite;
        this.notificador = notificador;
    }

    @Override public boolean exigeSenha(BigDecimal valor) { return valor.compareTo(limite) >= 0; }

    @Override
    public void validar(Conta conta, BigDecimal valor, String senhaTransacao) {
        if (!exigeSenha(valor)) return;
        notificador.notificar(TipoNotificacao.VALOR_ALTO, conta.getId(),
                "Operação de valor alto (" + Dinheiro.formatar(valor) + ", a partir de " + Dinheiro.formatar(limite) + ") exige a senha de transação.");
        if (!conta.possuiSenhaTransacao()) {
            throw new BancoException.Autenticacao("Esta conta não tem senha de transação cadastrada, e operações a partir de " + Dinheiro.formatar(limite)
                    + " exigem uma. Peça ao administrador para regularizar o cadastro.");
        }
        if (senhaTransacao == null || !conta.verificarSenhaTransacao(senhaTransacao)) {
            throw new BancoException.Autenticacao(senhaTransacao == null || senhaTransacao.isEmpty()
                    ? "Operações a partir de " + Dinheiro.formatar(limite) + " exigem a senha de transação, e você tentou " + Dinheiro.formatar(valor)
                            + ". Informe a senha para continuar."
                    : "Senha de transação incorreta: a operação de " + Dinheiro.formatar(valor)
                            + " não foi realizada e nenhum valor foi movimentado. Confira a senha e tente de novo.");
        }
    }
}
