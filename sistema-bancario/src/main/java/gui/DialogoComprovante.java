package gui;

import app.Aplicacao;
import arquivo.ExportadorComprovante;
import config.Configuracao;
import domain.Comprovante;
import gui.ds.Botao;
import gui.ds.Icones;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import util.Dinheiro;

/** Comprovante de uma transação: mostra os dados e exporta em TXT ou PDF (Q8). */
final class DialogoComprovante extends JDialog {
    private final Aplicacao app;
    private final Comprovante comprovante;
    private final JLabel aviso = Textos.legenda(" ");

    private DialogoComprovante(Component pai, Aplicacao app, Comprovante c) {
        super(pai == null ? null : SwingUtilities.getWindowAncestor(pai), "Comprovante", ModalityType.APPLICATION_MODAL);
        this.app = app;
        this.comprovante = c;
        setIconImages(Marca.icones());

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBackground(Tokens.fundo());
        raiz.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));

        JPanel topo = new JPanel(new BorderLayout(0, 4));
        topo.setOpaque(false);
        JLabel icone = new JLabel(Icones.icone(Icones.Nome.RECIBO, 32, Tokens.primaria()));
        icone.setHorizontalAlignment(SwingConstants.LEFT);
        JLabel valor = Textos.display(Dinheiro.formatar(c.valor()));
        topo.add(icone, BorderLayout.NORTH);
        topo.add(Textos.subtitulo(c.titulo()), BorderLayout.CENTER);
        topo.add(valor, BorderLayout.SOUTH);
        raiz.add(topo, BorderLayout.NORTH);

        JPanel linhas = new JPanel(new GridBagLayout());
        linhas.setOpaque(false);
        int y = 0;
        y = linha(linhas, y, "Protocolo", c.protocolo());
        y = linha(linhas, y, "Data e hora", c.dataHora().format(Ui.DATA_HORA));
        for (Comprovante.Linha l : c.detalhes()) y = linha(linhas, y, l.rotulo(), l.valor());
        if (c.tarifa() != null && c.tarifa().signum() > 0) y = linha(linhas, y, "Tarifa", Dinheiro.formatar(c.tarifa()));
        y = linha(linhas, y, "Autenticação", c.autenticacao());
        GridBagConstraints fim = new GridBagConstraints();
        fim.gridy = y;
        fim.weighty = 1;
        linhas.add(new JLabel(), fim);
        JPanel corpo = new gui.ds.Cartao().comConteudo(linhas);
        raiz.add(corpo, BorderLayout.CENTER);

        JPanel rodape = new JPanel(new BorderLayout(0, 8));
        rodape.setOpaque(false);
        PainelFluxo botoes = new PainelFluxo(java.awt.FlowLayout.RIGHT, 8, 6);
        botoes.add(Botao.secundario("Copiar texto", this::copiar).comIcone(Icones.Nome.COPIAR));
        botoes.add(Botao.secundario("Exportar TXT", () -> exportar(false)).comIcone(Icones.Nome.DOWNLOAD));
        botoes.add(Botao.secundario("Exportar PDF", () -> exportar(true)).comIcone(Icones.Nome.DOWNLOAD));
        botoes.add(Botao.primario("Fechar", this::dispose));
        rodape.add(aviso, BorderLayout.CENTER);
        rodape.add(botoes, BorderLayout.SOUTH);
        raiz.add(rodape, BorderLayout.SOUTH);

        setContentPane(raiz);
        getRootPane().registerKeyboardAction(e -> dispose(), javax.swing.KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setPreferredSize(new Dimension(600, 580));
        pack();
        setMinimumSize(new Dimension(560, 480));
        setLocationRelativeTo(pai);
    }

    private static int linha(JPanel p, int y, String rotulo, String valor) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new java.awt.Insets(4, 0, 4, 16);
        c.gridx = 0;
        p.add(Textos.suave(rotulo), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new java.awt.Insets(4, 0, 4, 0);
        JLabel v = Textos.corpo("<html><div style='width:300px'>" + escapar(valor) + "</div></html>");
        v.setToolTipText(valor);
        p.add(v, c);
        return y + 1;
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void copiar() {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(app.comprovantes.comoTexto(comprovante)), null);
        aviso.setText("Comprovante copiado para a área de transferência.");
    }

    private void exportar(boolean pdf) {
        Path pasta = Path.of(Configuracao.PASTA_EXPORTACAO);
        Ui.executar(this, () -> pdf ? ExportadorComprovante.exportarPdf(comprovante, pasta)
                : ExportadorComprovante.exportarTxt(comprovante, pasta), caminho ->
                aviso.setText("<html><div style='width:420px'>Comprovante gravado em " + escapar(caminho.toAbsolutePath().toString()) + "</div></html>"),
                causa -> Ui.erro(this, "Não foi possível gravar o comprovante em " + pasta.toAbsolutePath()
                        + ". Verifique se a pasta permite escrita e tente de novo.\nDetalhe: " + Ui.mensagem(causa)));
    }

    /** Cria o diálogo sem mostrá-lo (usado pelos testes e pelo gerador de prévias). */
    static DialogoComprovante criar(Component pai, Aplicacao app, Comprovante c) { return new DialogoComprovante(pai, app, c); }

    /** Busca o comprovante (fora da tela principal) e abre o diálogo. */
    static void mostrar(Component pai, Aplicacao app, String protocolo) {
        Ui.executar(pai, () -> app.comprovantes.gerar(protocolo), c -> new DialogoComprovante(pai, app, c).setVisible(true),
                causa -> Ui.erro(pai, Ui.mensagem(causa)));
    }
}
