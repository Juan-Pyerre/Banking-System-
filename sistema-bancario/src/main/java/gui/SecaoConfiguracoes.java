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
        JLabel dicaTema = new JLabel("<html><div style='width:220px'>O tema vale para todas as janelas e fica salvo para a próxima vez que o programa abrir.</div></html>");
        dicaTema.setForeground(Ui.TEXTO_SUAVE);
        JPanel conteudoTema = new JPanel(new BorderLayout(0, 8));
        conteudoTema.setOpaque(false);
        conteudoTema.add(dicaTema, BorderLayout.NORTH);
        conteudoTema.add(botoesTema, BorderLayout.CENTER);

        // ---- senha do administrador
        JPanel cartaoSenha = Ui.cartao("Senha do administrador",
                Ui.formulario("Senha atual", atual, "Nova senha", nova, "Repita a nova senha", repita),
                Ui.botao("Alterar senha", this::alterarSenha));

        JPanel pilha = new JPanel(new BorderLayout(0, 14));
        pilha.setOpaque(false);
        pilha.add(Ui.cartao("Aparência", conteudoTema, null), BorderLayout.NORTH);
        pilha.add(cartaoSenha, BorderLayout.CENTER);
        JPanel esquerda = new JPanel(new BorderLayout());
        esquerda.setOpaque(false);
        esquerda.add(pilha, BorderLayout.NORTH);

        // ---- parâmetros em vigor (somente leitura)
        DefaultTableModel modelo = Ui.modelo("Parâmetro e para que serve", "Valor");
        modelo.addRow(new Object[] {linha("Cheque especial (conta corrente)", "Quanto a conta pode ficar negativa"), Dinheiro.formatar(Configuracao.LIMITE_CHEQUE_ESPECIAL_PADRAO)});
        modelo.addRow(new Object[] {linha("Tarifa de crédito", "Cobrada sobre a parte do cheque especial usada"), pct(Configuracao.TARIFA_CREDITO_PERCENTUAL)});
        modelo.addRow(new Object[] {linha("Limite diário de saque", "Soma dos saques de um dia"), Dinheiro.formatar(Configuracao.LIMITE_DIARIO_SAQUE_PADRAO)});
        modelo.addRow(new Object[] {linha("Valor alto", "A partir daqui pede a senha de transação"), Dinheiro.formatar(Configuracao.LIMITE_VALOR_ALTO)});
        modelo.addRow(new Object[] {linha("Erros de PIN até bloquear", "Depois disso a conta é bloqueada"), String.valueOf(Configuracao.MAX_TENTATIVAS_LOGIN)});
        modelo.addRow(new Object[] {linha("Janela anti-duplicidade", "Operação idêntica dentro desse tempo é barrada"), Configuracao.JANELA_DUPLICIDADE_SEGUNDOS + " s"});
        modelo.addRow(new Object[] {linha("Saldo baixo", "Abaixo disso o cliente é avisado"), Dinheiro.formatar(Configuracao.SALDO_BAIXO)});
        modelo.addRow(new Object[] {linha("Rendimento da poupança", "A cada ciclo do rendimento automático"), pct(Configuracao.RENDIMENTO_POUPANCA_PERIODO)});
        modelo.addRow(new Object[] {linha("Fraude: rajada", "Sinaliza atividade incomum"), Configuracao.FRAUDE_MAX_OPERACOES + " operações em " + Configuracao.FRAUDE_JANELA_SEGUNDOS + " s"});
        JLabel nota = new JLabel("<html><div style='width:330px'>Estes valores são definidos em <b>Configuracao.java</b> e valem para o sistema todo. "
                + "Os dados ficam em <b>" + Configuracao.PASTA_BASE + "</b>.</div></html>");
        nota.setForeground(Ui.TEXTO_SUAVE);
        JPanel direita = new JPanel(new BorderLayout(0, 8));
        direita.setOpaque(false);
        JLabel t = new JLabel("Parâmetros em vigor");
        t.setFont(Ui.fonte(Font.BOLD, 16));
        t.setForeground(Ui.TEXTO);
        direita.add(t, BorderLayout.NORTH);
        javax.swing.JTable tabelaParametros = Ui.tabela(modelo);
        tabelaParametros.setRowHeight(46);
        tabelaParametros.getColumnModel().getColumn(0).setPreferredWidth(330);
        tabelaParametros.getColumnModel().getColumn(1).setPreferredWidth(150);
        direita.add(new JScrollPane(tabelaParametros), BorderLayout.CENTER);
        JPanel rodapeDireita = new JPanel(new BorderLayout(0, 6));
        rodapeDireita.setOpaque(false);
        rodapeDireita.add(nota, BorderLayout.CENTER);
        rodapeDireita.add(Ui.botaoSec("Abrir pasta de dados", this::abrirPasta), BorderLayout.SOUTH);
        direita.add(rodapeDireita, BorderLayout.SOUTH);

        JPanel corpo = new JPanel(new BorderLayout(18, 0));
        corpo.setOpaque(false);
        esquerda.setPreferredSize(new java.awt.Dimension(370, 10));
        corpo.add(esquerda, BorderLayout.WEST);
        corpo.add(direita, BorderLayout.CENTER);
        add(corpo, BorderLayout.CENTER);
        add(mensagem, BorderLayout.SOUTH);
    }

    private static String linha(String nome, String explicacao) {
        return "<html><b>" + nome + "</b><br>" + explicacao + "</html>";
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
