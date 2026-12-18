package gui.mobile;

import domain.CartaoVirtual;
import domain.ContaCorrente;
import domain.DadosCartao;
import domain.StatusCartao;
import gui.ds.Alternador;
import gui.ds.CartaoVisual;
import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.datatransfer.StringSelection;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import util.Dinheiro;

/** Cartões virtuais: carrossel, bloqueio, limite, dados (com senha), compra simulada, cancelamento e criação. */
final class TelaCartoes extends Tela {
    private final Coluna col = new Coluna();
    private final Carrossel carrossel = new Carrossel(i -> montarDetalhes());
    private final JPanel detalhes = Folhas.coluna();
    private List<CartaoVirtual> cartoes = new ArrayList<>();
    private int selecionadoId = -1;

    TelaCartoes(AppCelular app) {
        super(app);
        add(Tela.rolagem(col), BorderLayout.CENTER);
    }

    @Override boolean atualizaAoVoltar() { return true; }

    @Override void aoMostrar() {
        if (!(app.conta() instanceof ContaCorrente)) {
            col.removeAll();
            col.add(Tela.esticar(titulo(false)));
            col.add(Tela.espaco(120));
            col.add(Tela.esticar(Folhas.vazio(Icones.Nome.CARTAO, "Só na conta corrente",
                    "Cartões virtuais são criados em contas correntes. Entre numa conta corrente para usar.")));
            col.revalidate();
            col.repaint();
            return;
        }
        int id = app.conta().getId();
        app.executar(() -> app.app.cartoes.cartoesDaConta(id), this::montar);
    }

