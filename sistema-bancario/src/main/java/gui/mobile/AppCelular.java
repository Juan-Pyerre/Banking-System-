package gui.mobile;

import app.Aplicacao;
import domain.BancoException;
import domain.Conta;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * O "sistema" do celular: guarda a conta aberta, a navegação (uma pilha por aba), a barra de abas, as folhas
 * inferiores e os avisos. As telas conversam com ele para navegar e mostrar mensagens.
 */
final class AppCelular extends JPanel {
    static final int LARGURA = 390;
    static final int ALTURA = 844;
    static final int RAIO_TELA = 44;

    final Aplicacao app;
    private Conta conta;

    private final JPanel base = new JPanel(new java.awt.BorderLayout());
    private final BarraStatus status = new BarraStatus();
    private final JPanel centro = new JPanel(new CardLayout());
    private final BarraAbas barraAbas = new BarraAbas(this::abrirAba);
    private final Navegador navAcesso = new Navegador(this::pilhaMudou);
    private final Map<Aba, Navegador> navegadores = new EnumMap<>(Aba.class);
    private Aba abaAtual = Aba.INICIO;
    private boolean logado;
    private boolean saldoOculto;

    private final Folha folha = new Folha();
    private final AvisoFlutuante aviso = new AvisoFlutuante();
    private final Sessao sessao;

    AppCelular(Aplicacao app, Component raiz) {
        super(null);
        this.app = app;
        this.sessao = new Sessao(this, raiz);
        setOpaque(false);
        setPreferredSize(new Dimension(LARGURA, ALTURA));

        base.setOpaque(false);
        centro.setOpaque(false);
        centro.add(navAcesso, "acesso");
        for (Aba a : Aba.values()) {
            Navegador n = new Navegador(this::pilhaMudou);
            navegadores.put(a, n);
            centro.add(n, a.name());
        }
        base.add(status, java.awt.BorderLayout.NORTH);
        base.add(centro, java.awt.BorderLayout.CENTER);
        base.add(barraAbas, java.awt.BorderLayout.SOUTH);
        barraAbas.setVisible(false);

        add(aviso);
        add(folha);
        add(base);
    }

    // ------------------------------------------------------------------ layout e pintura
    @Override public boolean isOptimizedDrawingEnabled() { return false; }

    /* Toda repintura de um filho passa por aqui, para nada escapar dos cantos arredondados da tela. */
    @Override protected boolean isPaintingOrigin() { return true; }

