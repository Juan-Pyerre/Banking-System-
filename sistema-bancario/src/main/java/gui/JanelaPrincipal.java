package gui;

import app.Aplicacao;
import domain.Conta;
import gui.ds.Avatar;
import gui.ds.Botao;
import gui.ds.Icones;
import gui.ds.Tema;
import gui.ds.Textos;
import gui.ds.Tokens;
import gui.mobile.JanelaCelular;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Janela principal: um cabeçalho fixo (marca, perfil atual, "Ver como app", tema e Sair) e, embaixo, a tela atual
 * (início, cliente, acesso do administrador, área do administrador ou a conta aberta).
 */
class JanelaPrincipal extends JFrame implements Reconstruivel {
    /** Uma tela, o texto do perfil no cabeçalho e o que o botão Sair faz (ou null se não há Sair). */
    private record Destino(Supplier<JComponent> tela, Supplier<String> perfil, String textoSair, Runnable aoSair, boolean vigiada) { }

    private final Aplicacao app;
    private final JPanel conteudo = new JPanel(new BorderLayout());
    private final JLabel perfil = Textos.corpo(" ");
    private final JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tokens.ESP_2, 0));
    private Destino atual;
    private Conta contaAtual;
    private PainelConta painelConta;
    private DialogoSessao vigia;
    private String avisoPendente;
    private String secaoAdmin = "visao";
    private String secaoConta = "inicio";

    JanelaPrincipal(Aplicacao app) {
        super(Marca.NOME + " - " + Marca.SUBTITULO);
        this.app = app;
        setIconImages(Marca.icones());
        setSize(1240, 820);
        setMinimumSize(new Dimension(1040, 700));
        setLocationByPlatform(true);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                pararPainelDeConta();
                app.agendador.encerrar();
            }
        });

        JPanel cabecalho = new JPanel(new BorderLayout(Tokens.ESP_4, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Tokens.superficie());
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Tokens.divisor());
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        cabecalho.setOpaque(false);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_2, Tokens.ESP_5, Tokens.ESP_2, Tokens.ESP_5));
        JLabel logo = new JLabel(Marca.iconeEmTamanho(44));
        JLabel nome = Textos.titulo(Marca.NOME);
        JLabel sub = Textos.legenda(Marca.SUBTITULO);
        JPanel textos = new JPanel(new BorderLayout(0, 0));
        textos.setOpaque(false);
        textos.add(nome, BorderLayout.CENTER);
        textos.add(sub, BorderLayout.SOUTH);
        JPanel marca = new JPanel(new BorderLayout(Tokens.ESP_3, 0));
        marca.setOpaque(false);
        marca.add(logo, BorderLayout.WEST);
        marca.add(textos, BorderLayout.CENTER);
        acoes.setOpaque(false);
        JPanel direita = new JPanel(new BorderLayout(Tokens.ESP_4, 0));
        direita.setOpaque(false);
        direita.add(perfil, BorderLayout.CENTER);
        direita.add(acoes, BorderLayout.EAST);
        cabecalho.add(marca, BorderLayout.WEST);
        cabecalho.add(direita, BorderLayout.EAST);

        conteudo.setOpaque(true);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(cabecalho, BorderLayout.NORTH);
        raiz.add(conteudo, BorderLayout.CENTER);
        setContentPane(raiz);

        Janelas.registrar(this);
        irParaInicio();
    }

    // ------------------------------------------------------------------ navegação

    private void irParaInicio() {
        contaAtual = null;
        ir(new Destino(() -> new TelaInicio(this::irParaCliente, this::irParaAdminLogin), () -> " ", null, null, false));
    }

    private void irParaCliente() {
        contaAtual = null;
        ir(new Destino(() -> new TelaUsuario(app, this::irParaConta, this::irParaInicio, consumirAviso()), () -> "Perfil: Cliente", null, null, false));
    }

    private String consumirAviso() {
        String a = avisoPendente;
        avisoPendente = null;
        return a;
    }

    private void irParaAdminLogin() {
        contaAtual = null;
        ir(new Destino(() -> new TelaAdminLogin(app, this::irParaAdmin, this::irParaInicio, consumirAviso()), () -> "Perfil: Administrador", null, null, false));
    }

    private void irParaAdmin() {
        secaoAdmin = "visao";
        contaAtual = null;
        ir(new Destino(() -> new TelaAdmin(app, secaoAdmin, s -> secaoAdmin = s), () -> "Administrador", "Sair do perfil", this::irParaInicio, true));
    }

    private void irParaConta(Conta conta) {
        secaoConta = "inicio";
        contaAtual = conta;
        ir(new Destino(() -> {
            Botao novaJanela = Botao.secundario("Abrir em outra janela", () -> new JanelaConta(app, conta).setVisible(true));
            painelConta = new PainelConta(app, conta, novaJanela, secaoConta);
            return painelConta;
        }, () -> {
            String nome;
            try {
                nome = app.banco.obterCliente(conta.getClienteId()).getNome();
            } catch (RuntimeException e) {
                nome = "Cliente";
            }
            return nome + "  ·  Conta #" + conta.getId();
        }, "Sair da conta", this::irParaInicio, true));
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
        conteudo.setBackground(Tokens.fundo());
        tela.setBorder(BorderFactory.createCompoundBorder(tela.getBorder(), BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        conteudo.add(tela, BorderLayout.CENTER);

        perfil.setText(atual.perfil().get());
        acoes.removeAll();
        acoes.add(Botao.secundario("Ver como app", () -> JanelaCelular.abrir(app, contaAtual)).comIcone(Icones.Nome.CELULAR));
        acoes.add(Botao.fantasma(Temas.rotuloDoBotao(), () -> Temas.alternar(app))
                .comIcone(Tema.escuro() ? Icones.Nome.SOL : Icones.Nome.LUA));
        if (atual.aoSair() != null) acoes.add(Botao.fantasma(atual.textoSair(), atual.aoSair()).comIcone(Icones.Nome.SAIR));
        conteudo.revalidate();
        conteudo.repaint();
        acoes.revalidate();
        getContentPane().repaint();   // troca de tema: repinta o cabeçalho inteiro, não só os botões
        if (atual.vigiada()) vigia = DialogoSessao.vigiar(this, this::sessaoExpirou);
    }

    /** Fim da sessão por inatividade (Q7): volta ao acesso, com a mensagem do motivo. */
    private void sessaoExpirou(String mensagem) {
        boolean eraAdmin = contaAtual == null;
        avisoPendente = mensagem;
        if (eraAdmin) irParaAdminLogin(); else irParaCliente();
    }

    /** O relógio da tela da conta e o vigia da sessão precisam parar quando a tela sai de cena. */
    private void pararPainelDeConta() {
        if (vigia != null) {
            vigia.parar();
            vigia = null;
        }
        if (painelConta != null) {
            secaoConta = painelConta.secaoSelecionada();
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