    private JComponent titulo(boolean comMais) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(4, 24, 0, 24));
        p.add(Rotulo.titulo("Cartões"), BorderLayout.WEST);
        if (comMais) p.add(new BotaoRedondo(Icones.Nome.MAIS, "Criar cartão", this::criar, 40), BorderLayout.EAST);
        p.setPreferredSize(new Dimension(390, 48));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        return p;
    }

    private void montar(List<CartaoVirtual> lista) {
        cartoes = lista;
        col.removeAll();
        col.add(Tela.esticar(titulo(true)));
        col.add(Tela.espaco(12));
        if (lista.isEmpty()) {
            col.add(Tela.espaco(110));
            col.add(Tela.esticar(Folhas.vazio(Icones.Nome.CARTAO, "Nenhum cartão virtual",
                    "Crie um para compras on-line com limite próprio.")));
            col.add(Tela.espaco(16));
            JPanel p = new JPanel(new BorderLayout());
            p.setOpaque(false);
            p.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 24));
            p.add(BotaoApp.primario("Criar cartão", this::criar).icone(Icones.Nome.MAIS));
            p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            col.add(Tela.esticar(p));
        } else {
            String titular = app.nomeDoCliente();
            List<CartaoVisual> visuais = new ArrayList<>();
            int sel = 0;
            for (int i = 0; i < lista.size(); i++) {
                CartaoVirtual c = lista.get(i);
                CartaoVisual v = new CartaoVisual(c.apelido(), c.numeroMascarado(), c.validadeFormatada(), titular);
                v.bloqueado(c.status() == StatusCartao.BLOQUEADO);
                v.cancelado(c.status() == StatusCartao.CANCELADO);
                visuais.add(v);
                if (c.id() == selecionadoId) sel = i;
            }
            carrossel.dados(visuais, sel);
            carrossel.setAlignmentX(Component.LEFT_ALIGNMENT);
            col.add(carrossel);
            detalhes.setAlignmentX(Component.LEFT_ALIGNMENT);
            detalhes.setBorder(BorderFactory.createEmptyBorder(6, 24, 24, 24));
            col.add(detalhes);
            montarDetalhes();
        }
        col.revalidate();
        col.repaint();
    }

    private void montarDetalhes() {
        if (cartoes.isEmpty()) return;
        CartaoVirtual c = cartoes.get(carrossel.atual());
        selecionadoId = c.id();
        detalhes.removeAll();
        if (c.status() == StatusCartao.CANCELADO) {
            detalhes.add(Tela.esticar(new CartaoInfoApp(Icones.Nome.ALERTA, "Cartão cancelado",
                    "Não dá para reativar. Crie um novo quando precisar.")));
        } else {
            boolean bloqueado = c.status() == StatusCartao.BLOQUEADO;
            Superficie bloqueio = new Superficie(20, Cores::superficie, new BorderLayout(12, 0)).comBorda();
            bloqueio.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            JPanel t = Folhas.coluna();
            t.add(Rotulo.forte(bloqueado ? "Cartão bloqueado" : "Bloquear cartão"));
            t.add(Tela.espaco(2));
            t.add(Rotulo.legenda(bloqueado ? "Compras recusadas até desbloquear" : "Temporário e reversível"));
            bloqueio.add(t, BorderLayout.CENTER);
            JPanel a = new JPanel(new java.awt.GridBagLayout());
            a.setOpaque(false);
            a.add(new Alternador(bloqueado, novo -> alternarBloqueio(c, novo)));
            bloqueio.add(a, BorderLayout.EAST);
            bloqueio.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            detalhes.add(Tela.esticar(bloqueio));
            detalhes.add(Tela.espaco(12));

            Superficie limite = new Superficie(20, Cores::superficie, null).comBorda();
            limite.setLayout(new BoxLayout(limite, BoxLayout.Y_AXIS));
            limite.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            JPanel linha = new JPanel(new BorderLayout());
            linha.setOpaque(false);
            linha.add(Rotulo.forte("Limite do mês"), BorderLayout.WEST);
            linha.add(Rotulo.forte(Fmt.moeda(c.limiteMensal())), BorderLayout.EAST);
            linha.setAlignmentX(Component.LEFT_ALIGNMENT);
            limite.add(linha);
            limite.add(Tela.espaco(10));
            double fr = c.limiteMensal().signum() == 0 ? 0 : c.gastoNoMes().doubleValue() / c.limiteMensal().doubleValue();
            BarraUso barra = new BarraUso(fr);
            barra.setAlignmentX(Component.LEFT_ALIGNMENT);
            limite.add(barra);
            limite.add(Tela.espaco(8));
            Rotulo uso = Rotulo.legenda("Usado " + Fmt.moeda(c.gastoNoMes()) + " · disponível " + Fmt.moeda(c.disponivelNoMes()));
            uso.setAlignmentX(Component.LEFT_ALIGNMENT);
            limite.add(uso);
            limite.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
            detalhes.add(Tela.esticar(limite));
            detalhes.add(Tela.espaco(12));

            detalhes.add(Tela.esticar(new LinhaApp(Icones.Nome.OLHO, Cores::primaria, "Ver dados do cartão", "Pede a senha de transação",
                    null, Cores::texto, true).aoTocar(() -> verDados(c))));
            detalhes.add(Tela.esticar(new LinhaApp(Icones.Nome.ALVO, Cores::primaria, "Ajustar limite", "De R$ 50,00 a R$ 10.000,00",
                    null, Cores::texto, true).aoTocar(() -> ajustarLimite(c))));
            detalhes.add(Tela.esticar(new LinhaApp(Icones.Nome.COMPRA, Cores::primaria, "Simular compra", "Debita a conta como no uso real",
                    null, Cores::texto, true).aoTocar(() -> comprar(c))));
            detalhes.add(Tela.esticar(new LinhaApp(Icones.Nome.LIXEIRA, Cores::erro, "Cancelar cartão", "Definitivo",
                    null, Cores::texto, true).aoTocar(() -> cancelar(c))));
        }
        detalhes.revalidate();
        detalhes.repaint();
    }

    private void alternarBloqueio(CartaoVirtual c, boolean bloquear) {
        app.executar(() -> bloquear ? app.app.cartoes.bloquear(c.id()) : app.app.cartoes.desbloquear(c.id()), novo -> {
            app.toast(bloquear ? "Cartão " + c.apelido() + " bloqueado" : "Cartão " + c.apelido() + " desbloqueado", Tipo.SUCESSO);
            aoMostrar();
        }, m -> {
            app.mensagem("Não foi possível alterar o cartão", m, Tipo.ERRO);
            aoMostrar();
        });
    }

    private void verDados(CartaoVirtual c) {
        app.pedirSenha("Senha de transação", "Para mostrar o número completo e o CVV do cartão " + c.apelido() + ".", "Mostrar dados",
                senha -> app.executar(() -> app.app.cartoes.revelarDados(c.id(), senha), d -> mostrarDados(c, d),
                        m -> app.mensagem("Dados não exibidos", m, Tipo.ERRO)));
    }

    private void mostrarDados(CartaoVirtual c, DadosCartao d) {
        JPanel p = Folhas.coluna();
        Rotulo t = Rotulo.subtitulo(c.apelido());
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(t);
        p.add(Tela.espaco(14));
        p.add(Tela.esticar(dado("Número", d.numeroFormatado(), d.numeroCompleto())));
        p.add(Tela.esticar(dado("Validade", d.validade(), null)));
        p.add(Tela.esticar(dado("CVV", d.cvv(), d.cvv())));
        p.add(Tela.espaco(16));
        p.add(Tela.esticar(BotaoApp.primario("Ocultar", app::fecharFolha)));
        app.folha(p, true);
    }

    private JComponent dado(String rotulo, String valor, String copiavel) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        JPanel t = Folhas.coluna();
        t.add(Rotulo.legenda(rotulo));
        t.add(new Rotulo(valor, 20, true, Cores::texto));
        p.add(t, BorderLayout.CENTER);
        if (copiavel != null) {
            p.add(new BotaoRedondo(Icones.Nome.COPIAR, "Copiar " + rotulo.toLowerCase(), () -> {
                try {
                    java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(copiavel), null);
                    app.toast(rotulo + " copiado", Tipo.SUCESSO);
                } catch (RuntimeException e) {
                    app.toast("Não consegui copiar; anote o valor.", Tipo.AVISO);
                }
            }, 40), BorderLayout.EAST);
        }
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        return p;
    }

    /** Folha com um ou dois campos e um botão; erros do banco aparecem no último campo. */
    private interface Envio { void executar(BotaoApp botao); }

    private void formulario(String titulo, String explicacao, String rotuloBotao, Envio envio, CampoApp... campos) {
        JPanel p = Folhas.coluna();
        Rotulo t = Rotulo.subtitulo(titulo);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(t);
        p.add(Tela.espaco(6));
        Rotulo e = Rotulo.suave(Rotulo.html(explicacao, Folhas.LARGURA));
        e.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(e);
        for (CampoApp c : campos) {
            p.add(Tela.espaco(12));
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(c);
        }
        p.add(Tela.espaco(18));
        BotaoApp ok = BotaoApp.primario(rotuloBotao, null);
        ok.addActionListener(ev -> envio.executar(ok));
        for (CampoApp c : campos) c.campo().addActionListener(ev -> ok.doClick());
        p.add(Tela.esticar(ok));
        app.folha(p, true);
        javax.swing.SwingUtilities.invokeLater(campos[0]::pedirFoco);
    }

    /** Lê um valor digitado; null (com erro no campo) se não for um número. */
    private static BigDecimal ler(CampoApp campo) {
        try {
            return Dinheiro.ler(campo.texto());
        } catch (NumberFormatException e) {
            campo.erro("Digite um valor em reais, por exemplo 1500,00.");
            return null;
        }
    }

    private void criar() {
        CampoApp apelido = new CampoApp("Apelido", "Ex.: Assinaturas", false).limite(40);
        CampoApp limite = new CampoApp("Limite mensal (R$)", "1.000,00", false).limite(12);
        formulario("Novo cartão virtual", "Sem limite digitado, o cartão começa com R$ 1.000,00.", "Criar cartão", ok -> {
            apelido.erro(null);
            limite.erro(null);
            if (apelido.texto().isBlank()) { apelido.erro("Dê um apelido ao cartão, por exemplo \"Assinaturas\"."); return; }
            BigDecimal v = null;
            if (!limite.texto().isBlank() && (v = ler(limite)) == null) return;
            BigDecimal valor = v;
            ok.ocupado(true);
            int id = app.conta().getId();
            app.executar(() -> app.app.cartoes.criar(id, apelido.texto().trim(), valor), novo -> {
                app.fecharFolha();
                selecionadoId = novo.id();
                app.toast("Cartão " + novo.apelido() + " criado", Tipo.SUCESSO);
                aoMostrar();
            }, m -> { ok.ocupado(false); limite.erro(m); });
        }, apelido, limite);
    }

    private void ajustarLimite(CartaoVirtual c) {
        CampoApp limite = new CampoApp("Novo limite mensal (R$)", Dinheiro.numero(c.limiteMensal()), false).limite(12);
        formulario("Ajustar limite", "Limite atual: " + Fmt.moeda(c.limiteMensal()) + ". Vale de R$ 50,00 a R$ 10.000,00.", "Salvar limite", ok -> {
            limite.erro(null);
            BigDecimal v = ler(limite);
            if (v == null) return;
            ok.ocupado(true);
            app.executar(() -> app.app.cartoes.alterarLimite(c.id(), v), novo -> {
                app.fecharFolha();
                app.toast("Limite alterado para " + Fmt.moeda(novo.limiteMensal()), Tipo.SUCESSO);
                aoMostrar();
            }, m -> { ok.ocupado(false); limite.erro(m); });
        }, limite);
    }

    private void comprar(CartaoVirtual c) {
        CampoApp loja = new CampoApp("Estabelecimento", "Ex.: Livraria Central", false).limite(40);
        CampoApp valor = new CampoApp("Valor (R$)", "0,00", false).limite(12);
        formulario("Simular compra", "Debita a conta e conta no limite do cartão " + c.apelido() + ".", "Comprar", ok -> {
            loja.erro(null);
            valor.erro(null);
            if (loja.texto().isBlank()) { loja.erro("Digite o nome do estabelecimento."); return; }
            BigDecimal v = ler(valor);
            if (v == null) return;
            ok.ocupado(true);
            app.executar(() -> app.app.cartoes.comprar(c.id(), v, loja.texto().trim()), t -> {
                app.fecharFolha();
                app.empilhar(new TelaComprovante(app, t.protocolo(), true));
            }, m -> { ok.ocupado(false); valor.erro(m); });
        }, loja, valor);
    }

    private void cancelar(CartaoVirtual c) {
        app.confirmar("Cancelar o cartão " + c.apelido() + "?", "O cancelamento é definitivo: o cartão final " + c.final4()
                + " não poderá ser usado nem reativado.", "Cancelar cartão", true,
                () -> app.executar(() -> app.app.cartoes.cancelar(c.id()), novo -> {
                    app.toast("Cartão cancelado", Tipo.SUCESSO);
                    aoMostrar();
                }));
    }
}
