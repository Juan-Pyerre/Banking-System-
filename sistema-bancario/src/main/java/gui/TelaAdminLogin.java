package gui;

import app.Aplicacao;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import servico.AdminService;

/** Acesso ao perfil Administrador. No primeiro acesso define a senha; depois só pede a senha. */
class TelaAdminLogin extends JPanel {
    private final JPasswordField senha = new JPasswordField(20);
    private final JPasswordField confirmacao = new JPasswordField(20);
    private final JLabel erro = new JLabel(" ");

    TelaAdminLogin(Aplicacao app, Runnable aoEntrar, Runnable aoVoltar) {
        this(app, aoEntrar, aoVoltar, null);
    }

    /** @param avisoInicial mensagem mostrada logo ao abrir (ex.: sessão encerrada por inatividade); pode ser nulo */
    TelaAdminLogin(Aplicacao app, Runnable aoEntrar, Runnable aoVoltar, String avisoInicial) {
        super(new GridBagLayout());
        setOpaque(false);
        boolean primeiroAcesso = !app.admin.temSenha();

        JPanel conteudo = new JPanel();
        conteudo.setOpaque(false);
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));

        JPanel icone = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        icone.setOpaque(false);
        icone.add(new IconeMarca(IconeMarca.Tipo.ESCUDO, 56));
        icone.setAlignmentX(LEFT_ALIGNMENT);

        JLabel descricao = new JLabel("<html><div style='width:340px'>" + (primeiroAcesso
                ? "Este é o <b>primeiro acesso</b> do administrador. Defina uma senha com pelo menos " + AdminService.TAMANHO_MINIMO
                        + " caracteres. Ela protege o gerenciamento de contas e <b>não pode ser recuperada</b> automaticamente: guarde-a em um lugar seguro."
                : "Digite a senha do administrador para gerenciar clientes, contas, alertas e simulações. Depois de "
                        + AdminService.MAX_TENTATIVAS + " erros seguidos o acesso fica bloqueado por " + AdminService.BLOQUEIO.toSeconds() + " segundos.")
                + "</div></html>");
        descricao.setForeground(Ui.TEXTO_SUAVE);
        descricao.setAlignmentX(LEFT_ALIGNMENT);

        JPanel form = primeiroAcesso ? Ui.formulario("Nova senha", senha, "Repita a senha", confirmacao) : Ui.formulario("Senha", senha);
        form.setAlignmentX(LEFT_ALIGNMENT);
        char eco = senha.getEchoChar();
        JCheckBox mostrar = new JCheckBox("Mostrar senha");
        mostrar.setOpaque(false);
        mostrar.setForeground(Ui.TEXTO_SUAVE);
        mostrar.setAlignmentX(LEFT_ALIGNMENT);
        mostrar.addActionListener(e -> {
            char c = mostrar.isSelected() ? (char) 0 : eco;
            senha.setEchoChar(c);
            confirmacao.setEchoChar(c);
        });

        erro.setForeground(Ui.VERMELHO);
        erro.setFont(Ui.fonte(Font.BOLD, 13));
        erro.setAlignmentX(LEFT_ALIGNMENT);
        erro.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));

        Runnable acao = () -> {
            erro.setText(" ");
            String s = new String(senha.getPassword());
            String c = new String(confirmacao.getPassword());
            Ui.executar(this, () -> {
                if (primeiroAcesso) app.admin.definirSenha(s, c);
                app.admin.autenticar(s);
                return Boolean.TRUE;
            }, ok -> {
                senha.setText("");
                confirmacao.setText("");
                aoEntrar.run();
            }, causa -> {
                erro.setText("<html><div style='width:340px'>" + Ui.mensagem(causa) + "</div></html>");
                senha.setText("");
                confirmacao.setText("");
                senha.requestFocusInWindow();
            });
        };
        senha.addActionListener(e -> acao.run());
        confirmacao.addActionListener(e -> acao.run());

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(Ui.botaoSec("Voltar", aoVoltar));
        botoes.add(Ui.botao(primeiroAcesso ? "Definir senha e entrar" : "Entrar", acao));
        botoes.setAlignmentX(LEFT_ALIGNMENT);

        conteudo.add(icone);
        conteudo.add(javax.swing.Box.createVerticalStrut(10));
        conteudo.add(descricao);
        conteudo.add(javax.swing.Box.createVerticalStrut(10));
        conteudo.add(form);
        conteudo.add(mostrar);
        conteudo.add(erro);
        if (avisoInicial != null) erro.setText("<html><div style='width:340px'>" + avisoInicial + "</div></html>");
        conteudo.add(botoes);

        JPanel cartao = Ui.cartao(primeiroAcesso ? "Primeiro acesso do administrador" : "Acesso do administrador", conteudo, null);
        add(Ui.comLargura(cartao, 540));
        javax.swing.SwingUtilities.invokeLater(senha::requestFocusInWindow);
    }
}
