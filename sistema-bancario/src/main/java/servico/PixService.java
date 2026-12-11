package servico;

import config.Configuracao;
import domain.BancoException;
import domain.ChavePix;
import domain.Conta;
import domain.DestinoPix;
import domain.ResultadoPix;
import domain.StatusConta;
import domain.TipoChavePix;
import domain.Transacao;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import persistence.ChavePixRepository;
import util.Dinheiro;

/** Chaves Pix e transferência por chave (Q4). Thread-safe. */
public class PixService {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+$");
    private static final Pattern UUID_PADRAO = Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Pattern SO_NUMERO_E_MASCARA = Pattern.compile("^[+\\d().\\-\\s]+$");

    private final BancoService banco;
    private final ChavePixRepository chaves;
    private final Object trava = new Object();

    public PixService(BancoService banco, ChavePixRepository chaves) {
        this.banco = banco;
        this.chaves = chaves;
    }

    // ------------------------------------------------------------------ chaves

    /** @param valor ignorado para ALEATORIA (pode ser null) */
    public ChavePix cadastrarChave(int contaId, TipoChavePix tipo, String valor) {
        if (tipo == null) throw new BancoException.OperacaoInvalida("Escolha o tipo da chave Pix: CPF, e-mail, celular ou chave aleatória.");
        Conta conta = banco.obterConta(contaId);
        if (conta.getStatus() != StatusConta.ATIVA) {
            throw new BancoException.ContaIndisponivel("A conta #" + contaId + " está "
                    + (conta.getStatus() == StatusConta.BLOQUEADA ? "bloqueada" : "encerrada")
                    + " e não pode cadastrar chaves Pix. Só contas ativas têm Pix.");
        }
        String normalizado = tipo == TipoChavePix.ALEATORIA ? UUID.randomUUID().toString() : normalizar(tipo, valor);
        synchronized (trava) {
            int atuais = chaves.listarPorConta(contaId).size();
            if (atuais >= Configuracao.PIX_MAX_CHAVES) {
                throw new BancoException.OperacaoInvalida("A conta #" + contaId + " já tem " + atuais + " chaves Pix, que é o máximo ("
                        + Configuracao.PIX_MAX_CHAVES + "). Remova uma chave antes de cadastrar outra.");
            }
            Optional<ChavePix> criada = chaves.inserir(contaId, tipo, normalizado);
            if (criada.isPresent()) return criada.get();
            Optional<ChavePix> dona = chaves.buscarPorValor(normalizado);
            String formatada = ChavePix.formatar(tipo, normalizado);
            throw new BancoException.OperacaoInvalida(dona.isPresent() && dona.get().contaId() == contaId
                    ? "A chave " + formatada + " já está cadastrada nesta conta (#" + contaId + ")."
                    : "A chave " + formatada + " já está cadastrada em outra conta do banco. Cada chave Pix só pode pertencer a uma conta: use outra chave ou uma chave aleatória.");
        }
    }

    public List<ChavePix> chavesDaConta(int contaId) {
        banco.obterConta(contaId);
        return chaves.listarPorConta(contaId);
    }

    /** Aceita o valor formatado ou não (CPF com ou sem pontos, celular com ou sem máscara). */
    public void removerChave(int contaId, String valor) {
        banco.obterConta(contaId);
        synchronized (trava) {
            ChavePix achada = localizar(valor).orElse(null);
            if (achada == null || achada.contaId() != contaId) {
                throw new BancoException.OperacaoInvalida("A conta #" + contaId + " não tem a chave Pix \"" + (valor == null ? "" : valor.trim())
                        + "\". Confira a lista de chaves da conta.");
            }
            chaves.remover(achada.id());
        }
    }

    // ------------------------------------------------------------------ consulta e envio

    /** Mostra para quem o Pix iria, com o nome mascarado. */
    public DestinoPix consultarChave(String chave) {
        if (chave == null || chave.isBlank()) {
            throw new BancoException.OperacaoInvalida("Informe a chave Pix do destinatário (CPF, e-mail, celular ou chave aleatória).");
        }
        ChavePix achada = localizar(chave).orElseThrow(() -> new BancoException.OperacaoInvalida(
                "Não encontrei nenhuma conta com a chave Pix \"" + chave.trim() + "\". Confira a chave com quem vai receber e tente de novo."));
        Conta conta = banco.obterConta(achada.contaId());
        String nome = banco.obterCliente(conta.getClienteId()).getNome();
        return new DestinoPix(achada, conta.getId(), mascararNome(nome),
                conta.tipo().equals("POUPANCA") ? "Conta poupança" : "Conta corrente");
    }

