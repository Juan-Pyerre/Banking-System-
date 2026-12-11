package servico;

import domain.BancoException;
import domain.Comprovante;
import domain.Comprovante.Linha;
import domain.Conta;
import domain.TipoTransacao;
import domain.Transacao;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import util.Dinheiro;

/** Monta o comprovante de qualquer transação (Q8). */
public class ComprovanteService {
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Pattern CHAVE_E_MENSAGEM = Pattern.compile("\\(chave (.*?)\\)(?: — (.*))?$");
    private static final Pattern MENSAGEM_RECEBIDA = Pattern.compile(" — (.*)$");

    private final BancoService banco;

    public ComprovanteService(BancoService banco) { this.banco = banco; }

    public Comprovante gerar(String protocolo) {
        if (protocolo == null || protocolo.isBlank()) {
            throw new BancoException.OperacaoInvalida("Selecione uma transação (ou informe o protocolo) para gerar o comprovante.");
        }
        String chave = protocolo.trim();
        Transacao t = banco.buscarTransacao(chave).orElseThrow(() -> new BancoException.OperacaoInvalida(
                "Não encontrei nenhuma transação com o protocolo \"" + chave + "\". Confira se copiou o código inteiro."));
        Conta conta = banco.obterConta(t.contaId());
        BigDecimal tarifa = banco.tarifaDe(t.protocolo()).map(Transacao::valor).orElse(BigDecimal.ZERO);

        List<Linha> d = new ArrayList<>();
        d.add(new Linha("Tipo", t.tipo().rotulo()));
        String proprio = rotuloConta(conta, false);
        boolean pix = t.tipo() == TipoTransacao.PIX_ENVIADO || t.tipo() == TipoTransacao.PIX_RECEBIDO;
        String outra = t.contaRelacionadaId() == null ? null : rotuloConta(banco.obterConta(t.contaRelacionadaId()), true);
        switch (t.tipo()) {
            case PIX_ENVIADO, TRANSFERENCIA_ENVIADA -> {
                d.add(new Linha("Origem", proprio));
                if (outra != null) d.add(new Linha("Destino", outra));
            }
            case PIX_RECEBIDO, TRANSFERENCIA_RECEBIDA -> {
                if (outra != null) d.add(new Linha("Origem", outra));
                d.add(new Linha("Destino", proprio));
            }
            default -> {
                d.add(new Linha("Conta", proprio));
                if (outra != null) d.add(new Linha("Conta relacionada", outra));
            }
        }
        if (pix) {
            String mensagem = null;
            if (t.tipo() == TipoTransacao.PIX_ENVIADO) {
                Matcher m = CHAVE_E_MENSAGEM.matcher(t.descricao());
                if (m.find()) {
                    d.add(new Linha("Chave Pix", m.group(1)));
                    mensagem = m.group(2);
                }
            } else {
                Matcher m = MENSAGEM_RECEBIDA.matcher(t.descricao());
                if (m.find()) mensagem = m.group(1);
            }
            if (mensagem != null && !mensagem.isBlank()) d.add(new Linha("Mensagem", mensagem));
        } else {
            d.add(new Linha("Descrição", t.descricao()));
        }
        if (tarifa.signum() > 0) d.add(new Linha("Tarifa cobrada", Dinheiro.formatar(tarifa)));
        d.add(new Linha("Saldo após a operação", Dinheiro.formatar(saldoApos(t, conta))));

        String titulo = "Comprovante de " + (pix ? t.tipo().rotulo() : t.tipo().rotulo().toLowerCase());
        return new Comprovante(t.protocolo(), titulo, t.dataHora(), t.valor(), tarifa, List.copyOf(d), autenticacao(t));
    }

    /** Texto pronto para TXT ou área de texto. */
    public String comoTexto(Comprovante c) {
        List<String[]> linhas = new ArrayList<>();
        linhas.add(new String[] {"Protocolo", c.protocolo()});
        linhas.add(new String[] {"Data e hora", c.dataHora().format(DATA_HORA)});
        linhas.add(new String[] {"Valor", Dinheiro.formatar(c.valor())});
        if (c.tarifa().signum() > 0) linhas.add(new String[] {"Tarifa", Dinheiro.formatar(c.tarifa())});
        for (Linha l : c.detalhes()) linhas.add(new String[] {l.rotulo(), l.valor()});
        linhas.add(new String[] {"Autenticação", c.autenticacao()});
        int largura = linhas.stream().mapToInt(l -> l[0].length()).max().orElse(0);
        String barra = "=".repeat(52);
        StringBuilder sb = new StringBuilder();
        sb.append(barra).append('\n').append("JY BANK").append('\n').append(c.titulo()).append('\n').append(barra).append('\n');
        for (String[] l : linhas) sb.append(String.format("%-" + largura + "s : %s%n", l[0], l[1]));
        sb.append(barra).append('\n');
        return sb.toString();
    }

    // ------------------------------------------------------------------ internos

    private String rotuloConta(Conta conta, boolean mascarar) {
        String nome = banco.obterCliente(conta.getClienteId()).getNome();
        return (mascarar ? PixService.mascararNome(nome) : nome) + " — Conta #" + conta.getId();
    }

    /** Saldo logo depois da operação: saldo atual menos o que aconteceu depois (a tarifa da própria operação conta junto). */
    private BigDecimal saldoApos(Transacao t, Conta conta) {
        List<Transacao> extrato = banco.extrato(conta.getId(), null);
        int pos = -1;
        for (int i = 0; i < extrato.size(); i++) {
            if (extrato.get(i).protocolo().equals(t.protocolo())) { pos = i; break; }
        }
        BigDecimal saldo = conta.getSaldo();
        for (int i = pos + 1; i < extrato.size() && pos >= 0; i++) {
            Transacao depois = extrato.get(i);
            boolean tarifaDaOperacao = depois.tipo() == TipoTransacao.TARIFA && t.protocolo().equals(depois.protocoloRelacionado());
            if (!tarifaDaOperacao) saldo = saldo.subtract(depois.valorComSinal());
        }
        return saldo;
    }

    /** 16 primeiros caracteres hex (maiúsculos) do SHA-256 dos dados da transação. */
    static String autenticacao(Transacao t) {
        String dados = t.protocolo() + "|" + t.contaId() + "|" + t.tipo() + "|" + t.valor().toPlainString() + "|" + t.dataHora();
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(dados.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(String.format("%02X", hash[i]));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
