package gui;

import app.Aplicacao;
import config.Configuracao;
import domain.ChavePix;
import domain.Conta;
import domain.DestinoPix;
import domain.TipoChavePix;
import gui.ds.Avisos;
import gui.ds.Botao;
import gui.ds.Cartao;
import gui.ds.CampoTexto;
import gui.ds.CampoValor;
import gui.ds.Chip;
import gui.ds.EstadoVazio;
import gui.ds.Icones;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import util.Dinheiro;

/** Pix: enviar por chave (consultar, confirmar o destinatário, valor, senha se preciso, comprovante) e gerenciar as minhas chaves. */
class PainelPix extends JPanel implements Atualizavel {
    private final Aplicacao app;
    private final Conta conta;
    private final Runnable aposOperacao;

    // enviar
    private final CampoTexto chave = new CampoTexto("CPF, e-mail, celular ou chave aleatória", Icones.Nome.PIX);
    private final JPanel destinoBox = new JPanel(new BorderLayout(0, 4));
    private final CampoValor valor = new CampoValor();
    private final CampoTexto mensagem = new CampoTexto("Mensagem (opcional, até 140 caracteres)");
    private final Botao consultar;
    private final Botao enviar;
    private final JPanel etapaValor = new JPanel();
    private DestinoPix destino;

    // chaves
    private final JComboBox<TipoChavePix> tipoNova = new JComboBox<>(TipoChavePix.values());
    private final CampoTexto valorNova = new CampoTexto("Valor da chave");
    private final JPanel listaChaves = new JPanel();

