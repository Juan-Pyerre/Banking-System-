# 02 — Back: entidades, serviços e banco (contrato 0.1.0)

Dono: **jybank-back**. Front e App usam só o que está aqui (mais a API que já existe em `BancoService`,
`PlanejamentoService`, `Conta`, `Transacao` etc.). Todos os erros de regra são `BancoException.OperacaoInvalida`
(ou as subclasses que já existem), com mensagem específica (Q12). Todos os serviços são thread-safe.

## Ligação em `app.Aplicacao` (campos novos, públicos e finais)
```java
public final PixService pix;
public final CartaoService cartoes;
public final DashboardService dashboard;
public final ComprovanteService comprovantes;
```

## `domain.TipoTransacao` — tipos novos
```java
PIX_ENVIADO(false, "Pix enviado"),
PIX_RECEBIDO(true, "Pix recebido"),
COMPRA_CARTAO(false, "Compra no cartão")
```
- `ehGasto()` passa a incluir `PIX_ENVIADO` e `COMPRA_CARTAO`.
- Estorno: `PIX_ENVIADO`/`PIX_RECEBIDO` se comportam como `TRANSFERENCIA_ENVIADA`/`RECEBIDA`;
  `COMPRA_CARTAO` como `SAQUE` (devolve o valor). Atualizar todos os `switch` (inclusive `app/MenuPrincipal`).
- Pix liga as duas pernas igual à transferência (`contaRelacionadaId` + `protocoloRelacionado`).

## Pix — `domain` + `servico.PixService`
```java
public enum TipoChavePix { CPF, EMAIL, CELULAR, ALEATORIA; public String rotulo(); }   // "CPF", "E-mail", "Celular", "Chave aleatória"

public record ChavePix(int id, int contaId, TipoChavePix tipo, String valor, LocalDateTime criadaEm) {
    public String valorFormatado();   // CPF 123.456.789-09, celular (11) 98765-4321, e-mail e aleatória como estão
}

public record DestinoPix(ChavePix chave, int contaId, String nomeMascarado, String tipoConta) { }
// nomeMascarado: primeiro nome + inicial do sobrenome + " ••••"  ex.: "Maria S. ••••"; tipoConta: "Conta corrente"/"Conta poupança"

public record ResultadoPix(Transacao enviada, DestinoPix destino, String mensagem) { }

public class PixService {
    public ChavePix cadastrarChave(int contaId, TipoChavePix tipo, String valor); // ALEATORIA ignora 'valor' (pode ser null)
    public List<ChavePix> chavesDaConta(int contaId);                             // ordem de criação
    public void removerChave(int contaId, String valor);                          // aceita valor formatado ou não
    public DestinoPix consultarChave(String chave);                               // aceita CPF/celular com ou sem máscara
    public ResultadoPix enviar(int origemId, String chave, BigDecimal valor, String senhaTransacao, String mensagem);
    // senhaTransacao pode ser null quando banco.exigeSenhaReforcada(valor) for false
}
```
Regras em Q4. Cadastro de chave só em conta ATIVA.

## Cartões virtuais — `domain` + `servico.CartaoService`
```java
public enum StatusCartao { ATIVO, BLOQUEADO, CANCELADO; public String rotulo(); }  // "Ativo", "Bloqueado", "Cancelado"

public record CartaoVirtual(int id, int contaId, String apelido, String final4, YearMonth validade,
                            BigDecimal limiteMensal, BigDecimal gastoNoMes, StatusCartao status, LocalDateTime criadoEm) {
    public String numeroMascarado();      // "•••• •••• •••• 1234"
    public String validadeFormatada();    // "12/31"
    public BigDecimal disponivelNoMes();  // limite - gasto (mínimo 0)
}

public record DadosCartao(String numeroCompleto, String numeroFormatado /* "5399 1234 5678 9012" */, String cvv, String validade) { }

public class CartaoService {
    public CartaoVirtual criar(int contaId, String apelido, BigDecimal limiteMensal); // limite null = padrão R$ 1.000,00
    public List<CartaoVirtual> cartoesDaConta(int contaId);   // inclui cancelados, ativos primeiro
    public CartaoVirtual obter(int cartaoId);
    public CartaoVirtual bloquear(int cartaoId);
    public CartaoVirtual desbloquear(int cartaoId);
    public CartaoVirtual cancelar(int cartaoId);              // definitivo
    public CartaoVirtual alterarLimite(int cartaoId, BigDecimal novoLimite);
    public DadosCartao revelarDados(int cartaoId, String senhaTransacao);  // senha sempre exigida
    public Transacao comprar(int cartaoId, BigDecimal valor, String estabelecimento); // compra simulada
}
```
Regras em Q5. `gastoNoMes` = soma das compras do cartão no mês corrente (menos estornos).

