package gui.mobile;

import domain.ChavePix;
import domain.DestinoPix;
import domain.ResultadoPix;
import domain.TipoChavePix;
import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.datatransfer.StringSelection;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Pix: enviar por chave (em passos) e administrar as minhas chaves. */
final class TelaPix extends Tela {
    private final Coluna col = new Coluna();
    private final JPanel conteudo = Folhas.coluna();
    private final CampoApp chave = new CampoApp("Chave Pix de quem vai receber", "CPF, e-mail, celular ou chave aleatória", false).limite(80);
    private final BotaoApp consultar;
    private final Segmentos abas;

    TelaPix(AppCelular app) {
        super(app);
        consultar = BotaoApp.primario("Consultar chave", this::consultar);
        col.setBorder(BorderFactory.createEmptyBorder(4, 24, 24, 24));
        Rotulo titulo = Rotulo.titulo("Pix");
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(titulo);
        col.add(Tela.espaco(14));
        abas = new Segmentos(0, i -> montar(), "Enviar", "Minhas chaves");
        abas.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(abas);
        col.add(Tela.espaco(18));
        conteudo.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(conteudo);
        add(Tela.rolagem(col), BorderLayout.CENTER);
        chave.campo().addActionListener(e -> consultar());
    }

    @Override void aoMostrar() { montar(); }

    /** Para testes e prévias: troca entre "Enviar" (0) e "Minhas chaves" (1). */
    void mostrarAba(int i) {
        abas.escolher(i);
    }

    private void montar() {
        conteudo.removeAll();
        if (abas.escolhida() == 0) montarEnvio();
        else montarChaves();
        conteudo.revalidate();
        conteudo.repaint();
    }

    // ------------------------------------------------------------------ enviar
    private void montarEnvio() {
        chave.erro(null);
        chave.setAlignmentX(Component.LEFT_ALIGNMENT);
        conteudo.add(chave);
        conteudo.add(Tela.espaco(14));
        conteudo.add(Tela.esticar(consultar));
        conteudo.add(Tela.espaco(18));
        conteudo.add(Tela.esticar(new CartaoInfoApp(Icones.Nome.CADEADO, "Você confere antes de enviar",
                "Mostramos o nome e a conta de quem recebe.")));
    }

    private void consultar() {
        chave.erro(null);
        String k = chave.texto().trim();
        if (k.isEmpty()) {
            chave.erro("Digite a chave Pix: CPF, e-mail, celular com DDD ou a chave aleatória.");
            return;
        }
        consultar.ocupado(true);
        app.executar(() -> app.app.pix.consultarChave(k), d -> {
            consultar.ocupado(false);
            if (d.contaId() == app.conta().getId()) {
                chave.erro("Essa chave é desta própria conta. Use a chave de outra pessoa.");
                return;
            }
            pedirValor(d);
        }, m -> {
            consultar.ocupado(false);
            chave.erro(m);
        });
    }

    private void pedirValor(DestinoPix d) {
        CampoApp mensagem = new CampoApp("Mensagem (opcional)", "Até 140 caracteres", false).limite(140);
        TelaValor[] tela = new TelaValor[1];
        tela[0] = new TelaValor(app, "Enviar Pix", new CartaoInfoApp(Icones.Nome.PIX, d.nomeMascarado(),
                d.tipoConta() + " · conta " + d.contaId() + " · " + d.chave().tipo().rotulo()), mensagem, "Continuar",
                v -> confirmar(tela[0], d, v, mensagem.texto().trim()));
        tela[0].apoio("Saldo disponível: " + Fmt.moeda(app.conta().saldoDisponivel()));
        app.empilhar(tela[0]);
    }

    private void confirmar(TelaValor tela, DestinoPix d, BigDecimal v, String mensagem) {
        app.confirmar("Confirmar Pix", "Enviar " + Fmt.moeda(v) + " para " + d.nomeMascarado() + " (conta " + d.contaId() + ")?"
                + (mensagem.isEmpty() ? "" : "\nMensagem: " + mensagem), "Enviar Pix", false, () -> {
                    if (app.app.banco.exigeSenhaReforcada(v)) {
                        app.pedirSenha("Senha de transação", "Pix a partir de " + Fmt.moeda(config.Configuracao.LIMITE_VALOR_ALTO)
                                + " pede a senha de transação.", "Enviar Pix", s -> enviar(tela, d, v, mensagem, s));
                    } else {
                        enviar(tela, d, v, mensagem, null);
                    }
                });
    }

    private void enviar(TelaValor tela, DestinoPix d, BigDecimal v, String mensagem, String senha) {
        tela.botao().ocupado(true);
        int origem = app.conta().getId();
        app.executar(() -> app.app.pix.enviar(origem, d.chave().valor(), v, senha, mensagem.isEmpty() ? null : mensagem), (ResultadoPix r) -> {
            tela.botao().ocupado(false);
            chave.texto("");
            app.concluirComComprovante(r.enviada().protocolo());
        }, m -> {
            tela.botao().ocupado(false);
            app.mensagem("Pix não enviado", m, Tipo.ERRO);
        });
    }

    // ------------------------------------------------------------------ minhas chaves
    private void montarChaves() {
        Rotulo carregando = Rotulo.suave("Carregando chaves…");
        conteudo.add(Tela.esticar(carregando));
        int id = app.conta().getId();
        app.executar(() -> app.app.pix.chavesDaConta(id), this::listarChaves, m -> {
            carregando.setText(Rotulo.html(m, 320));
        });
    }

