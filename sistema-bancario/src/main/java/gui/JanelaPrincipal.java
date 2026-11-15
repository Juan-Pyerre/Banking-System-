package gui;

import app.Aplicacao;
import domain.Conta;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Janela principal: um cabeçalho fixo (marca, perfil atual, Sair e tema) e, embaixo, a tela atual
 * (início, cliente, acesso do administrador, área do administrador ou a conta aberta).
 */
class JanelaPrincipal extends JFrame implements Reconstruivel {
    /** Uma tela, o texto do perfil no cabeçalho e o que o botão Sair faz (ou null se não há Sair). */
    private record Destino(Supplier<JComponent> tela, Supplier<String> perfil, String textoSair, Runnable aoSair) { }

    private final Aplicacao app;
    private final JPanel conteudo = new JPanel(new BorderLayout());
    private final JLabel perfil = new JLabel(" ");
    private final JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private Destino atual;
    private PainelConta painelConta;
    private String secaoAdmin = "visao";
    private int abaConta = 0;

    JanelaPrincipal(Aplicacao app) {
        super(Marca.NOME + " - " + Marca.SUBTITULO);
        this.app = app;
        setIconImages(Marca.icones());
        setSize(1200, 800);
        setMinimumSize(new Dimension(1040, 700));
        setLocationByPlatform(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { app.agendador.encerrar(); }
        });

        PainelGradiente cabecalho = new PainelGradiente(new BorderLayout(16, 0), Ui.NOITE, Ui.ROXO_PROFUNDO);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));
        JLabel logo = new JLabel(Marca.iconeEmTamanho(52));
        JLabel nome = new JLabel(Marca.NOME);
        nome.setForeground(Color.WHITE);
        nome.setFont(Ui.fonte(Font.BOLD, 24));
        JLabel sub = new JLabel(Marca.SUBTITULO);
        sub.setForeground(Ui.CIANO);
        sub.setFont(Ui.fonte(Font.PLAIN, 13));
        JPanel textos = new JPanel(new BorderLayout(0, 1));
        textos.setOpaque(false);
        textos.add(nome, BorderLayout.CENTER);
        textos.add(sub, BorderLayout.SOUTH);
        perfil.setForeground(Color.WHITE);
        perfil.setFont(Ui.fonte(Font.BOLD, 14));
        acoes.setOpaque(false);
        JPanel direita = new JPanel(new BorderLayout(14, 0));
        direita.setOpaque(false);
        direita.add(perfil, BorderLayout.CENTER);
        direita.add(acoes, BorderLayout.EAST);
        cabecalho.add(logo, BorderLayout.WEST);
        cabecalho.add(textos, BorderLayout.CENTER);
        cabecalho.add(direita, BorderLayout.EAST);

        conteudo.setBackground(Ui.FUNDO);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(cabecalho, BorderLayout.NORTH);
        raiz.add(conteudo, BorderLayout.CENTER);
        setContentPane(raiz);

        Janelas.registrar(this);
        irParaInicio();
    }

    // ------------------------------------------------------------------ navegação

    private void irParaInicio() {
        ir(new Destino(() -> new TelaInicio(this::irParaCliente, this::irParaAdminLogin), () -> " ", null, null));
    }

    private void irParaCliente() {
        ir(new Destino(() -> new TelaUsuario(app, this::irParaConta, this::irParaInicio), () -> "Perfil: Cliente", null, null));
    }

    private void irParaAdminLogin() {
        ir(new Destino(() -> new TelaAdminLogin(app, this::irParaAdmin, this::irParaInicio), () -> "Perfil: Administrador", null, null));
    }

    private void irParaAdmin() {
        secaoAdmin = "visao";
        ir(new Destino(() -> new TelaAdmin(app, secaoAdmin, s -> secaoAdmin = s), () -> "Administrador", "Sair do perfil", this::irParaInicio));
    }

    private void irParaConta(Conta conta) {
        abaConta = 0;
        ir(new Destino(() -> {
            JButton novaJanela = Ui.botaoFantasma("Abrir em outra janela", () -> new JanelaConta(app, conta).setVisible(true));
            painelConta = new PainelConta(app, conta, novaJanela, abaConta);
            return painelConta;
        }, () -> {
            String nome;
            try {
                nome = app.banco.obterCliente(conta.getClienteId()).getNome();
            } catch (RuntimeException e) {
                nome = "Cliente";
            }
            return nome + "  ·  Conta #" + conta.getId();
        }, "Sair da conta", this::irParaInicio));
    }

    private void ir(Destino destino) {
        atual = destino;
        montar();
    }

    private void montar() {
        pararPainelDeConta();
        conteudo.removeAll();
        JComponent tela = atual.tela().get();
        Ui.estilizar(tela);
        conteudo.setBackground(Ui.FUNDO);
        conteudo.add(tela, BorderLayout.CENTER);

        perfil.setText(atual.perfil().get());
        acoes.removeAll();
        if (atual.aoSair() != null) acoes.add(Ui.botaoFantasma(atual.textoSair(), atual.aoSair()));
        acoes.add(Ui.botaoFantasma(Temas.rotuloDoBotao(), () -> Temas.alternar(app)));
        conteudo.revalidate();
        conteudo.repaint();
        acoes.revalidate();
        acoes.repaint();
    }

    /** O relógio da tela da conta precisa parar quando ela sai de cena. */
    private void pararPainelDeConta() {
        if (painelConta != null) {
            abaConta = painelConta.abaSelecionada();
            painelConta.parar();
            painelConta = null;
        }
    }

    /** Troca de tema: desenha a mesma tela de novo, com as cores novas. */
    @Override
    public void reconstruir() {
        if (atual != null) montar();
    }
}