## Dashboard — `servico.DashboardService`
> 0.1.1: os três records abaixo são classes de nível superior no pacote `servico` (`servico.GastoCategoria` etc.).
```java
public record GastoCategoria(TipoTransacao categoria, BigDecimal total, int quantidade) { }
public record SaldoDoDia(LocalDate dia, BigDecimal saldo) { }
public record ResumoMes(YearMonth mes, BigDecimal entradas, BigDecimal saidas, BigDecimal resultado, int operacoes) { }

public class DashboardService {
    public List<GastoCategoria> gastosPorCategoria(int contaId, YearMonth mes); // só categorias com total > 0, maior primeiro
    public List<SaldoDoDia> evolucaoSaldo(int contaId, int dias);             // um ponto por dia, do mais antigo ao hoje (inclusive)
    public ResumoMes resumoDoMes(int contaId, YearMonth mes);                  // estornos entram como entrada/saída
    public List<Transacao> ultimasTransacoes(int contaId, int quantidade);     // mais recente primeiro
}
```
Categorias de gasto em Q6 (estornos não são gasto).

## Comprovante — `domain.Comprovante`, `servico.ComprovanteService`, `arquivo.ExportadorComprovante`
```java
public record Comprovante(String protocolo, String titulo /* ex.: "Comprovante de Pix enviado" */, LocalDateTime dataHora,
                          BigDecimal valor, BigDecimal tarifa /* ZERO se não houve */,
                          List<Linha> detalhes /* origem, destino, chave, mensagem, saldo após… na ordem de exibição */,
                          String autenticacao /* 16 hex */) {
    public record Linha(String rotulo, String valor) { }
}

public class ComprovanteService {
    public Comprovante gerar(String protocolo);           // qualquer transação; erro específico se não existir
    public String comoTexto(Comprovante c);               // texto pronto para TXT / área de texto
}

public final class ExportadorComprovante {
    public static Path exportarTxt(Comprovante c, Path pasta) throws IOException;
    public static Path exportarPdf(Comprovante c, Path pasta) throws IOException;  // PDF 1.4 escrito à mão, com acentos
}
```
Pasta padrão: `Path.of(Configuracao.PASTA_EXPORTACAO)`. Nome do arquivo em Q8.

## Sessão — `config.Configuracao` + `servico.SessaoCliente`
```java
// Configuracao
public static final int SESSAO_INATIVIDADE_MINUTOS = 5;
public static final int SESSAO_AVISO_SEGUNDOS = 30;

// servico
public class SessaoCliente {
    public SessaoCliente();                                  // usa Configuracao e o relógio do sistema
    public SessaoCliente(Duration limite, Duration aviso, java.time.Clock relogio);  // para testes
    public void registrarAtividade();
    public boolean expirou();
    public boolean emAviso();          // faltam <= aviso e ainda não expirou
    public Duration restante();        // nunca negativo
    public Duration limite();
    public String mensagemExpirada();  // texto de Q7, com os minutos reais
}
```

## Banco (`schema.sql`, sempre `CREATE … IF NOT EXISTS`)
- `chave_pix(id PK identity, conta_id FK conta, tipo VARCHAR(12), valor VARCHAR(80) UNIQUE, criada_em TIMESTAMP)`
- `cartao_virtual(id PK identity, conta_id FK conta, apelido VARCHAR(40), numero VARCHAR(16), cvv VARCHAR(3),
  validade VARCHAR(7), limite_mensal DECIMAL(19,2), status VARCHAR(12), criado_em TIMESTAMP)`
- Compras no cartão: a transação `COMPRA_CARTAO` guarda o cartão na descrição **e** numa coluna nova
  `transacao.cartao_id INT NULL` (adicionar com `ALTER TABLE transacao ADD COLUMN IF NOT EXISTS cartao_id INT`).
- Repositórios novos em `persistence` (`ChavePixRepository`, `CartaoRepository`).

## Testes obrigatórios (JUnit 5, banco H2 em memória como os atuais)
`PixServiceTest`, `CartaoServiceTest`, `DashboardServiceTest`, `ComprovanteTest` (inclui exportar TXT/PDF numa
pasta temporária e conferir cabeçalho `%PDF-1.4`), `SessaoClienteTest` (com `Clock` fixo). Os 44 testes atuais
continuam passando.