    private void listarChaves(List<ChavePix> chaves) {
        if (abas.escolhida() != 1) return;
        conteudo.removeAll();
        if (chaves.isEmpty()) {
            conteudo.add(Tela.esticar(new CartaoInfoApp(Icones.Nome.CHAVE, "Nenhuma chave ainda", "Cadastre uma para receber Pix.")));
            conteudo.add(Tela.espaco(14));
        }
        for (ChavePix c : chaves) {
            conteudo.add(Tela.esticar(linhaDaChave(c)));
            conteudo.add(Tela.espaco(10));
        }
        conteudo.add(Tela.espaco(6));
        BotaoApp nova = BotaoApp.primario("Cadastrar chave", this::cadastrar).icone(Icones.Nome.MAIS);
        nova.setEnabled(chaves.size() < 5);
        conteudo.add(Tela.esticar(nova));
        conteudo.add(Tela.espaco(10));
        Rotulo conta = Rotulo.legenda(chaves.size() + " de 5 chaves usadas" + (chaves.size() >= 5 ? ". Remova uma para cadastrar outra." : "."));
        conteudo.add(Tela.esticar(conta));
        conteudo.revalidate();
        conteudo.repaint();
    }

    private JComponent linhaDaChave(ChavePix c) {
        Superficie s = new Superficie(20, Cores::superficie, new BorderLayout(8, 0)).comBorda();
        s.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 10));
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(Rotulo.legenda(c.tipo().rotulo()));
        t.add(Tela.espaco(3));
        String v = c.valorFormatado();
        t.add(new Rotulo(v.length() > 24 ? v.substring(0, 22) + "…" : v, 15, true, Cores::texto));
        s.add(t, BorderLayout.CENTER);
        JPanel botoes = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
        botoes.setOpaque(false);
        botoes.add(new BotaoRedondo(Icones.Nome.COPIAR, "Copiar chave", () -> copiar(v), 40));
        botoes.add(new BotaoRedondo(Icones.Nome.LIXEIRA, "Remover chave", () -> remover(c), 40));
        s.add(botoes, BorderLayout.EAST);
        s.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 64));
        return s;
    }

    private void copiar(String valor) {
        try {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(valor), null);
            app.toast("Chave copiada", Tipo.SUCESSO);
        } catch (RuntimeException e) {
            app.toast("Não consegui copiar; anote a chave manualmente.", Tipo.AVISO);
        }
    }

    private void remover(ChavePix c) {
        app.confirmar("Remover chave?", "Quem usar " + c.valorFormatado() + " não conseguirá mais enviar Pix para esta conta.",
                "Remover chave", true, () -> {
                    int id = app.conta().getId();
                    app.executar(() -> { app.app.pix.removerChave(id, c.valor()); return true; },
                            ok -> { app.toast("Chave removida", Tipo.SUCESSO); montar(); });
                });
    }

    private void cadastrar() {
        JPanel p = Folhas.coluna();
        Rotulo t = Rotulo.subtitulo("Nova chave Pix");
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(t);
        p.add(Tela.espaco(14));
        TipoChavePix[] tipos = {TipoChavePix.CPF, TipoChavePix.EMAIL, TipoChavePix.CELULAR, TipoChavePix.ALEATORIA};
        String[] dicas = {"Os 11 números do CPF", "nome@exemplo.com", "DDD e número", "Gerada automaticamente"};
        CampoApp valor = new CampoApp("Chave", dicas[0], false).limite(80);
        Rotulo explicacao = Rotulo.suave(Rotulo.html("O banco cria uma chave aleatória para você.", Folhas.LARGURA));
        int[] escolhido = {0};
        CampoApp[] campo = {valor};
        JPanel area = Folhas.coluna();
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        valor.setAlignmentX(Component.LEFT_ALIGNMENT);
        area.add(valor);
        Segmentos seg = new Segmentos(0, i -> {
            escolhido[0] = i;
            area.removeAll();
            if (tipos[i] == TipoChavePix.ALEATORIA) {
                area.add(explicacao);
            } else {
                campo[0] = new CampoApp("Chave", dicas[i], false).limite(80);
                campo[0].setAlignmentX(Component.LEFT_ALIGNMENT);
                area.add(campo[0]);
            }
            area.revalidate();
            area.repaint();
        }, "CPF", "E-mail", "Celular", "Aleatória");
        seg.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(seg);
        p.add(Tela.espaco(14));
        p.add(area);
        p.add(Tela.espaco(18));
        BotaoApp ok = BotaoApp.primario("Cadastrar", null);
        ok.addActionListener(e -> {
            TipoChavePix tipo = tipos[escolhido[0]];
            String v = tipo == TipoChavePix.ALEATORIA ? null : campo[0].texto().trim();
            if (v != null && v.isEmpty()) {
                campo[0].erro("Preencha a chave antes de cadastrar.");
                return;
            }
            ok.ocupado(true);
            int id = app.conta().getId();
            app.executar(() -> app.app.pix.cadastrarChave(id, tipo, v), c -> {
                app.fecharFolha();
                app.toast("Chave " + tipo.rotulo() + " cadastrada", Tipo.SUCESSO);
                montar();
            }, m -> {
                ok.ocupado(false);
                if (tipo == TipoChavePix.ALEATORIA) app.mensagem("Chave não cadastrada", m, Tipo.ERRO);
                else campo[0].erro(m);
            });
        });
        p.add(Tela.esticar(ok));
        app.folha(p, true);
    }
}