    PainelPix(Aplicacao app, Conta conta, Runnable aposOperacao) {
        super(new BorderLayout());
        this.app = app;
        this.conta = conta;
        this.aposOperacao = aposOperacao;
        setOpaque(false);

        consultar = Botao.primario("Consultar chave", this::consultarChave);
        enviar = Botao.primario("Enviar Pix", this::enviarPix);

        PainelPagina pagina = new PainelPagina(null);
        pagina.setLayout(new BoxLayout(pagina, BoxLayout.Y_AXIS));
        pagina.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 8, 12));
        pagina.add(cartaoEnviar());
        pagina.add(Box.createVerticalStrut(Tokens.ESP_4));
        pagina.add(cartaoChaves());
        add(pagina.rolagem(), BorderLayout.CENTER);
        Ui.estilizar(tipoNova);
        recarregarChaves();
    }

    @Override public void atualizar() { recarregarChaves(); }

    // ------------------------------------------------------------------ enviar

    private JComponent cartaoEnviar() {
        JPanel c = new JPanel();
        c.setOpaque(false);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Textos.suave("Informe a chave de quem vai receber. Antes de enviar você confere o nome do destinatário."));
        c.add(Box.createVerticalStrut(Tokens.ESP_3));
        chave.setAlignmentX(LEFT_ALIGNMENT);
        c.add(chave);
        chave.campo().addActionListener(e -> consultarChave());
        c.add(Box.createVerticalStrut(Tokens.ESP_2));
        JPanel linhaConsultar = linha(consultar);
        c.add(linhaConsultar);

        destinoBox.setOpaque(false);
        destinoBox.setAlignmentX(LEFT_ALIGNMENT);
        destinoBox.setVisible(false);

        etapaValor.setOpaque(false);
        etapaValor.setLayout(new BoxLayout(etapaValor, BoxLayout.Y_AXIS));
        etapaValor.setAlignmentX(LEFT_ALIGNMENT);
        etapaValor.add(Box.createVerticalStrut(Tokens.ESP_3));
        etapaValor.add(Textos.legenda("Valor"));
        valor.setAlignmentX(LEFT_ALIGNMENT);
        etapaValor.add(valor);
        etapaValor.add(Box.createVerticalStrut(Tokens.ESP_2));
        etapaValor.add(Textos.legenda("Mensagem"));
        mensagem.setAlignmentX(LEFT_ALIGNMENT);
        etapaValor.add(mensagem);
        etapaValor.add(Box.createVerticalStrut(Tokens.ESP_3));
        etapaValor.add(linha(Botao.fantasma("Trocar chave", this::reiniciar), enviar));
        etapaValor.setVisible(false);
        valor.campo().addActionListener(e -> enviarPix());

        c.add(destinoBox);
        c.add(etapaValor);
        return new Cartao("Enviar Pix").comConteudo(c);
    }

    private static JPanel linha(JComponent... itens) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, Tokens.ESP_2, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        for (JComponent i : itens) p.add(i);
        return p;
    }

    private void consultarChave() {
        String texto = chave.texto().trim();
        if (texto.isEmpty()) {
            chave.erro("Digite a chave Pix de quem vai receber (CPF, e-mail, celular ou chave aleatória).");
            return;
        }
        chave.erro(null);
        Ui.executar(this, () -> app.pix.consultarChave(texto), d -> {
            destino = d;
            destinoBox.removeAll();
            JPanel cartao = new JPanel(new BorderLayout(Tokens.ESP_3, 0));
            cartao.setOpaque(false);
            cartao.setBorder(javax.swing.BorderFactory.createEmptyBorder(Tokens.ESP_3, 0, 0, 0));
            cartao.add(new gui.ds.Avatar(d.nomeMascarado(), 44), BorderLayout.WEST);
            JPanel textos = new JPanel(new BorderLayout());
            textos.setOpaque(false);
            textos.add(Textos.subtitulo(d.nomeMascarado()), BorderLayout.NORTH);
            textos.add(Textos.suave(d.tipoConta() + "  ·  Conta #" + d.contaId() + "  ·  " + d.chave().tipo().rotulo()
                    + " " + d.chave().valorFormatado()), BorderLayout.SOUTH);
            cartao.add(textos, BorderLayout.CENTER);
            destinoBox.add(cartao, BorderLayout.CENTER);
            destinoBox.setVisible(true);
            etapaValor.setVisible(true);
            consultar.setVisible(false);
            chave.campo().setEnabled(false);
            valor.requestFocusInWindow();
            revalidate();
            repaint();
        }, causa -> chave.erro(Ui.mensagem(causa)));
    }

    private void reiniciar() {
        destino = null;
        destinoBox.removeAll();
        destinoBox.setVisible(false);
        etapaValor.setVisible(false);
        consultar.setVisible(true);
        chave.campo().setEnabled(true);
        chave.texto("");
        chave.requestFocusInWindow();
        revalidate();
        repaint();
    }

    private void enviarPix() {
        if (destino == null) {
            consultarChave();
            return;
        }
        BigDecimal v = valor.valor();
        if (v == null || v.signum() <= 0) {
            valor.erro("Digite o valor do Pix (maior que R$ 0,00).");
            return;
        }
        valor.erro(null);
        String senha = null;
        if (app.banco.exigeSenhaReforcada(v)) {
            senha = Ui.pedirSenha(this, "Valor alto (" + Dinheiro.formatar(v) + "). Digite a senha de transação:");
            if (senha == null) return;
        }
        String chaveEnvio = destino.chave().valor();
        String texto = mensagem.texto().trim();
        String senhaFinal = senha;
        DestinoPix d = destino;
        Ui.executar(this, () -> app.pix.enviar(conta.getId(), chaveEnvio, v, senhaFinal, texto.isEmpty() ? null : texto), r -> {
            Avisos.mostrar(this, "Pix enviado", Dinheiro.formatar(v) + " para " + d.nomeMascarado() + ".", Avisos.Tipo.SUCESSO);
            valor.valor(null);
            mensagem.texto("");
            reiniciar();
            aposOperacao.run();
            DialogoComprovante.mostrar(this, app, r.enviada().protocolo());
        }, causa -> {
            Avisos.mostrar(this, "Pix não enviado", Ui.mensagem(causa), Avisos.Tipo.ERRO);
            valor.erro(Ui.mensagem(causa));
        });
    }

    // ------------------------------------------------------------------ chaves

    private JComponent cartaoChaves() {
        JPanel c = new JPanel();
        c.setOpaque(false);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Textos.suave("Até 5 chaves por conta. Quem tem a sua chave consegue enviar Pix para você."));
        c.add(Box.createVerticalStrut(Tokens.ESP_3));
        JPanel nova = new JPanel(new BorderLayout(Tokens.ESP_2, 0));
        nova.setOpaque(false);
        nova.setAlignmentX(LEFT_ALIGNMENT);
        tipoNova.addActionListener(e -> {
            boolean aleatoria = tipoNova.getSelectedItem() == TipoChavePix.ALEATORIA;
            valorNova.setEnabled(!aleatoria);
            if (aleatoria) valorNova.texto("");
        });
        tipoNova.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof TipoChavePix t ? t.rotulo() : v, i, s, f);
            }
        });
        nova.add(tipoNova, BorderLayout.WEST);
        nova.add(valorNova, BorderLayout.CENTER);
        nova.add(Botao.primario("Cadastrar", this::cadastrarChave), BorderLayout.EAST);
        valorNova.campo().addActionListener(e -> cadastrarChave());
        c.add(nova);
        c.add(Box.createVerticalStrut(Tokens.ESP_3));
        listaChaves.setOpaque(false);
        listaChaves.setLayout(new BoxLayout(listaChaves, BoxLayout.Y_AXIS));
        listaChaves.setAlignmentX(LEFT_ALIGNMENT);
        c.add(listaChaves);
        return new Cartao("Minhas chaves").comConteudo(c);
    }

    private void cadastrarChave() {
        TipoChavePix tipo = (TipoChavePix) tipoNova.getSelectedItem();
        String v = valorNova.texto().trim();
        if (tipo != TipoChavePix.ALEATORIA && v.isEmpty()) {
            valorNova.erro("Digite o valor da chave (" + exemplo(tipo) + ").");
            return;
        }
        valorNova.erro(null);
        Ui.executar(this, () -> app.pix.cadastrarChave(conta.getId(), tipo, v), nova -> {
            valorNova.texto("");
            Avisos.mostrar(this, "Chave cadastrada", tipo.rotulo() + ": " + nova.valorFormatado(), Avisos.Tipo.SUCESSO);
            recarregarChaves();
        }, causa -> valorNova.erro(Ui.mensagem(causa)));
    }

    private static String exemplo(TipoChavePix tipo) {
        return switch (tipo) {
            case CPF -> "11 dígitos, ex.: 123.456.789-09";
            case EMAIL -> "ex.: nome@exemplo.com";
            case CELULAR -> "com DDD, ex.: (11) 98765-4321";
            case ALEATORIA -> "gerada pelo sistema";
        };
    }

    private void recarregarChaves() {
        Ui.executar(this, () -> app.pix.chavesDaConta(conta.getId()), (List<ChavePix> lista) -> {
            listaChaves.removeAll();
            if (lista.isEmpty()) {
                EstadoVazio vazio = new EstadoVazio(Icones.Nome.CHAVE, "Nenhuma chave cadastrada",
                        "Cadastre uma chave acima para receber Pix.", null);
                vazio.setAlignmentX(LEFT_ALIGNMENT);
                listaChaves.add(vazio);
            }
            for (ChavePix k : lista) listaChaves.add(linhaChave(k));
            listaChaves.revalidate();
            listaChaves.repaint();
        }, causa -> { });
    }

    private JComponent linhaChave(ChavePix k) {
        JPanel p = new JPanel(new BorderLayout(Tokens.ESP_3, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setBorder(javax.swing.BorderFactory.createEmptyBorder(Tokens.ESP_1, 0, Tokens.ESP_1, 0));
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, Tokens.ESP_2, 0));
        esquerda.setOpaque(false);
        esquerda.add(new Chip(k.tipo().rotulo(), Chip.Tipo.MARCA));
        esquerda.add(Textos.corpo(k.valorFormatado()));
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tokens.ESP_1, 0));
        acoes.setOpaque(false);
        acoes.add(Botao.icone(Icones.Nome.COPIAR, "Copiar chave", () -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(k.valorFormatado()), null);
            Avisos.mostrar(this, "Chave copiada", k.valorFormatado(), Avisos.Tipo.INFO);
        }));
        acoes.add(Botao.icone(Icones.Nome.LIXEIRA, "Remover chave", () -> {
            if (!Ui.confirmar(this, "Remover a chave " + k.tipo().rotulo() + " " + k.valorFormatado()
                    + "?\nQuem usar essa chave não conseguirá mais enviar Pix para você.")) return;
            Ui.executar(this, () -> {
                app.pix.removerChave(conta.getId(), k.valor());
                return Boolean.TRUE;
            }, ok -> {
                Avisos.mostrar(this, "Chave removida", k.valorFormatado(), Avisos.Tipo.INFO);
                recarregarChaves();
            }, causa -> Ui.erro(this, Ui.mensagem(causa)));
        }));
        p.add(esquerda, BorderLayout.CENTER);
        p.add(acoes, BorderLayout.EAST);
        return p;
    }
}
