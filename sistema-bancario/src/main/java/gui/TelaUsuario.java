package gui;

import app.Aplicacao;
import config.Configuracao;
import domain.Conta;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import servico.Mensagens;
import util.Dinheiro;

/**
 * Perfil Cliente: primeiro uma introdução de como as contas funcionam, depois a escolha entre abrir uma conta ou entrar.
 * O cliente só consegue criar e acessar contas.
 */
class TelaUsuario extends JPanel {
    private static final String INTRO = "intro", ESCOLHA = "escolha", CRIAR = "criar", CRIADA = "criada", ENTRAR = "entrar";

    private final Aplicacao app;
    private final Consumer<Conta> aoEntrar;
    private final Runnable aoVoltarAoInicio;
    private final CardLayout passos = new CardLayout();
    private final JPanel palco = new JPanel(passos);

    // abrir conta
    private final JTextField nome = new JTextField(22);
    private final JComboBox<String> tipo = new JComboBox<>(new String[] {"Conta corrente", "Conta poupança"});
    private final JTextField saldoInicial = new JTextField("0,00", 12);
    private final JPasswordField pin = new JPasswordField(12);
    private final JPasswordField pin2 = new JPasswordField(12);
    private final JPasswordField senha = new JPasswordField(12);
    private final JPasswordField senha2 = new JPasswordField(12);
    private final JLabel erroCriar = erro();
    // conta criada
    private final JLabel numeroCriado = new JLabel(" ");
    private final JLabel textoCriado = new JLabel(" ");
    private Conta contaCriada;
    private String pinDaContaCriada = "";
    // entrar
    private final JTextField numero = new JTextField(12);
    private final JPasswordField pinLogin = new JPasswordField(12);
    private final JLabel erroEntrar = erro();

    TelaUsuario(Aplicacao app, Consumer<Conta> aoEntrar, Runnable aoVoltarAoInicio) {
        this(app, aoEntrar, aoVoltarAoInicio, null);
    }

    /** @param avisoInicial se não for nulo, abre direto no acesso mostrando esse aviso (ex.: sessão expirada) */
    TelaUsuario(Aplicacao app, Consumer<Conta> aoEntrar, Runnable aoVoltarAoInicio, String avisoInicial) {
        super(new BorderLayout());
        this.app = app;
        this.aoEntrar = aoEntrar;
        this.aoVoltarAoInicio = aoVoltarAoInicio;
        setOpaque(false);
        palco.setOpaque(false);
        palco.add(centralizar(passoIntro()), INTRO);
        palco.add(centralizar(passoEscolha()), ESCOLHA);
        palco.add(centralizar(passoCriar()), CRIAR);
        palco.add(centralizar(passoCriada()), CRIADA);
        palco.add(centralizar(passoEntrar()), ENTRAR);
        add(palco, BorderLayout.CENTER);
        if (avisoInicial != null) {
            passos.show(palco, ENTRAR);
            erroEntrar.setText("<html><div style='width:360px'>" + avisoInicial + "</div></html>");
            addAncestorListener(new javax.swing.event.AncestorListener() {
                @Override public void ancestorAdded(javax.swing.event.AncestorEvent e) { numero.requestFocusInWindow(); }
                @Override public void ancestorRemoved(javax.swing.event.AncestorEvent e) { }
                @Override public void ancestorMoved(javax.swing.event.AncestorEvent e) { }
            });
        } else {
            passos.show(palco, INTRO);
        }
    }

    private static JLabel erro() {
        JLabel l = new JLabel(" ");
        l.setForeground(Ui.VERMELHO);
        l.setFont(Ui.fonte(Font.BOLD, 13));
        l.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static void mostrarErro(JLabel rotulo, Throwable causa) {
        rotulo.setText("<html><div style='width:360px'>" + Ui.mensagem(causa) + "</div></html>");
    }

    private static JPanel centralizar(JComponent c) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.add(c);
        return p;
    }