    @Override public void paint(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.clip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), RAIO_TELA * 2, RAIO_TELA * 2));
        super.paint(g);
        g.dispose();
    }

    @Override public void doLayout() {
        base.setBounds(0, 0, getWidth(), getHeight());
        folha.setBounds(0, 0, getWidth(), getHeight());
        aviso.setBounds(0, BarraStatus.ALTURA, getWidth(), 76);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setColor(Cores.fundo());
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), RAIO_TELA * 2, RAIO_TELA * 2));
        g.dispose();
    }

    /** O fundo atrás das telas e da barra de status. */
    JComponent fundoDaBase() { return base; }

    // ------------------------------------------------------------------ estado
    Conta conta() { return conta; }

    boolean logado() { return logado; }

    Aba abaAtual() { return abaAtual; }

    /** O olho do saldo vale para o app todo, até sair da conta. */
    boolean saldoOculto() { return saldoOculto; }

    void saldoOculto(boolean oculto) { this.saldoOculto = oculto; }

    String nomeDoCliente() {
        try {
            return app.banco.obterCliente(conta.getClienteId()).getNome();
        } catch (RuntimeException e) {
            return "Cliente";
        }
    }

    /** Abre o app já logado na conta (usado ao vir do desktop). */
    void entrar(Conta c) {
        this.conta = c;
        this.logado = true;
        folha.fechar();
        for (Aba a : Aba.values()) {
            Navegador n = navegadores.get(a);
            n.raiz(raizDaAba(a));
        }
        abaAtual = Aba.INICIO;
        barraAbas.atual(abaAtual);
        ((CardLayout) centro.getLayout()).show(centro, abaAtual.name());
        pilhaMudou();
        sessao.iniciar();
        revalidate();
        repaint();
    }

    /** Volta para a tela de Acesso (sair ou sessão expirada). */
    void sair(String mensagemOuNull) {
        sessao.parar();
        folha.fechar();
        this.conta = null;
        this.logado = false;
        this.saldoOculto = false;
        irParaAcesso(mensagemOuNull);
    }

    void irParaAcesso(String mensagemOuNull) {
        navAcesso.raiz(new TelaAcesso(this, mensagemOuNull));
        ((CardLayout) centro.getLayout()).show(centro, "acesso");
        barraAbas.setVisible(false);
        revalidate();
        repaint();
    }

    private Tela raizDaAba(Aba a) {
        return switch (a) {
            case INICIO -> new TelaInicio(this);
            case PIX -> new TelaPix(this);
            case CARTOES -> new TelaCartoes(this);
            case EXTRATO -> new TelaExtrato(this);
            case PERFIL -> new TelaPerfil(this);
        };
    }

    // ------------------------------------------------------------------ navegação
    private Navegador navAtual() { return logado ? navegadores.get(abaAtual) : navAcesso; }

    void abrirAba(Aba a) {
        if (!logado) return;
        if (a == abaAtual) {
            navegadores.get(a).voltarAoInicio();
            return;
        }
        abaAtual = a;
        barraAbas.atual(a);
        ((CardLayout) centro.getLayout()).show(centro, a.name());
        Tela t = navegadores.get(a).topo();
        if (t != null) t.aoMostrar();
        pilhaMudou();
    }

    /** Ignorado se a sessão acabou enquanto a resposta de uma operação estava a caminho. */
    void empilhar(Tela t) { if (logado) navAtual().empilhar(t); }

    /** Abre uma tela de detalhe numa aba específica (a aba passa a ser a atual). */
    void irPara(Aba a, Tela t) {
        if (a != abaAtual) abrirAba(a);
        navegadores.get(a).empilhar(t);
    }

    void voltar() { navAtual().voltar(); }

    /** Depois de uma operação: desfaz os passos (não dá para "voltar" e repetir o envio) e mostra o comprovante. */
    void concluirComComprovante(String protocolo) {
        if (!logado) return;
        navAtual().voltarAoInicio();
        navAtual().empilhar(new TelaComprovante(this, protocolo, true));
    }

    void voltarAoInicioDaAba() { navAtual().voltarAoInicio(); }

    /** Recarrega a tela do topo da aba atual. */
    void recarregar() {
        Tela t = navAtual().topo();
        if (t != null) t.aoMostrar();
    }

    /** Para os testes. */
    Sessao sessao() { return sessao; }

    /** Ao voltar para a janela do app: o que foi feito no desktop aparece nas telas de consulta. */
    void atualizarAoVoltar() {
        if (!logado || folha.aberta()) return;
        Tela t = navAtual().topo();
        if (t != null && t.atualizaAoVoltar()) t.aoMostrar();
    }

    private void pilhaMudou() {
        if (!logado) { barraAbas.setVisible(false); return; }
        Navegador n = navegadores.get(abaAtual);
        Tela t = n.topo();
        barraAbas.setVisible(t == null || (n.profundidade() <= 1 && t.mostraAbas()));
        base.revalidate();
        base.repaint();
    }

    /** Depois de trocar o tema: as cores se atualizam sozinhas; as telas refazem o que dependia de dados. */
    void temaMudou() {
        for (Navegador n : navegadores.values()) {
            Tela t = n.topo();
            if (t != null) t.aoTema();
        }
        Tela t = navAcesso.topo();
        if (t != null) t.aoTema();
        repaint();
    }

    // ------------------------------------------------------------------ folha e avisos
    void folha(JComponent conteudo, boolean cancelavel) { folha.mostrar(conteudo, cancelavel, null); }

    void fecharFolha() { folha.fechar(); }

    boolean folhaAberta() { return folha.aberta(); }

    void mensagem(String titulo, String texto, Tipo tipo) {
        folha.mostrar(Folhas.mensagem(this, titulo, texto, tipo, "Entendi", null), true, null);
    }

    void mensagem(String titulo, String texto, Tipo tipo, Runnable aoOk) {
        folha.mostrar(Folhas.mensagem(this, titulo, texto, tipo, "Continuar", aoOk), false, null);
    }

    void confirmar(String titulo, String texto, String rotuloOk, boolean perigo, Runnable aoConfirmar) {
        folha.mostrar(Folhas.confirmar(this, titulo, texto, rotuloOk, perigo, aoConfirmar), true, null);
    }

    void pedirSenha(String titulo, String texto, String rotuloOk, Consumer<String> aoOk) {
        folha.mostrar(Folhas.senha(this, titulo, texto, rotuloOk, aoOk), true, null);
    }

    void toast(String texto, Tipo tipo) { aviso.mostrar(texto, tipo); }

    // ------------------------------------------------------------------ trabalho fora da EDT
    /** Roda {@code trabalho} fora da tela e devolve o resultado (ou a mensagem de erro) na EDT. */
    <T> void executar(Supplier<T> trabalho, Consumer<T> aoConcluir, Consumer<String> aoFalhar) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() { return trabalho.get(); }

            @Override protected void done() {
                try {
                    T r = get();
                    aoConcluir.accept(r);
                } catch (java.util.concurrent.ExecutionException e) {
                    aoFalhar.accept(mensagemDe(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** Variante sem tratamento de erro específico: mostra o erro numa folha. */
    <T> void executar(Supplier<T> trabalho, Consumer<T> aoConcluir) {
        executar(trabalho, aoConcluir, m -> mensagem("Não foi possível concluir", m, Tipo.ERRO));
    }

    static String mensagemDe(Throwable t) {
        if (t instanceof BancoException) return t.getMessage();
        if (t == null) return "Algo inesperado aconteceu. Tente de novo; se repetir, avise o administrador.";
        String m = t.getMessage();
        return "Algo inesperado aconteceu" + (m == null || m.isBlank() ? "" : " (" + m + ")") + ". Tente de novo; se repetir, avise o administrador.";
    }

    /** Janela que contém o app (para o monitor de inatividade). */
    void aoFechar() { sessao.parar(); }

    // ------------------------------------------------------------------ aviso flutuante (toast)
    private static final class AvisoFlutuante extends JComponent {
        private String texto = "";
        private Tipo tipo = Tipo.INFO;
        private final Timer esconder = new Timer(2800, e -> setVisible(false));

        AvisoFlutuante() {
            setVisible(false);
            esconder.setRepeats(false);
        }

        void mostrar(String t, Tipo tp) {
            this.texto = t;
            this.tipo = tp;
            setVisible(true);
            esconder.restart();
            repaint();
        }

        @Override public boolean contains(int x, int y) { return false; }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tela.qualidade(g);
            g.setFont(Cores.fonte(14, true));
            java.awt.FontMetrics fm = g.getFontMetrics();
            int largura = Math.min(getWidth() - 40, fm.stringWidth(texto) + 56);
            int x = (getWidth() - largura) / 2;
            g.setColor(new Color(0, 0, 0, 40));
            g.fillRoundRect(x, 6, largura, 46, 46, 46);
            g.setColor(Cores.superficieAlta());
            g.fillRoundRect(x, 2, largura, 46, 46, 46);
            g.setColor(tipo.cor());
            g.fillOval(x + 14, 2 + 17, 12, 12);
            g.setColor(Cores.texto());
            String t = texto;
            while (fm.stringWidth(t) > largura - 52 && t.length() > 4) t = t.substring(0, t.length() - 2);
            if (!t.equals(texto)) t += "…";
            g.drawString(t, x + 36, 2 + (46 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }
}
