package servico;

import config.Configuracao;
import domain.BancoException;
import domain.Cliente;
import domain.Conta;
import domain.ContaPoupanca;
import domain.FiltroExtrato;
import domain.StatusConta;
import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import notificacao.Notificador;
import notificacao.TipoNotificacao;
import persistence.ClienteRepository;
import persistence.ContaRepository;
import persistence.TransacaoRepository;
import planejamento.PlanejamentoService;
import seguranca.Credencial;
import seguranca.DetectorDuplicidade;
import seguranca.DetectorFraude;
import seguranca.PoliticaDeValorAlto;
import util.Dinheiro;

/**
 * Casos de uso do banco. Orquestra as regras que ficam FORA da conta (duplicidade, fraude, política de valor alto,
 * notificações, planejamento) e delega à {@link Conta} tudo o que altera saldo.
 *
 * Ordem em cada operação: validações e senhas (sem nenhum lock) -> reserva anti-duplicidade -> análise de fraude
 * -> operação na Conta (seção crítica curta) -> avisos.
 */
public class BancoService {
    private static final Duration CHAVE_EXPLICITA = Duration.ofDays(36_500);

    private final ClienteRepository clientes;
    private final ContaRepository contas;
    private final TransacaoRepository transacoes;
    private final Notificador notificador;
    private final PoliticaDeValorAlto politica;
    private final PlanejamentoService planejamento;
    private final DetectorFraude fraude = new DetectorFraude();
    private final DetectorDuplicidade duplicidade = new DetectorDuplicidade();
    private final Set<String> estornosEmCurso = ConcurrentHashMap.newKeySet();

    public BancoService(ClienteRepository clientes, ContaRepository contas, TransacaoRepository transacoes,
                        Notificador notificador, PoliticaDeValorAlto politica, PlanejamentoService planejamento) {
        this.clientes = clientes;
        this.contas = contas;
        this.transacoes = transacoes;
        this.notificador = notificador;
        this.politica = politica;
        this.planejamento = planejamento;
    }

    // ------------------------------------------------------------------ clientes e contas

    public Cliente criarCliente(String nome) {
        if (nome == null || nome.isBlank()) throw new BancoException.OperacaoInvalida("Informe o nome completo do cliente para continuar.");
        return clientes.salvar(nome.trim());
    }

    public Cliente obterCliente(int id) {
        return clientes.buscarPorId(id).orElseThrow(() -> new BancoException.OperacaoInvalida("Cliente #" + id + " não encontrado. Cadastre o cliente antes de abrir uma conta."));
    }

    /** Abre uma conta. O saldo inicial entra como um depósito, para o extrato sempre fechar com o saldo. */
    public Conta abrirConta(int clienteId, String tipo, BigDecimal saldoInicial, String pin, String senhaTransacao) {
        obterCliente(clienteId);
        validarDadosDaConta(tipo, saldoInicial, pin, senhaTransacao);
        String t = tipo.trim().toUpperCase();
        Conta conta = contas.criar(clienteId, t,
                t.equals("CORRENTE") ? Configuracao.LIMITE_CHEQUE_ESPECIAL_PADRAO : BigDecimal.ZERO,
                Credencial.criar(pin), Credencial.criar(senhaTransacao));
        if (saldoInicial.signum() > 0) conta.depositar(saldoInicial, "Saldo inicial");
        return conta;
    }

    /** Fluxo do cliente novo: cria o cadastro e já abre a primeira conta. */
    public Conta criarClienteEConta(String nome, String tipo, BigDecimal saldoInicial, String pin, String senhaTransacao) {
        if (nome == null || nome.trim().length() < 3 || !nome.trim().contains(" ")) {
            throw new BancoException.OperacaoInvalida("Informe o nome completo (nome e sobrenome) para abrir a conta.");
        }
        // valida a conta ANTES de gravar o cliente, para não deixar um cadastro órfão se algo estiver errado
        validarDadosDaConta(tipo, saldoInicial, pin, senhaTransacao);
        Cliente cliente = criarCliente(nome);
        return abrirConta(cliente.getId(), tipo, saldoInicial, pin, senhaTransacao);
    }

