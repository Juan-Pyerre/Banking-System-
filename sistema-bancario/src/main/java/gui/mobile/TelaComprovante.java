package gui.mobile;

import arquivo.ExportadorComprovante;
import config.Configuracao;
import domain.Comprovante;
import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Comprovante de qualquer transação, com exportação para PDF (e TXT). */
final class TelaComprovante extends Tela {
    private final String protocolo;
    private final boolean aposOperacao;
    private final Coluna col = new Coluna();
    private Comprovante comprovante;

    /** @param aposOperacao true quando aberto logo depois de uma operação (mostra "Concluir"). */
    TelaComprovante(AppCelular app, String protocolo, boolean aposOperacao) {
        super(app);
        this.protocolo = protocolo;
        this.aposOperacao = aposOperacao;
        add(cabecalho("Comprovante"), BorderLayout.NORTH);
        col.setBorder(BorderFactory.createEmptyBorder(4, 24, 24, 24));
        add(Tela.rolagem(col), BorderLayout.CENTER);
        col.add(Tela.esticar(Rotulo.suave("Carregando comprovante…")));
    }

    @Override boolean mostraAbas() { return false; }

    @Override void aoMostrar() {
        if (comprovante != null) return;
        app.executar(() -> app.app.comprovantes.gerar(protocolo), c -> { comprovante = c; montar(); },
                m -> { col.removeAll(); col.add(Tela.esticar(Rotulo.suave(Rotulo.html(m, 330)))); col.revalidate(); col.repaint(); });
    }

    private void montar() {
        Comprovante c = comprovante;
        col.removeAll();
        boolean entrada = c.titulo().toLowerCase().contains("receb") || c.titulo().toLowerCase().contains("depósito") || c.titulo().toLowerCase().contains("deposito");

        col.add(Tela.centrado(new Emblema(Icones.Nome.CHECK, Cores::sucessoFundo, Cores::sucesso, 64)));
        col.add(Tela.espaco(12));
        col.add(Tela.centrado(Rotulo.subtitulo(c.titulo())));
        col.add(Tela.espaco(4));
        col.add(Tela.centrado(new Rotulo(Fmt.moeda(c.valor()), 34, true, entrada ? Cores::sucesso : Cores::texto)));
        col.add(Tela.centrado(Rotulo.suave(Fmt.dataCompleta(c.dataHora()))));
        col.add(Tela.espaco(18));

        Superficie cartao = new Superficie(24, Cores::superficie, new BorderLayout()).comBorda();
        JPanel linhas = new JPanel();
        linhas.setOpaque(false);
        linhas.setLayout(new BoxLayout(linhas, BoxLayout.Y_AXIS));
        linhas.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        if (c.tarifa() != null && c.tarifa().signum() > 0) linhas.add(linha("Tarifa", Fmt.moeda(c.tarifa())));
        for (Comprovante.Linha l : c.detalhes()) linhas.add(linha(l.rotulo(), l.valor()));
        linhas.add(linha("Protocolo", c.protocolo()));
        linhas.add(linha("Autenticação", c.autenticacao()));
        cartao.add(linhas, BorderLayout.CENTER);
        cartao.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(cartao);
        col.add(Tela.espaco(18));

        col.add(Tela.esticar(BotaoApp.primario("Exportar PDF", this::exportarPdf).icone(Icones.Nome.DOWNLOAD)));
        col.add(Tela.espaco(8));
        JPanel dois = new JPanel(new java.awt.GridLayout(1, 2, 8, 0));
        dois.setOpaque(false);
        dois.add(BotaoApp.secundario("Exportar TXT", this::exportarTxt).icone(Icones.Nome.RECIBO));
        dois.add(BotaoApp.secundario("Copiar código", this::copiar).icone(Icones.Nome.COPIAR));
        dois.setAlignmentX(Component.LEFT_ALIGNMENT);
        dois.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 52));
        col.add(dois);
        if (aposOperacao) {
            col.add(Tela.espaco(8));
            col.add(Tela.esticar(BotaoApp.fantasma("Concluir", app::voltarAoInicioDaAba)));
        }
        col.revalidate();
        col.repaint();
    }

    /** Rótulo à esquerda e valor à direita; valores longos vão embaixo do rótulo, quebrando linha. */
    private static JPanel linha(String rotulo, String valor) {
        boolean longo = new Rotulo(valor, 15, true, Cores::texto).getPreferredSize().width > 170;
        JPanel p = new JPanel(new BorderLayout(12, 2));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        Rotulo r = Rotulo.suave(rotulo);
        p.add(r, longo ? BorderLayout.NORTH : BorderLayout.WEST);
        boolean quebra = new Rotulo(valor, 15, true, Cores::texto).getPreferredSize().width > 290;
        Rotulo v = Rotulo.forte(quebra ? Rotulo.html(valor, 290) : valor);
        v.setHorizontalAlignment(longo ? SwingConstants.LEFT : SwingConstants.RIGHT);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private void copiar() {
        try {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(comprovante.protocolo()), null);
            app.toast("Protocolo copiado", Tipo.SUCESSO);
        } catch (RuntimeException e) {
            app.toast("Não consegui acessar a área de transferência. Selecione e copie o protocolo manualmente.", Tipo.AVISO);
        }
    }

    private void exportarPdf() { exportar(true); }

    private void exportarTxt() { exportar(false); }

    private void exportar(boolean pdf) {
        Comprovante c = comprovante;
        app.executar(() -> {
            try {
                Path pasta = Path.of(Configuracao.PASTA_EXPORTACAO);
                return (pdf ? ExportadorComprovante.exportarPdf(c, pasta) : ExportadorComprovante.exportarTxt(c, pasta)).toAbsolutePath();
            } catch (IOException e) {
                throw new domain.BancoException("Não consegui gravar o arquivo em \"" + Configuracao.PASTA_EXPORTACAO + "\": " + e.getMessage()
                        + ". Confira se a pasta existe e se há espaço no disco.");
            }
        }, caminho -> app.mensagem("Comprovante salvo", "Gravei o " + (pdf ? "PDF" : "TXT") + " em:\n" + caminho, Tipo.SUCESSO),
                m -> app.mensagem("Não foi possível exportar", m, Tipo.ERRO));
    }
}