    private static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Ui.fonte(Font.BOLD, 26));
        l.setForeground(Ui.TEXTO);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JLabel subtitulo(String html) {
        JLabel l = new JLabel("<html><div style='width:700px'>" + html + "</div></html>");
        l.setFont(Ui.fonte(Font.PLAIN, 15));
        l.setForeground(Ui.TEXTO_SUAVE);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel linhaBotoes(JComponent... botoes) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setOpaque(false);
        for (JComponent b : botoes) p.add(b);
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private static JPanel coluna() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    // ================================================================== 1. introdução

    private JPanel passoIntro() {
        String tarifa = Configuracao.TARIFA_CREDITO_PERCENTUAL.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
        String rendimento = Configuracao.RENDIMENTO_POUPANCA_PERIODO.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
        JPanel grade = new JPanel(new GridLayout(2, 2, 18, 18));
        grade.setOpaque(false);
        grade.add(new CartaoInfo(IconeMarca.Tipo.CORRENTE, "Conta corrente",
                "Para o dia a dia. Se o saldo não cobrir uma saída, você pode usar o <b>cheque especial de "
                        + Dinheiro.formatar(Configuracao.LIMITE_CHEQUE_ESPECIAL_PADRAO) + "</b>; sobre a parte usada cobramos <b>tarifa de "
                        + tarifa + "</b>. Saques de até <b>" + Dinheiro.formatar(Configuracao.LIMITE_DIARIO_SAQUE_PADRAO) + " por dia</b>."));
        grade.add(new CartaoInfo(IconeMarca.Tipo.POUPANCA, "Conta poupança",
                "Para guardar dinheiro. <b>Rende " + rendimento + "</b> a cada ciclo do rendimento automático. Nunca fica negativa: "
                        + "não tem cheque especial nem tarifa."));
        grade.add(new CartaoInfo(IconeMarca.Tipo.SEGURANCA, "Segurança",
                "Você entra com o <b>número da conta e o PIN</b> (4 a 8 dígitos). Errou o PIN <b>" + Configuracao.MAX_TENTATIVAS_LOGIN
                        + " vezes</b>? A conta é bloqueada e só o administrador desbloqueia. Operações a partir de <b>"
                        + Dinheiro.formatar(Configuracao.LIMITE_VALOR_ALTO) + "</b> pedem também a <b>senha de transação</b>."));
        grade.add(new CartaoInfo(IconeMarca.Tipo.FERRAMENTAS, "O que você pode fazer",
                "Depositar, sacar e transferir; ver o extrato com filtros e exportar; <b>estornar</b> uma transação; <b>agendar</b> transferências; "
                        + "criar lembretes de pagamento, limites de gasto e metas de economia."));

        JPanel c = coluna();
        c.add(titulo("Como funciona o " + Marca.NOME));
        c.add(Box.createVerticalStrut(6));
        c.add(subtitulo("Antes de começar, veja rapidamente como funcionam as contas e a segurança."));
        c.add(Box.createVerticalStrut(20));
        grade.setAlignmentX(LEFT_ALIGNMENT);
        c.add(grade);
        c.add(Box.createVerticalStrut(22));
        c.add(linhaBotoes(Ui.botaoSec("Voltar", aoVoltarAoInicio), Ui.botao("Entendi, continuar", () -> passos.show(palco, ESCOLHA))));
        return c.getComponentCount() > 0 ? envolver(c) : c;
    }

    /** Dá uma largura confortável ao conteúdo de um passo. */
    private static JPanel envolver(JPanel conteudo) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(conteudo, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(Math.max(760, conteudo.getPreferredSize().width), conteudo.getPreferredSize().height));
        return p;
    }

    // ================================================================== 2. criar ou entrar

    private JPanel passoEscolha() {
        JPanel cartoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 28, 0));
        cartoes.setOpaque(false);
        cartoes.add(new CartaoPerfil(IconeMarca.Tipo.CORRENTE, "Quero abrir uma conta",
                "Leva menos de um minuto: nome, tipo de conta, saldo inicial, PIN e senha de transação.",
                "Abrir minha conta", () -> { limparCriar(); passos.show(palco, CRIAR); }));
        cartoes.add(new CartaoPerfil(IconeMarca.Tipo.SEGURANCA, "Já tenho conta",
                "Entre com o número da conta e o PIN para ver o saldo, o extrato e fazer suas operações.",
                "Entrar na minha conta", () -> { limparEntrar(); passos.show(palco, ENTRAR); }));
        cartoes.setAlignmentX(CENTER_ALIGNMENT);
        cartoes.setMinimumSize(cartoes.getPreferredSize());
        cartoes.setMaximumSize(cartoes.getPreferredSize());

        JPanel c = coluna();
        JLabel t = titulo("O que você quer fazer?");
        t.setAlignmentX(CENTER_ALIGNMENT);
        c.add(t);
        c.add(Box.createVerticalStrut(24));
        c.add(cartoes);
        c.add(Box.createVerticalStrut(20));
        JPanel voltar = linhaBotoes(Ui.botaoSec("Voltar à introdução", () -> passos.show(palco, INTRO)));
        voltar.setAlignmentX(CENTER_ALIGNMENT);
        ((FlowLayout) voltar.getLayout()).setAlignment(FlowLayout.CENTER);
        c.add(voltar);
        return c;
    }

    // ================================================================== 3. abrir conta

    private JPanel passoCriar() {
        JPanel dados = Ui.formulario("Nome completo", nome, "Tipo de conta", tipo, "Saldo inicial (R$)", saldoInicial,
                "PIN (4 a 8 dígitos)", pin, "Repita o PIN", pin2, "Senha de transação", senha, "Repita a senha", senha2);
        dados.setAlignmentX(LEFT_ALIGNMENT);
        JLabel dica = new JLabel("<html><div style='width:360px'>O <b>PIN</b> dá acesso à conta. A <b>senha de transação</b> é pedida em operações a partir de "
                + Dinheiro.formatar(Configuracao.LIMITE_VALOR_ALTO) + " e precisa ser <b>diferente</b> do PIN.</div></html>");
        dica.setForeground(Ui.TEXTO_SUAVE);
        dica.setAlignmentX(LEFT_ALIGNMENT);

        JPanel c = coluna();
        c.add(dica);
        c.add(Box.createVerticalStrut(8));
        c.add(dados);
        c.add(erroCriar);
        c.add(linhaBotoes(Ui.botaoSec("Voltar", () -> passos.show(palco, ESCOLHA)), Ui.botao("Criar minha conta", this::criarConta)));
        JPanel cartao = Ui.cartao("Abrir uma conta", c, null);
        return Ui.comLargura(cartao, 560);
    }

    private void limparCriar() {
        nome.setText("");
        saldoInicial.setText("0,00");
        pin.setText("");
        pin2.setText("");
        senha.setText("");
        senha2.setText("");
        erroCriar.setText(" ");
        tipo.setSelectedIndex(0);
    }

    private void criarConta() {
        erroCriar.setText(" ");
        try {
            String p = new String(pin.getPassword());
            String s = new String(senha.getPassword());
            if (!p.equals(new String(pin2.getPassword()))) {
                throw new domain.BancoException.OperacaoInvalida("Os dois PINs digitados não são iguais. Digite o mesmo PIN nos dois campos.");
            }
            if (!s.equals(new String(senha2.getPassword()))) {
                throw new domain.BancoException.OperacaoInvalida("As duas senhas de transação digitadas não são iguais. Digite a mesma senha nos dois campos.");
            }
            BigDecimal saldo = Ui.lerValor(saldoInicial, "Saldo inicial");
            String nomeCliente = nome.getText();
            String tipoConta = tipo.getSelectedIndex() == 1 ? "POUPANCA" : "CORRENTE";
            Ui.executar(this, () -> {
                Conta conta = app.banco.criarClienteEConta(nomeCliente, tipoConta, saldo, p, s);
                return new Object[] {conta, Mensagens.contaCriada(nomeCliente.trim(), conta)};
            }, resultado -> {
                contaCriada = (Conta) resultado[0];
                pinDaContaCriada = p;
                numeroCriado.setText("Conta nº " + contaCriada.getId());
                textoCriado.setText("<html><div style='width:370px'>" + resultado[1] + "</div></html>");
                limparCriar();
                passos.show(palco, CRIADA);
            }, causa -> mostrarErro(erroCriar, causa));
        } catch (RuntimeException e) {
            mostrarErro(erroCriar, e);
        }
    }

    // ================================================================== 4. conta criada

    private JPanel passoCriada() {
        numeroCriado.setFont(Ui.fonte(Font.BOLD, 34));
        numeroCriado.setForeground(Ui.DESTAQUE);
        numeroCriado.setAlignmentX(LEFT_ALIGNMENT);
        textoCriado.setForeground(Ui.TEXTO);
        textoCriado.setAlignmentX(LEFT_ALIGNMENT);
        JPanel c = coluna();
        c.add(numeroCriado);
        c.add(Box.createVerticalStrut(10));
        c.add(textoCriado);
        c.add(Box.createVerticalStrut(18));
        c.add(linhaBotoes(Ui.botaoSec("Voltar ao início", aoVoltarAoInicio),
                Ui.botao("Entrar agora na minha conta", () -> {
                    Conta conta = contaCriada;
                    String p = pinDaContaCriada;
                    Ui.executar(this, () -> app.banco.autenticar(conta.getId(), p), aoEntrar, causa -> Ui.erro(this, Ui.mensagem(causa)));
                })));
        JPanel cartao = Ui.cartao("Conta criada com sucesso", c, null);
        return Ui.comLargura(cartao, 560);
    }

    // ================================================================== 5. entrar

    private JPanel passoEntrar() {
        JPanel form = Ui.formulario("Número da conta", numero, "PIN", pinLogin);
        form.setAlignmentX(LEFT_ALIGNMENT);
        JLabel dica = new JLabel("<html><div style='width:360px'>Use o número que apareceu quando a conta foi criada. Com " + Configuracao.MAX_TENTATIVAS_LOGIN
                + " PINs errados seguidos a conta é bloqueada por segurança.</div></html>");
        dica.setForeground(Ui.TEXTO_SUAVE);
        dica.setAlignmentX(LEFT_ALIGNMENT);
        Runnable entrar = this::entrar;
        numero.addActionListener(e -> pinLogin.requestFocusInWindow());
        pinLogin.addActionListener(e -> entrar.run());

        JPanel c = coluna();
        c.add(dica);
        c.add(Box.createVerticalStrut(8));
        c.add(form);
        c.add(erroEntrar);
        c.add(linhaBotoes(Ui.botaoSec("Voltar", () -> passos.show(palco, ESCOLHA)), Ui.botao("Entrar", entrar)));
        JPanel cartao = Ui.cartao("Entrar na minha conta", c, null);
        return Ui.comLargura(cartao, 560);
    }

    private void limparEntrar() {
        numero.setText("");
        pinLogin.setText("");
        erroEntrar.setText(" ");
    }

    private void entrar() {
        erroEntrar.setText(" ");
        try {
            int id = Ui.lerInteiro(numero, "Número da conta");
            String p = new String(pinLogin.getPassword());
            Ui.executar(this, () -> app.banco.autenticar(id, p), conta -> {
                limparEntrar();
                aoEntrar.accept(conta);
            }, causa -> {
                mostrarErro(erroEntrar, causa);
                pinLogin.setText("");
                pinLogin.requestFocusInWindow();
            });
        } catch (RuntimeException e) {
            mostrarErro(erroEntrar, e);
        }
    }
}
