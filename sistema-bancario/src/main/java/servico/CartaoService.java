package servico;

import config.Configuracao;
import domain.BancoException;
import domain.CartaoVirtual;
import domain.Conta;
import domain.DadosCartao;
import domain.StatusCartao;
import domain.StatusConta;
import domain.Transacao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import persistence.CartaoRepository;
import util.Dinheiro;

/** Cartões virtuais (Q5). Thread-safe: as operações que mudam cartões usam uma trava única. */
public class CartaoService {
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final BancoService banco;
    private final CartaoRepository cartoes;
    private final Object trava = new Object();

    public CartaoService(BancoService banco, CartaoRepository cartoes) {
        this.banco = banco;
        this.cartoes = cartoes;
    }

    /** @param limiteMensal null = padrão R$ 1.000,00 */
    public CartaoVirtual criar(int contaId, String apelido, BigDecimal limiteMensal) {
        Conta conta = banco.obterConta(contaId);
        if (!conta.tipo().equals("CORRENTE")) {
            throw new BancoException.OperacaoInvalida("Cartões virtuais só existem para conta corrente, e a conta #" + contaId
                    + " é poupança. Abra uma conta corrente para criar cartões.");
        }
        if (conta.getStatus() != StatusConta.ATIVA) {
            throw new BancoException.ContaIndisponivel("A conta #" + contaId + " está "
                    + (conta.getStatus() == StatusConta.BLOQUEADA ? "bloqueada" : "encerrada") + ". Só conta ativa pode criar cartões.");
        }
        String nome = apelido == null ? "" : apelido.trim();
        if (nome.isEmpty()) throw new BancoException.OperacaoInvalida("Dê um apelido ao cartão (até 40 caracteres), por exemplo \"Compras online\".");
        if (nome.length() > 40) {
            throw new BancoException.OperacaoInvalida("O apelido do cartão aceita até 40 caracteres e o seu tem " + nome.length() + ". Encurte o apelido.");
        }
        BigDecimal limite = limiteMensal == null ? Configuracao.CARTAO_LIMITE_PADRAO : limiteMensal;
        validarLimite(limite);
        synchronized (trava) {
            long ativos = cartoes.listarPorConta(contaId).stream().filter(c -> c.status() != StatusCartao.CANCELADO).count();
            if (ativos >= Configuracao.CARTAO_MAX_ATIVOS) {
                throw new BancoException.OperacaoInvalida("A conta #" + contaId + " já tem " + ativos + " cartões não cancelados, que é o máximo ("
                        + Configuracao.CARTAO_MAX_ATIVOS + "). Cancele um cartão antes de criar outro.");
            }
            String numero;
            do { numero = gerarNumero(); } while (cartoes.numeroExiste(numero));
            String cvv = String.format("%03d", ALEATORIO.nextInt(1000));
            return cartoes.inserir(contaId, nome, numero, cvv, YearMonth.now().plusYears(Configuracao.CARTAO_VALIDADE_ANOS),
                    limite.setScale(2, RoundingMode.UNNECESSARY));
        }
    }

    /** Inclui cancelados; os não cancelados vêm primeiro. */
    public List<CartaoVirtual> cartoesDaConta(int contaId) {
        banco.obterConta(contaId);
        List<CartaoVirtual> lista = new ArrayList<>(cartoes.listarPorConta(contaId));
        lista.sort(Comparator.comparing((CartaoVirtual c) -> c.status() == StatusCartao.CANCELADO));
        return lista;
    }

    public CartaoVirtual obter(int cartaoId) {
        return cartoes.buscar(cartaoId).orElseThrow(() -> new BancoException.OperacaoInvalida(
                "O cartão #" + cartaoId + " não existe. Atualize a lista de cartões e escolha de novo."));
    }