    /** @param senhaTransacao pode ser null quando {@code banco.exigeSenhaReforcada(valor)} for false */
    public ResultadoPix enviar(int origemId, String chave, BigDecimal valor, String senhaTransacao, String mensagem) {
        if (valor == null) throw new BancoException.OperacaoInvalida("Informe o valor do Pix.");
        String msg = mensagem == null ? "" : mensagem.trim();
        if (msg.length() > Configuracao.PIX_MAX_MENSAGEM) {
            throw new BancoException.OperacaoInvalida("A mensagem do Pix aceita até " + Configuracao.PIX_MAX_MENSAGEM + " caracteres e a sua tem "
                    + msg.length() + ". Encurte em " + (msg.length() - Configuracao.PIX_MAX_MENSAGEM) + " caracteres.");
        }
        Conta origem = banco.obterConta(origemId);
        DestinoPix destino = consultarChave(chave);
        if (destino.contaId() == origemId) {
            throw new BancoException.OperacaoInvalida("Você não pode enviar Pix para a própria conta (#" + origemId
                    + "). Informe a chave de outra pessoa.");
        }
        String nomeOrigem = banco.obterCliente(origem.getClienteId()).getNome();
        String sufixo = msg.isEmpty() ? "" : " — " + msg;
        String enviada = "Pix para " + destino.nomeMascarado() + " (chave " + destino.chave().valorFormatado() + ")" + sufixo;
        String recebida = "Pix recebido de " + mascararNome(nomeOrigem) + sufixo;
        Transacao t = banco.transferirPix(origemId, destino.contaId(), valor, senhaTransacao, enviada, recebida);
        String texto = "Pix de " + Dinheiro.formatar(t.valor()) + " enviado para " + destino.nomeMascarado() + " (" + destino.tipoConta()
                + " #" + destino.contaId() + "). Seu novo saldo: " + Dinheiro.formatar(origem.getSaldo()) + ". O comprovante está no extrato.";
        return new ResultadoPix(t, destino, texto);
    }

    // ------------------------------------------------------------------ internos

    /** "Maria Souza Lima" vira "Maria L. ••••" (primeiro nome + inicial do último sobrenome). */
    public static String mascararNome(String nome) {
        String[] partes = nome == null ? new String[0] : nome.trim().split("\\s+");
        if (partes.length == 0 || partes[0].isEmpty()) return "Cliente ••••";
        if (partes.length == 1) return partes[0] + " ••••";
        String ultimo = partes[partes.length - 1];
        return partes[0] + " " + Character.toUpperCase(ultimo.charAt(0)) + ". ••••";
    }

    private Optional<ChavePix> localizar(String texto) {
        for (String candidata : candidatas(texto)) {
            Optional<ChavePix> achada = chaves.buscarPorValor(candidata);
            if (achada.isPresent()) return achada;
        }
        return Optional.empty();
    }

    /** Formas possíveis de a chave estar gravada. 11 dígitos podem ser CPF ou celular. */
    private static List<String> candidatas(String texto) {
        List<String> lista = new ArrayList<>();
        if (texto == null || texto.isBlank()) return lista;
        String t = texto.trim();
        if (t.contains("@")) {
            lista.add(t.toLowerCase());
        } else if (UUID_PADRAO.matcher(t).matches()) {
            lista.add(t.toLowerCase());
        } else if (SO_NUMERO_E_MASCARA.matcher(t).matches()) {
            String digitos = t.replaceAll("\\D", "");
            if (digitos.length() == 11) {
                lista.add(digitos);
                lista.add("+55" + digitos);
            } else if (digitos.length() == 13 && digitos.startsWith("55")) {
                lista.add("+" + digitos);
            }
        }
        if (lista.isEmpty()) lista.add(t);
        return lista;
    }

    private static String normalizar(TipoChavePix tipo, String valor) {
        String v = valor == null ? "" : valor.trim();
        if (v.isEmpty()) {
            throw new BancoException.OperacaoInvalida("Informe o valor da chave Pix (" + tipo.rotulo() + ").");
        }
        switch (tipo) {
            case CPF -> {
                String d = v.replaceAll("\\D", "");
                if (d.length() != 11) {
                    throw new BancoException.OperacaoInvalida("CPF inválido: precisa ter 11 dígitos e você informou " + d.length() + ". Confira o número.");
                }
                if (!cpfValido(d)) {
                    throw new BancoException.OperacaoInvalida("CPF inválido: os dígitos verificadores não conferem. Confira o número digitado.");
                }
                return d;
            }
            case EMAIL -> {
                if (v.length() > 77 || !EMAIL.matcher(v).matches()) {
                    throw new BancoException.OperacaoInvalida("E-mail inválido: use o formato nome@dominio.com (com @ e um domínio depois dele).");
                }
                return v.toLowerCase();
            }
            case CELULAR -> {
                String d = v.replaceAll("\\D", "");
                if (d.length() == 13 && d.startsWith("55")) d = d.substring(2);
                if (d.length() != 11) {
                    throw new BancoException.OperacaoInvalida("Celular inválido: informe DDD + 9 dígitos (11 números no total, ex.: (11) 98765-4321) e você informou " + d.length() + ".");
                }
                int ddd = Integer.parseInt(d.substring(0, 2));
                if (ddd < 11 || d.charAt(2) != '9') {
                    throw new BancoException.OperacaoInvalida("Celular inválido: o DDD deve ser de 11 a 99 e o número começa com 9 (ex.: (11) 98765-4321).");
                }
                return "+55" + d;
            }
            default -> throw new BancoException.OperacaoInvalida("Tipo de chave Pix não suportado.");
        }
    }

    static boolean cpfValido(String d) {
        if (d.chars().distinct().count() == 1) return false;
        for (int pos = 9; pos <= 10; pos++) {
            int soma = 0;
            for (int i = 0; i < pos; i++) soma += (d.charAt(i) - '0') * (pos + 1 - i);
            int dv = (soma * 10) % 11;
            if (dv == 10) dv = 0;
            if (dv != d.charAt(pos) - '0') return false;
        }
        return true;
    }
}