    private void validarDadosDaConta(String tipo, BigDecimal saldoInicial, String pin, String senhaTransacao) {
        String t = tipo == null ? "" : tipo.trim().toUpperCase();
        if (!t.equals("CORRENTE") && !t.equals("POUPANCA")) {
            throw new BancoException.OperacaoInvalida("Escolha o tipo da conta: corrente ou poupança.");
        }
        if (saldoInicial == null || saldoInicial.signum() < 0) {
            throw new BancoException.OperacaoInvalida("O saldo inicial não pode ser negativo. Use 0,00 se a conta começar vazia.");
        }
        exigirSenhaNumerica(pin, "PIN");
        exigirSenhaNumerica(senhaTransacao, "Senha de transação");
        if (pin.equals(senhaTransacao)) {
            throw new BancoException.OperacaoInvalida("A senha de transação precisa ser diferente do PIN: ela protege as operações de valor alto.");
        }
    }

    /** Números gerais do banco (painel do administrador). */
    public record Resumo(int clientes, int contas, int contasBloqueadas, BigDecimal saldoTotal) { }

    public Resumo resumo() {
        List<Conta> todas = contas.listarTodas();
        long bloqueadas = todas.stream().filter(c -> c.getStatus() == StatusConta.BLOQUEADA).count();
        BigDecimal total = todas.stream().map(Conta::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Resumo(clientes.listar().size(), todas.size(), (int) bloqueadas, total);
    }

    /** Todas as contas, para o administrador. */
    public List<Conta> todasAsContas() { return contas.listarTodas(); }

    /** Nome do cliente de cada id (para mostrar nas tabelas). */
    public Map<Integer, String> nomesDosClientes() {
        Map<Integer, String> nomes = new java.util.HashMap<>();
        clientes.listar().forEach(c -> nomes.put(c.getId(), c.getNome()));
        return nomes;
    }

    /** Tarifa cobrada junto com uma transação (comprovante), se houver. */
    public Optional<Transacao> tarifaDe(String protocolo) { return transacoes.buscarTarifaDe(protocolo); }

    public Conta obterConta(int id) {
        return contas.buscarPorId(id).orElseThrow(() -> new BancoException.OperacaoInvalida("A conta #" + id + " não existe. Confira o número da conta."));
    }

    public List<Conta> contasDoCliente(int clienteId) { return contas.listarPorCliente(clienteId); }

    public BigDecimal saldoConsolidado(int clienteId) {
        return contas.listarPorCliente(clienteId).stream().map(Conta::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Login: confere o PIN; erros seguidos bloqueiam a conta. */
    public Conta autenticar(int contaId, String pin) {
        Conta conta = obterConta(contaId);
        try {
            conta.autenticar(pin);
        } catch (BancoException.Autenticacao e) {
            if (conta.getStatus() == StatusConta.BLOQUEADA) {
                notificador.notificar(TipoNotificacao.CONTA_BLOQUEADA, contaId, "A conta #" + contaId + " foi bloqueada após " + Configuracao.MAX_TENTATIVAS_LOGIN + " tentativas incorretas de PIN. Só o administrador pode desbloqueá-la.");
            }
            throw e;
        }
        planejamento.verificarLembretes(contaId, LocalDate.now());
        return conta;
    }

    public void bloquear(int contaId) {
        obterConta(contaId).bloquear();
        notificador.notificar(TipoNotificacao.CONTA_BLOQUEADA, contaId, "A conta #" + contaId + " foi bloqueada pela administração e recusa qualquer operação até ser desbloqueada.");
    }

    public void desbloquear(int contaId) { obterConta(contaId).desbloquear(); }

    public void encerrar(int contaId) { obterConta(contaId).encerrar(); }

    // ------------------------------------------------------------------ operações

    public Transacao depositar(int contaId, BigDecimal valor) { return depositar(contaId, valor, null); }

    /** @param chave chave explícita de idempotência (ex.: do CSV); null usa a assinatura da operação */
    public Transacao depositar(int contaId, BigDecimal valor, String chave) {
        exigirValor(valor);
        Conta conta = obterConta(contaId);
        String reserva = reservar(contaId, TipoTransacao.DEPOSITO, valor, null, chave);
        try {
            analisarFraude(conta, valor);
            Transacao t = conta.depositar(valor);
            aposOperacao(conta);
            return t;
        } catch (RuntimeException e) {
            duplicidade.liberar(reserva);
            throw e;
        }
    }

    public Transacao sacar(int contaId, BigDecimal valor, String senhaTransacao) {
        return sacar(contaId, valor, senhaTransacao, null);
    }

    public Transacao sacar(int contaId, BigDecimal valor, String senhaTransacao, String chave) {
        exigirValor(valor);
        Conta conta = obterConta(contaId);
        politica.validar(conta, valor, senhaTransacao);
        String reserva = reservar(contaId, TipoTransacao.SAQUE, valor, null, chave);
        try {
            analisarFraude(conta, valor);
            Transacao t = conta.sacar(valor);
            aposOperacao(conta);
            return t;
        } catch (RuntimeException e) {
            duplicidade.liberar(reserva);
            throw e;
        }
    }

    public Transacao transferir(int origemId, int destinoId, BigDecimal valor, String senhaTransacao) {
        return transferir(origemId, destinoId, valor, senhaTransacao, null);
    }

    public Transacao transferir(int origemId, int destinoId, BigDecimal valor, String senhaTransacao, String chave) {
        return transferirInterno(origemId, destinoId, valor, senhaTransacao, chave, true);
    }

    /** Execução de uma transferência agendada: a autorização (senha) já foi dada no momento do agendamento. */
    public Transacao transferirAgendada(int origemId, int destinoId, BigDecimal valor) {
        return transferirInterno(origemId, destinoId, valor, null, null, false);
    }

    private Transacao transferirInterno(int origemId, int destinoId, BigDecimal valor, String senha, String chave, boolean verificarPolitica) {
        exigirValor(valor);
        Conta origem = obterConta(origemId);
        Conta destino = obterConta(destinoId);
        String reserva = null;
        if (verificarPolitica) {
            politica.validar(origem, valor, senha);
            reserva = reservar(origemId, TipoTransacao.TRANSFERENCIA_ENVIADA, valor, destinoId, chave);
        }
        try {
            analisarFraude(origem, valor);
            Transacao t = origem.transferirPara(destino, valor);
            aposOperacao(origem);
            planejamento.aposOperacao(destino);
            return t;
        } catch (RuntimeException e) {
            duplicidade.liberar(reserva);
            throw e;
        }
    }

    /**
     * Pix entre contas do banco: mesmas regras da transferência (senha de valor alto, duplicidade, fraude), sem tarifa extra.
     * Usado pelo {@link PixService}, que já validou a chave e o destino.
     */
    public Transacao transferirPix(int origemId, int destinoId, BigDecimal valor, String senhaTransacao,
                                   String descricaoEnviada, String descricaoRecebida) {
        exigirValor(valor);
        Conta origem = obterConta(origemId);
        Conta destino = obterConta(destinoId);
        politica.validar(origem, valor, senhaTransacao);
        String reserva = reservar(origemId, TipoTransacao.PIX_ENVIADO, valor, destinoId, null);
        try {
            analisarFraude(origem, valor);
            Transacao t = origem.transferirPara(destino, valor, TipoTransacao.PIX_ENVIADO, TipoTransacao.PIX_RECEBIDO,
                    descricaoEnviada, descricaoRecebida);
            aposOperacao(origem);
            planejamento.aposOperacao(destino);
            return t;
        } catch (RuntimeException e) {
            duplicidade.liberar(reserva);
            throw e;
        }
    }

    /** Compra simulada no cartão virtual (o {@link CartaoService} já conferiu cartão e limite). */
    public Transacao comprarNoCartao(int contaId, BigDecimal valor, String descricao) {
        exigirValor(valor);
        Conta conta = obterConta(contaId);
        analisarFraude(conta, valor);
        Transacao t = conta.comprar(valor, descricao);
        aposOperacao(conta);
        return t;
    }

    /** A autorização reforçada é exigida para este valor? (o menu pergunta a senha ANTES de chamar a operação) */
    public boolean exigeSenhaReforcada(BigDecimal valor) { return politica.exigeSenha(valor); }

    /** Valida a senha de transação já no momento do agendamento (quem executa depois é uma thread, sem usuário). */
    public void autorizarAgendamento(int origemId, BigDecimal valor, String senhaTransacao) {
        politica.validar(obterConta(origemId), valor, senhaTransacao);
    }

    /**
     * Estorna uma transação mantendo o histórico: cria transações de estorno ligadas à original, sem apagar nada.
     * @return a transação de estorno criada na conta da transação original
     */
    public Transacao estornar(String protocolo) {
        if (protocolo == null || protocolo.isBlank()) throw new BancoException.OperacaoInvalida("Selecione uma transação (ou informe o protocolo) para estornar.");
        String chave = protocolo.trim();
        Transacao informada = transacoes.buscarPorProtocolo(chave)
                .orElseThrow(() -> new BancoException.OperacaoInvalida("Não encontrei nenhuma transação com o protocolo \"" + chave + "\". Confira se copiou o código inteiro."));
        // estornar a perna "recebida" equivale a estornar a transferência inteira (perna "enviada")
        Transacao original = informada.tipo() == TipoTransacao.TRANSFERENCIA_RECEBIDA || informada.tipo() == TipoTransacao.PIX_RECEBIDO
                ? transacoes.buscarPorProtocolo(informada.protocoloRelacionado())
                        .orElseThrow(() -> new BancoException.OperacaoInvalida("Transferência de origem não encontrada."))
                : informada;

        if (!estornosEmCurso.add(original.protocolo())) {
            throw new BancoException.OperacaoInvalida("Já existe um estorno em andamento para esta transação. Aguarde ele terminar.");
        }
        try {
            if (transacoes.existeEstornoDe(original.protocolo())) {
                throw new BancoException.OperacaoInvalida("Esta transação já foi estornada antes: cada transação só pode ser estornada uma vez. O estorno aparece no extrato, ligado à original.");
            }
            Conta conta = obterConta(original.contaId());
            Transacao estorno;
            switch (original.tipo()) {
                case DEPOSITO, RENDIMENTO -> estorno = conta.estornarDebito(original.valor(), original.protocolo(),
                        "Estorno: " + original.descricao());
                case SAQUE, TARIFA, COMPRA_CARTAO -> estorno = conta.estornarCredito(original.valor(), original.protocolo(),
                        "Estorno: " + original.descricao());
                case TRANSFERENCIA_ENVIADA, PIX_ENVIADO -> {
                    String protocoloRecebida = original.protocoloRelacionado();
                    if (transacoes.existeEstornoDe(protocoloRecebida)) {
                        throw new BancoException.OperacaoInvalida((original.tipo() == TipoTransacao.PIX_ENVIADO ? "Este Pix já foi estornado antes" : "Esta transferência já foi estornada antes") + ": o valor já voltou para a conta de origem.");
                    }
                    Conta destino = obterConta(original.contaRelacionadaId());
                    estorno = conta.estornarTransferencia(destino, original.valor(), original.protocolo(), protocoloRecebida);
                    planejamento.aposOperacao(destino);
                }
                default -> throw new BancoException.OperacaoInvalida(original.tipo() == TipoTransacao.ESTORNO_CREDITO || original.tipo() == TipoTransacao.ESTORNO_DEBITO
                        ? "Um estorno não pode ser estornado. Para desfazer o efeito, faça uma nova operação (depósito, saque ou transferência)."
                        : "Transações do tipo " + original.tipo().rotulo() + " não podem ser estornadas.");
            }
            planejamento.aposOperacao(conta);
            return estorno;
        } finally {
            estornosEmCurso.remove(original.protocolo());
        }
    }

    public List<Transacao> extrato(int contaId, FiltroExtrato filtro) {
        obterConta(contaId);
        return transacoes.consultar(contaId, filtro == null ? FiltroExtrato.SEM_FILTRO : filtro);
    }

    /** Aplica o rendimento em todas as poupanças ativas (chamado pelo agendador). */
    public int aplicarRendimentoEmTodas(BigDecimal taxa) {
        int aplicados = 0;
        for (Conta c : contas.listarPoupancas()) {
            if (c instanceof ContaPoupanca poupanca && poupanca.aplicarRendimento(taxa) != null) {
                planejamento.aposOperacao(poupanca);
                aplicados++;
            }
        }
        return aplicados;
    }

    public Optional<Transacao> buscarTransacao(String protocolo) { return transacoes.buscarPorProtocolo(protocolo); }

    // ------------------------------------------------------------------ internos

    /** Reserva a chave anti-duplicidade. Sem chave explícita, usa a assinatura da operação numa janela curta. */
    private static String descreverOperacao(TipoTransacao tipo, BigDecimal valor, Integer destino) {
        String v = Dinheiro.formatar(valor);
        return switch (tipo) {
            case DEPOSITO -> "um depósito de " + v;
            case SAQUE -> "um saque de " + v;
            case TRANSFERENCIA_ENVIADA -> "uma transferência de " + v + (destino == null ? "" : " para a conta #" + destino);
            case PIX_ENVIADO -> "um Pix de " + v + (destino == null ? "" : " para a conta #" + destino);
            case COMPRA_CARTAO -> "uma compra de " + v;
            default -> "uma operação de " + v;
        };
    }

    private String reservar(int contaId, TipoTransacao tipo, BigDecimal valor, Integer destino, String chaveExplicita) {
        boolean explicita = chaveExplicita != null && !chaveExplicita.isBlank();
        String chave = explicita
                ? "chave:" + chaveExplicita.trim()
                : "assinatura:" + contaId + "|" + tipo + "|" + valor.stripTrailingZeros().toPlainString() + "|" + destino;
        Duration janela = explicita ? CHAVE_EXPLICITA : Duration.ofSeconds(Configuracao.JANELA_DUPLICIDADE_SEGUNDOS);
        if (!duplicidade.reservar(chave, janela)) {
            long espera = Math.max(1, duplicidade.segundosRestantes(chave));
            String motivo = explicita
                    ? "A operação com a chave \"" + chaveExplicita.trim() + "\" já foi processada antes e não será aplicada de novo."
                    : "Você acabou de enviar " + descreverOperacao(tipo, valor, destino) + ". Para evitar uma cobrança em dobro, só aceitamos outra operação idêntica depois de "
                            + espera + " s. Se for intencional, tente de novo em " + espera + " s.";
            notificador.notificar(TipoNotificacao.DUPLICIDADE, contaId, motivo);
            throw new BancoException.Duplicidade(motivo);
        }
        return chave;
    }

    private void analisarFraude(Conta conta, BigDecimal valor) {
        fraude.analisar(conta.getId(), valor).ifPresent(motivo ->
                notificador.notificar(TipoNotificacao.FRAUDE_SUSPEITA, conta.getId(), "Atividade incomum na conta: " + motivo + ". Confira se foi você; se não reconhece, peça o bloqueio da conta ao administrador."));
    }

    private void aposOperacao(Conta conta) {
        BigDecimal saldo = conta.getSaldo();
        if (saldo.signum() < 0) {
            BigDecimal limite = conta.limiteChequeEspecial();
            notificador.notificar(TipoNotificacao.SALDO_BAIXO, conta.getId(), "Você está usando o cheque especial: saldo de "
                    + Dinheiro.formatar(saldo) + ", restam " + Dinheiro.formatar(limite.add(saldo)) + " do limite de " + Dinheiro.formatar(limite)
                    + ". Sobre o valor usado incide tarifa de "
                    + Configuracao.TARIFA_CREDITO_PERCENTUAL.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString()
                    + "%. Um depósito de " + Dinheiro.formatar(saldo.negate()) + " zera o saldo.");
        } else if (saldo.compareTo(Configuracao.SALDO_BAIXO) < 0) {
            notificador.notificar(TipoNotificacao.SALDO_BAIXO, conta.getId(), "Saldo baixo: " + Dinheiro.formatar(saldo)
                    + " (abaixo de " + Dinheiro.formatar(Configuracao.SALDO_BAIXO) + ")."
                    + (conta.limiteChequeEspecial().signum() > 0 ? " Um depósito evita o uso do cheque especial, que cobra tarifa." : ""));
        }
        planejamento.aposOperacao(conta);
    }

    private static void exigirValor(BigDecimal valor) {
        if (valor == null) throw new BancoException.OperacaoInvalida("Informe o valor da operação.");
    }

    private static void exigirSenhaNumerica(String senha, String nome) {
        if (senha == null || !senha.matches("\\d{4,8}")) {
            throw new BancoException.OperacaoInvalida(nome + " deve ter de 4 a 8 dígitos, só números"
                    + (senha == null || senha.isEmpty() ? "." : " (você digitou " + senha.length() + (senha.matches("\\d+") ? " dígitos)." : " caracteres, e há letras ou símbolos).")));
        }
    }
}