    public CartaoVirtual bloquear(int cartaoId) {
        synchronized (trava) {
            CartaoVirtual c = obter(cartaoId);
            exigirNaoCancelado(c, "bloqueado");
            if (c.status() == StatusCartao.BLOQUEADO) {
                throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " já está bloqueado. Use \"Desbloquear\" para voltar a usá-lo.");
            }
            cartoes.atualizarStatus(cartaoId, StatusCartao.BLOQUEADO);
            return obter(cartaoId);
        }
    }

    public CartaoVirtual desbloquear(int cartaoId) {
        synchronized (trava) {
            CartaoVirtual c = obter(cartaoId);
            exigirNaoCancelado(c, "desbloqueado");
            if (c.status() == StatusCartao.ATIVO) {
                throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " já está ativo: não há nada para desbloquear.");
            }
            cartoes.atualizarStatus(cartaoId, StatusCartao.ATIVO);
            return obter(cartaoId);
        }
    }

    /** Definitivo: um cartão cancelado não volta. */
    public CartaoVirtual cancelar(int cartaoId) {
        synchronized (trava) {
            CartaoVirtual c = obter(cartaoId);
            if (c.status() == StatusCartao.CANCELADO) {
                throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " já foi cancelado antes.");
            }
            cartoes.atualizarStatus(cartaoId, StatusCartao.CANCELADO);
            return obter(cartaoId);
        }
    }

    public CartaoVirtual alterarLimite(int cartaoId, BigDecimal novoLimite) {
        if (novoLimite == null) throw new BancoException.OperacaoInvalida("Informe o novo limite mensal do cartão.");
        validarLimite(novoLimite);
        synchronized (trava) {
            CartaoVirtual c = obter(cartaoId);
            exigirNaoCancelado(c, "alterado");
            cartoes.atualizarLimite(cartaoId, novoLimite.setScale(2, RoundingMode.UNNECESSARY));
            return obter(cartaoId);
        }
    }

    /** A senha de transação é sempre exigida para ver número completo e CVV. */
    public DadosCartao revelarDados(int cartaoId, String senhaTransacao) {
        CartaoVirtual c = obter(cartaoId);
        if (c.status() == StatusCartao.CANCELADO) {
            throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " foi cancelado: os dados dele não podem mais ser exibidos.");
        }
        Conta conta = banco.obterConta(c.contaId());
        if (!conta.possuiSenhaTransacao()) {
            throw new BancoException.Autenticacao("Esta conta não tem senha de transação cadastrada, e ela é necessária para ver os dados do cartão. Peça ao administrador para regularizar o cadastro.");
        }
        if (senhaTransacao == null || senhaTransacao.isEmpty()) {
            throw new BancoException.Autenticacao("Informe a senha de transação para ver o número completo e o CVV do cartão final " + c.final4() + ".");
        }
        if (!conta.verificarSenhaTransacao(senhaTransacao)) {
            throw new BancoException.Autenticacao("Senha de transação incorreta: os dados do cartão final " + c.final4() + " não foram exibidos. Confira a senha e tente de novo.");
        }
        return cartoes.lerDados(cartaoId).orElseThrow(() -> new BancoException.OperacaoInvalida("O cartão #" + cartaoId + " não existe."));
    }

    /** Compra simulada: debita a conta como "Compra no cartão". */
    public Transacao comprar(int cartaoId, BigDecimal valor, String estabelecimento) {
        if (valor == null || valor.signum() <= 0) {
            throw new BancoException.OperacaoInvalida(valor == null ? "Informe o valor da compra."
                    : "O valor da compra precisa ser maior que zero (você informou " + Dinheiro.formatar(valor) + ").");
        }
        String loja = estabelecimento == null ? "" : estabelecimento.trim();
        if (loja.isEmpty()) throw new BancoException.OperacaoInvalida("Informe o estabelecimento da compra (ex.: \"Mercado Central\").");
        if (loja.length() > 80) loja = loja.substring(0, 80);
        synchronized (trava) {
            CartaoVirtual c = obter(cartaoId);
            if (c.status() == StatusCartao.CANCELADO) {
                throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " está cancelado e não aceita compras. Crie um cartão novo.");
            }
            if (c.status() == StatusCartao.BLOQUEADO) {
                throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " está bloqueado e não aceita compras. Desbloqueie o cartão para usá-lo.");
            }
            BigDecimal disponivel = c.disponivelNoMes();
            if (valor.compareTo(disponivel) > 0) {
                throw new BancoException.LimiteExcedido("Limite mensal do cartão final " + c.final4() + ": " + Dinheiro.formatar(c.limiteMensal())
                        + ". Neste mês já foram usados " + Dinheiro.formatar(c.gastoNoMes()) + " e restam " + Dinheiro.formatar(disponivel)
                        + ", mas a compra é de " + Dinheiro.formatar(valor) + ". Reduza a compra ou aumente o limite do cartão.");
            }
            return banco.comprarNoCartao(c.contaId(), valor, "Cartão #" + c.id() + " •••• " + c.final4() + " — " + loja);
        }
    }

    // ------------------------------------------------------------------ internos

    private static void exigirNaoCancelado(CartaoVirtual c, String acao) {
        if (c.status() == StatusCartao.CANCELADO) {
            throw new BancoException.OperacaoInvalida("O cartão final " + c.final4() + " foi cancelado definitivamente e não pode ser " + acao + ". Crie um cartão novo.");
        }
    }

    private static void validarLimite(BigDecimal limite) {
        if (limite.compareTo(Configuracao.CARTAO_LIMITE_MINIMO) < 0 || limite.compareTo(Configuracao.CARTAO_LIMITE_MAXIMO) > 0) {
            throw new BancoException.OperacaoInvalida("O limite mensal do cartão deve ficar entre " + Dinheiro.formatar(Configuracao.CARTAO_LIMITE_MINIMO)
                    + " e " + Dinheiro.formatar(Configuracao.CARTAO_LIMITE_MAXIMO) + " e você informou " + Dinheiro.formatar(limite) + ".");
        }
        if (limite.stripTrailingZeros().scale() > 2) {
            throw new BancoException.OperacaoInvalida("O limite aceita no máximo 2 casas decimais (exemplo: 1500,00).");
        }
    }

    /** 16 dígitos: prefixo 5399 + 11 aleatórios + dígito verificador de Luhn. */
    static String gerarNumero() {
        StringBuilder sb = new StringBuilder("5399");
        for (int i = 0; i < 11; i++) sb.append(ALEATORIO.nextInt(10));
        int soma = 0;
        for (int i = 0; i < 15; i++) {
            int d = sb.charAt(14 - i) - '0';
            if (i % 2 == 0) { d *= 2; if (d > 9) d -= 9; }
            soma += d;
        }
        sb.append((10 - soma % 10) % 10);
        return sb.toString();
    }

    /** Confere o algoritmo de Luhn (usado nos testes). */
    public static boolean luhnValido(String numero) {
        int soma = 0;
        for (int i = 0; i < numero.length(); i++) {
            int d = numero.charAt(numero.length() - 1 - i) - '0';
            if (i % 2 == 1) { d *= 2; if (d > 9) d -= 9; }
            soma += d;
        }
        return soma % 10 == 0;
    }
}
