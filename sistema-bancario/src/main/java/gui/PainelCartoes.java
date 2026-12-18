package gui;

import app.Aplicacao;
import domain.CartaoVirtual;
import domain.Conta;
import domain.DadosCartao;
import domain.StatusCartao;
import gui.ds.Alternador;
import gui.ds.Avisos;
import gui.ds.BarraProgresso;
import gui.ds.Botao;
import gui.ds.Cartao;
import gui.ds.CampoTexto;
import gui.ds.CampoValor;
import gui.ds.CartaoVisual;
import gui.ds.Chip;
import gui.ds.EstadoVazio;
import gui.ds.Icones;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import util.Dinheiro;

/** Cartões virtuais da conta: criar, bloquear, limite, ver dados (com senha), compra simulada e cancelar. */
class PainelCartoes extends JPanel implements Atualizavel {
    private final Aplicacao app;
    private final Conta conta;
    private final Runnable aposOperacao;
    private final JPanel lista = new JPanel();
    private final CampoTexto apelido = new CampoTexto("Apelido do cartão (ex.: Compras online)", Icones.Nome.CARTAO);
    private final CampoValor limite = new CampoValor();
    private final JPanel cartaoNovo;
    private String titular = "";

    PainelCartoes(Aplicacao app, Conta conta, Runnable aposOperacao) {
        super(new BorderLayout());
        this.app = app;
        this.conta = conta;
        this.aposOperacao = aposOperacao;
        setOpaque(false);
        try {
            titular = app.banco.obterCliente(conta.getClienteId()).getNome();
        } catch (RuntimeException e) {
            titular = "Titular";
        }

        PainelPagina pagina = new PainelPagina(null);
        pagina.setLayout(new BoxLayout(pagina, BoxLayout.Y_AXIS));
        pagina.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 12));
        cartaoNovo = montarNovo();
        pagina.add(cartaoNovo);
        pagina.add(Box.createVerticalStrut(Tokens.ESP_4));
        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        pagina.add(lista);
        add(pagina.rolagem(), BorderLayout.CENTER);
        atualizar();
    }

    private JPanel montarNovo() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new java.awt.Insets(0, 0, 0, Tokens.ESP_2);
        c.weightx = 1;
        p.add(apelido, c);
        c.weightx = 0;
        limite.setPreferredSize(new java.awt.Dimension(170, limite.getPreferredSize().height));
        p.add(limite, c);
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        p.add(Botao.primario("Criar cartão", this::criar), c);
        apelido.campo().addActionListener(e -> criar());
        JPanel c1 = new JPanel(new BorderLayout(0, Tokens.ESP_2));
        c1.setOpaque(false);
        c1.add(Textos.suave("Até 5 cartões por conta corrente. Limite mensal de R$ 50,00 a R$ 10.000,00 (vazio = R$ 1.000,00)."), BorderLayout.NORTH);
        c1.add(p, BorderLayout.CENTER);
        return new Cartao("Novo cartão").comConteudo(c1);
    }

    @Override public void atualizar() {
        Ui.executar(this, () -> app.cartoes.cartoesDaConta(conta.getId()), this::mostrar, causa -> { });
    }

    private void mostrar(List<CartaoVirtual> cartoes) {
        lista.removeAll();
        if (cartoes.isEmpty()) {
            lista.add(new Cartao().comConteudo(new EstadoVazio(Icones.Nome.CARTAO, "Você ainda não tem cartões",
                    conta.tipo().equals("CORRENTE") ? "Crie um cartão virtual acima para comprar online."
                            : "Cartões virtuais só existem em conta corrente. Abra uma em Minhas contas.", null)));
        }
        for (CartaoVirtual c : cartoes) {
            lista.add(linha(c));
            lista.add(Box.createVerticalStrut(Tokens.ESP_4));
        }
        lista.revalidate();
        lista.repaint();
    }

    private JComponent linha(CartaoVirtual c) {
        CartaoVisual visual = new CartaoVisual(c.apelido(), c.numeroMascarado(), c.validadeFormatada(), titular);
        visual.bloqueado(c.status() == StatusCartao.BLOQUEADO);
        visual.cancelado(c.status() == StatusCartao.CANCELADO);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JPanel titulo = new JPanel(new FlowLayout(FlowLayout.LEFT, Tokens.ESP_2, 0));
        titulo.setOpaque(false);
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        titulo.add(Textos.subtitulo(c.apelido()));
        titulo.add(new Chip(c.status().rotulo(), switch (c.status()) {
            case ATIVO -> Chip.Tipo.SUCESSO;
            case BLOQUEADO -> Chip.Tipo.AVISO;
            case CANCELADO -> Chip.Tipo.ERRO;
        }));
        info.add(titulo);
        info.add(Box.createVerticalStrut(Tokens.ESP_2));
        info.add(alinhar(Textos.suave("Gasto no mês: " + Dinheiro.formatar(c.gastoNoMes()) + " de " + Dinheiro.formatar(c.limiteMensal())
                + "  ·  disponível " + Dinheiro.formatar(c.disponivelNoMes()))));
        BarraProgresso barra = new BarraProgresso();
        double uso = c.limiteMensal().signum() == 0 ? 0 : c.gastoNoMes().doubleValue() / c.limiteMensal().doubleValue();
        barra.valor(uso);
        barra.cor(uso >= 1 ? Tokens.erro() : uso >= 0.8 ? Tokens.aviso() : Tokens.primaria());
        barra.setPreferredSize(new java.awt.Dimension(10, 10));
        barra.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 10));
        barra.setAlignmentX(LEFT_ALIGNMENT);
        info.add(Box.createVerticalStrut(Tokens.ESP_2));
        info.add(barra);
        info.add(Box.createVerticalStrut(Tokens.ESP_3));

        if (c.status() != StatusCartao.CANCELADO) {
            JPanel bloqueio = new JPanel(new FlowLayout(FlowLayout.LEFT, Tokens.ESP_2, 0));
            bloqueio.setOpaque(false);
            bloqueio.setAlignmentX(LEFT_ALIGNMENT);
            Alternador alt = new Alternador(c.status() == StatusCartao.BLOQUEADO, bloquear -> alternarBloqueio(c, bloquear));
            bloqueio.add(alt);
            bloqueio.add(Textos.corpo("Bloquear temporariamente"));
            info.add(bloqueio);
            info.add(Box.createVerticalStrut(Tokens.ESP_3));
            PainelFluxo botoes = new PainelFluxo(FlowLayout.LEFT, Tokens.ESP_2, Tokens.ESP_2);
            botoes.setAlignmentX(LEFT_ALIGNMENT);
            botoes.add(Botao.secundario("Ver dados", () -> verDados(c)).comIcone(Icones.Nome.OLHO));
            botoes.add(Botao.secundario("Alterar limite", () -> alterarLimite(c)));
            Botao compra = Botao.secundario("Compra simulada", () -> comprar(c)).comIcone(Icones.Nome.COMPRA);
            compra.setEnabled(c.status() == StatusCartao.ATIVO);
            if (c.status() != StatusCartao.ATIVO) compra.setToolTipText("Desbloqueie o cartão para fazer compras.");
            botoes.add(compra);
            botoes.add(Botao.perigo("Cancelar cartão", () -> cancelar(c)));
            info.add(botoes);
        } else {
            info.add(alinhar(Textos.suave("Cartão cancelado de forma definitiva. Crie um novo se precisar.")));
        }

        JPanel conteudo = new JPanel(new BorderLayout(Tokens.ESP_5, 0));
        conteudo.setOpaque(false);
        JPanel esq = new JPanel(new GridBagLayout());
        esq.setOpaque(false);
        esq.add(visual);
        conteudo.add(esq, BorderLayout.WEST);
        conteudo.add(info, BorderLayout.CENTER);
        return new Cartao().comConteudo(conteudo);
    }

    private static JComponent alinhar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    // ------------------------------------------------------------------ ações

    private void criar() {
        String nome = apelido.texto().trim();
        if (nome.isEmpty()) {
            apelido.erro("Dê um apelido ao cartão (ex.: Compras online).");
            return;
        }
        apelido.erro(null);
        BigDecimal lim = limite.valor();
        Ui.executar(this, () -> app.cartoes.criar(conta.getId(), nome, lim), novo -> {
            apelido.texto("");
            limite.valor(null);
            Avisos.mostrar(this, "Cartão criado", novo.apelido() + " " + novo.numeroMascarado() + ", limite " + Dinheiro.formatar(novo.limiteMensal()) + ".", Avisos.Tipo.SUCESSO);
            atualizar();
        }, causa -> apelido.erro(Ui.mensagem(causa)));
    }

    private void alternarBloqueio(CartaoVirtual c, boolean bloquear) {
        Ui.executar(this, () -> bloquear ? app.cartoes.bloquear(c.id()) : app.cartoes.desbloquear(c.id()), novo -> {
            Avisos.mostrar(this, bloquear ? "Cartão bloqueado" : "Cartão desbloqueado", c.apelido() + " " + c.numeroMascarado(),
                    bloquear ? Avisos.Tipo.AVISO : Avisos.Tipo.SUCESSO);
            atualizar();
        }, causa -> {
            Ui.erro(this, Ui.mensagem(causa));
            atualizar();
        });
    }

    private void verDados(CartaoVirtual c) {
        String senha = Ui.pedirSenha(this, "Digite a senha de transação para ver o número completo e o CVV de " + c.apelido() + ":");
        if (senha == null) return;
        Ui.executar(this, () -> app.cartoes.revelarDados(c.id(), senha), d -> exibir(c, d), causa -> Ui.erro(this, Ui.mensagem(causa)));
    }

    private void alterarLimite(CartaoVirtual c) {
        CampoValor novo = new CampoValor();
        novo.valor(c.limiteMensal());
        if (!dialogo("Alterar limite de " + c.apelido(), "Novo limite mensal (R$ 50,00 a R$ 10.000,00)", novo)) return;
        BigDecimal v = novo.valor();
        Ui.executar(this, () -> app.cartoes.alterarLimite(c.id(), v), r -> {
            Avisos.mostrar(this, "Limite alterado", c.apelido() + ": " + Dinheiro.formatar(r.limiteMensal()) + " por mês.", Avisos.Tipo.SUCESSO);
            atualizar();
        }, causa -> Ui.erro(this, Ui.mensagem(causa)));
    }

    private void comprar(CartaoVirtual c) {
        CampoTexto loja = new CampoTexto("Estabelecimento (ex.: Livraria Central)");
        CampoValor valor = new CampoValor();
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new java.awt.Insets(2, 0, 2, 0);
        p.add(Textos.legenda("Estabelecimento"), g);
        p.add(loja, g);
        p.add(Textos.legenda("Valor"), g);
        p.add(valor, g);
        p.add(Textos.suave("Disponível no cartão: " + Dinheiro.formatar(c.disponivelNoMes())), g);
        if (!dialogo("Compra simulada em " + c.apelido(), p)) return;
        BigDecimal v = valor.valor();
        String nome = loja.texto().trim();
        Ui.executar(this, () -> app.cartoes.comprar(c.id(), v, nome.isEmpty() ? "Compra simulada" : nome), t -> {
            Avisos.mostrar(this, "Compra aprovada", Dinheiro.formatar(v) + " em " + (nome.isEmpty() ? "compra simulada" : nome) + ".", Avisos.Tipo.SUCESSO);
            atualizar();
            aposOperacao.run();
            DialogoComprovante.mostrar(this, app, t.protocolo());
        }, causa -> Ui.erro(this, Ui.mensagem(causa)));
    }

    private void cancelar(CartaoVirtual c) {
        if (!Ui.confirmar(this, "Cancelar o cartão " + c.apelido() + " (" + c.numeroMascarado() + ")?\n"
                + "O cancelamento é DEFINITIVO: o cartão não poderá ser reativado. Para bloquear só por um tempo, use o bloqueio.")) return;
        Ui.executar(this, () -> app.cartoes.cancelar(c.id()), r -> {
            Avisos.mostrar(this, "Cartão cancelado", c.apelido() + " " + c.numeroMascarado(), Avisos.Tipo.AVISO);
            atualizar();
        }, causa -> Ui.erro(this, Ui.mensagem(causa)));
    }

    private boolean dialogo(String titulo, String rotulo, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, Tokens.ESP_2));
        p.setOpaque(false);
        p.add(Textos.legenda(rotulo), BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        return dialogo(titulo, p);
    }

    private boolean dialogo(String titulo, JComponent conteudo) {
        return JOptionPane.showConfirmDialog(this, conteudo, titulo, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** Mostra número completo, CVV e validade (já validados pela senha). */
    private void exibir(CartaoVirtual c, DadosCartao d) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new java.awt.Insets(2, 0, 2, 0);
        p.add(Textos.legenda("Número"), g);
        p.add(Textos.titulo(d.numeroFormatado()), g);
        p.add(Textos.legenda("Validade   ·   CVV"), g);
        p.add(Textos.titulo(d.validade() + "   ·   " + d.cvv()), g);
        p.add(Textos.suave("Não compartilhe estes dados. Este cartão é fictício."), g);
        JOptionPane.showMessageDialog(this, p, "Dados de " + c.apelido(), JOptionPane.PLAIN_MESSAGE);
    }
}
