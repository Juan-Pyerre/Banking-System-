package servico;

import domain.BancoException;
import java.time.Duration;
import java.time.Instant;
import persistence.ConfiguracaoRepository;
import seguranca.Credencial;

/**
 * Acesso do perfil Administrador. A senha é definida no primeiro acesso e guardada como hash com salt (nunca em texto).
 * Depois de {@link #MAX_TENTATIVAS} erros seguidos o acesso fica bloqueado por {@link #BLOQUEIO}.
 */
public class AdminService {
    public static final int MAX_TENTATIVAS = 5;
    public static final Duration BLOQUEIO = Duration.ofSeconds(30);
    public static final int TAMANHO_MINIMO = 6;

    private static final String HASH = "admin.hash";
    private static final String SALT = "admin.salt";

    private final ConfiguracaoRepository config;
    private int falhas;
    private Instant bloqueadoAte = Instant.MIN;

    public AdminService(ConfiguracaoRepository config) { this.config = config; }

    public boolean temSenha() { return config.ler(HASH).isPresent() && config.ler(SALT).isPresent(); }

    /** Primeiro acesso: define a senha do administrador. */
    public synchronized void definirSenha(String senha, String confirmacao) {
        if (temSenha()) {
            throw new BancoException.OperacaoInvalida("A senha do administrador já foi definida. Para trocá-la, entre como administrador e use Configurações.");
        }
        gravarNova(senha, confirmacao);
    }

    public synchronized void autenticar(String senha) {
        if (!temSenha()) {
            throw new BancoException.Autenticacao("Ainda não há senha de administrador. Defina uma no primeiro acesso.");
        }
        long segundos = Duration.between(Instant.now(), bloqueadoAte).toSeconds() + 1;
        if (segundos > 0 && Instant.now().isBefore(bloqueadoAte)) {
            throw new BancoException.Autenticacao("Acesso do administrador bloqueado temporariamente por excesso de tentativas. Tente de novo em "
                    + segundos + " s.");
        }
        Credencial c = Credencial.restaurar(config.ler(SALT).orElseThrow(), config.ler(HASH).orElseThrow());
        if (c.confere(senha)) {
            falhas = 0;
            return;
        }
        falhas++;
        if (falhas >= MAX_TENTATIVAS) {
            falhas = 0;
            bloqueadoAte = Instant.now().plus(BLOQUEIO);
            throw new BancoException.Autenticacao("Senha incorreta " + MAX_TENTATIVAS + " vezes seguidas: o acesso do administrador foi bloqueado por "
                    + BLOQUEIO.toSeconds() + " segundos.");
        }
        int restantes = MAX_TENTATIVAS - falhas;
        throw new BancoException.Autenticacao("Senha de administrador incorreta. Restam " + restantes + " tentativa" + (restantes == 1 ? "" : "s")
                + " antes de um bloqueio temporário de " + BLOQUEIO.toSeconds() + " segundos.");
    }

    public synchronized void alterarSenha(String atual, String nova, String confirmacao) {
        autenticar(atual);
        gravarNova(nova, confirmacao);
    }

    private void gravarNova(String senha, String confirmacao) {
        if (senha == null || senha.length() < TAMANHO_MINIMO) {
            throw new BancoException.OperacaoInvalida("A senha do administrador precisa ter pelo menos " + TAMANHO_MINIMO + " caracteres"
                    + (senha == null || senha.isEmpty() ? "." : " (você digitou " + senha.length() + ")."));
        }
        if (!senha.equals(confirmacao)) {
            throw new BancoException.OperacaoInvalida("A confirmação não confere com a senha digitada. Digite as duas iguais.");
        }
        Credencial c = Credencial.criar(senha);
        config.gravar(SALT, c.getSalt());
        config.gravar(HASH, c.getHash());
    }
}
