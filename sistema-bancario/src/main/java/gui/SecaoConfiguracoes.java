package gui;

import app.Aplicacao;
import config.Configuracao;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import servico.AdminService;
import util.Dinheiro;

/** Aparência (tema), senha do administrador e os parâmetros em vigor. */
class SecaoConfiguracoes extends JPanel {
    private final Aplicacao app;
    private final JLabel mensagem = Ui.mensagem();
    private final JPasswordField atual = new JPasswordField(14);
    private final JPasswordField nova = new JPasswordField(14);
    private final JPasswordField repita = new JPasswordField(14);

    SecaoConfiguracoes(Aplicacao app) {
        super(new BorderLayout(0, 8));
        this.app = app;
        setOpaque(false);

        // ---- aparência
        JPanel botoesTema = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botoesTema.setOpaque(false);
        botoesTema.add(Ui.escuro() ? Ui.botaoSec("Tema claro", () -> Temas.definir(app, false)) : Ui.botao("Tema claro", () -> { }));
        botoesTema.add(Ui.escuro() ? Ui.botao("Tema escuro", () -> { }) : Ui.botaoSec("Tema escuro", () -> Temas.definir(app, true)));
        JLabel dicaTema = new JLabel("<html><div style='width:330px'>O tema vale para todas as janelas e fica salvo para a próxima vez que o programa abrir.</div></html>");
        dicaTema.setForeground(Ui.TEXTO_SUAVE);
        JPanel conteudoTema = new JPanel(new BorderLayout(0, 8));
        conteudoTema.setOpaque(false);
        conteudoTema.add(dicaTema, BorderLayout.NORTH);
        conteudoTema.add(botoesTema, BorderLayout.CENTER);

        // ---- senha do administrador
        JPanel cartaoSenha = Ui.cartao("Senha do administrador",
                Ui.formulario("Senha atual", atual, "Nova senha", nova, "Repita a nova senha", repita),
                Ui.botao("Alterar senha", this::alterarSenha));

        JPanel esquerda = new JPanel(new GridLayout(2, 1, 0, 14));
        esquerda.setOpaque(false);
        JPanel envolveTema = new JPanel(new BorderLayout());
        envolveTema.setOpaque(false);
        envolveTema.add(Ui.cartao("Aparência", conteudoTema, null), BorderLayout.NORTH);
        JPanel envolveSenha = new JPanel(new BorderLayout());
        envolveSenha.setOpaque(false);
        envolveSenha.add(cartaoSenha, BorderLayout.NORTH);
        esquerda.add(envolveTema);
        esquerda.add(envolveSenha);

        // ---- parâmetros em vigor (somente leitura)
        DefaultTableModel modelo = Ui.modelo("Parâmetro", "Valor", "Para que serve");
        modelo.addRow(new Object[] {"Cheque especial (conta corrente)", Dinheiro.formatar(Configuracao.LIMITE_CHEQUE_ESPECIAL_PADRAO), "Quanto a conta pode ficar negativa"});
        modelo.addRow(new Object[] {"Tarifa de crédito", pct(Configuracao.TARIFA_CREDITO_PERCENTUAL), "Cobrada sobre a parte do cheque especial usada"});
        modelo.addRow(new Object[] {"Limite diário de saque", Dinheiro.formatar(Configuracao.LIMITE_DIARIO_SAQUE_PADRAO), "Soma dos saques de um dia"});
        modelo.addRow(new Object[] {"Valor alto", Dinheiro.formatar(Configuracao.LIMITE_VALOR_ALTO), "A partir daqui pede a senha de transação"});
        modelo.addRow(new Object[] {"Erros de PIN até bloquear", String.valueOf(Configuracao.MAX_TENTATIVAS_LOGIN), "Depois disso a conta é bloqueada"});
        modelo.addRow(new Object[] {"Janela anti-duplicidade", Configuracao.JANELA_DUPLICIDADE_SEGUNDOS + " s", "Operação idêntica dentro desse tempo é barrada"});
        modelo.addRow(new Object[] {"Saldo baixo", Dinheiro.formatar(Configuracao.SALDO_BAIXO), "Abaixo disso o cliente é avisado"});
        modelo.addRow(new Object[] {"Rendimento da poupança", pct(Configuracao.RENDIMENTO_POUPANCA_PERIODO), "A cada ciclo do rendimento automático"});
        modelo.addRow(new Object[] {"Fraude: rajada", Configuracao.FRAUDE_MAX_OPERACOES + " operações em " + Configuracao.FRAUDE_JANELA_SEGUNDOS + " s", "Sinaliza atividade incomum"});
        JLabel nota = new JLabel("<html><div style='width:520px'>Estes valores são definidos em <b>Configuracao.java</b> e valem para o sistema todo. "
                + "Os dados ficam em <b>" + Configuracao.PASTA_BASE + "</b>.</div></html>");
        nota.setForeground(Ui.TEXTO_SUAVE);
        JPanel direita = new JPanel(new BorderLayout(0, 8));
        direita.setOpaque(false);
        JLabel t = new JLabel("Parâmetros em vigor");
        t.setFont(Ui.fonte(Font.BOLD, 16));
        t.setForeground(Ui.TEXTO);
        direita.add(t, BorderLayout.NORTH);
        direita.add(new JScrollPane(Ui.tabela(modelo)), BorderLayout.CENTER);
        JPanel rodapeDireita = new JPanel(new BorderLayout(0, 6));
        rodapeDireita.setOpaque(false);
        rodapeDireita.add(nota, BorderLayout.CENTER);
        rodapeDireita.add(Ui.botaoSec("Abrir pasta de dados", this::abrirPasta), BorderLayout.SOUTH);
        direita.add(rodapeDireita, BorderLayout.SOUTH);

        JPanel corpo = new JPanel(new BorderLayout(18, 0));
        corpo.setOpaque(false);
        esquerda.setPreferredSize(new java.awt.Dimension(400, 10));
        corpo.add(esquerda, BorderLayout.WEST);
        corpo.add(direita, BorderLayout.CENTER);
        add(corpo, BorderLayout.CENTER);
        add(mensagem, BorderLayout.SOUTH);
    }

    private static String pct(BigDecimal fracao) {
        return fracao.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
    }

    private void alterarSenha() {
        String a = new String(atual.getPassword());
        String n = new String(nova.getPassword());
        String r = new String(repita.getPassword());
        Ui.executar(this, () -> {
            app.admin.alterarSenha(a, n, r);
            return Boolean.TRUE;
        }, ok -> {
            atual.setText("");
            nova.setText("");
            repita.setText("");
            Ui.definirMensagem(mensagem, "Senha do administrador alterada. Use a nova senha no próximo acesso.", true);
        }, causa -> {
            Ui.definirMensagem(mensagem, Ui.mensagem(causa), false);
            atual.setText("");
        });
    }

    private void abrirPasta() {
        File pasta = new File(Configuracao.PASTA_BASE);
        pasta.mkdirs();
        try {
            java.awt.Desktop.getDesktop().open(pasta);
        } catch (Exception e) {
            Ui.erro(this, "Não consegui abrir a pasta automaticamente. Ela fica em:\n" + pasta.getAbsolutePath());
        }
    }
}
