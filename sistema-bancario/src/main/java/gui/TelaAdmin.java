package gui;

import app.Aplicacao;
import gui.ds.Icones;
import gui.ds.Textos;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Área do administrador: menu lateral com uma seção por assunto, para não misturar tudo numa tela só. */
class TelaAdmin extends JPanel {
    static final String[][] SECOES = {
        {"visao", "Visão geral"}, {"contas", "Clientes e contas"}, {"alertas", "Alertas e segurança"},
        {"simulacao", "Simulação concorrente"}, {"importacao", "Importar operações"}, {"rendimento", "Rendimento da poupança"},
        {"config", "Configurações"}
    };

    private final Aplicacao app;
    private final Consumer<String> aoMudar;
    private final CardLayout cards = new CardLayout();
    private final JPanel area = new JPanel(cards);
    private final Map<String, JComponent> criadas = new LinkedHashMap<>();
    private final Map<String, Atualizavel> atualizaveis = new LinkedHashMap<>();
    private PainelMenuLateral menuLateral;

    TelaAdmin(Aplicacao app, String secaoInicial, Consumer<String> aoMudar) {
        super(new BorderLayout());
        this.app = app;
        this.aoMudar = aoMudar;
        setOpaque(false);
        area.setOpaque(false);
        add(criarMenu(), BorderLayout.WEST);
        add(area, BorderLayout.CENTER);
        mostrar(secaoInicial == null ? "visao" : secaoInicial);
    }

    private JPanel criarMenu() {
        PainelMenuLateral menu = new PainelMenuLateral(this::mostrar);
        menuLateral = menu;
        menu.setPreferredSize(new Dimension(250, 10));
        JLabel titulo = Textos.legenda("ADMINISTRAÇÃO");
        titulo.setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_2, Tokens.ESP_2, Tokens.ESP_3, 0));
        menu.adicionar(titulo);
        Icones.Nome[] icones = {Icones.Nome.GRAFICO, Icones.Nome.PERFIL, Icones.Nome.ALERTA, Icones.Nome.RELOGIO,
                Icones.Nome.DOWNLOAD, Icones.Nome.CARTEIRA, Icones.Nome.CONFIG};
        for (int i = 0; i < SECOES.length; i++) menu.item(SECOES[i][0], SECOES[i][1], icones[i]);
        return menu;
    }
    /** Cria a seção (uma única vez) e a devolve. Também usada pelos testes. */
    JComponent criarSecao(String id) {
        JComponent corpo;
        String titulo, subtitulo;
        switch (id) {
            case "contas" -> {
                SecaoContas s = new SecaoContas(app);
                atualizaveis.put(id, s);
                corpo = s;
                titulo = "Clientes e contas";
                subtitulo = "Cadastre clientes, abra contas e use as ações da conta selecionada: ver extrato, bloquear, desbloquear ou encerrar.";
            }
            case "alertas" -> {
                SecaoAlertas s = new SecaoAlertas(app);
                atualizaveis.put(id, s);
                corpo = s;
                titulo = "Alertas e segurança";
                subtitulo = "Tudo o que o sistema sinalizou: fraudes suspeitas, operações duplicadas, bloqueios, saldo baixo, limites e metas.";
            }
            case "simulacao" -> {
                corpo = new PainelSimulacao(app);
                titulo = "Simulação concorrente";
                subtitulo = "Várias threads operando as mesmas contas ao mesmo tempo. Compare o resultado sem e com sincronização, e veja um deadlock acontecer e ser corrigido.";
            }
            case "importacao" -> {
                corpo = new PainelImportacao(app);
                titulo = "Importar operações";
                subtitulo = "Execute vários depósitos, saques e transferências de uma vez a partir de um arquivo CSV, com relatório de sucessos e falhas.";
            }
            case "rendimento" -> {
                corpo = new PainelPoupanca(app);
                titulo = "Rendimento da poupança";
                subtitulo = "Aplique o rendimento agora ou deixe o agendador aplicar periodicamente, em outra thread, junto das demais operações.";
            }
            case "config" -> {
                corpo = new SecaoConfiguracoes(app);
                titulo = "Configurações";
                subtitulo = "Aparência do sistema, senha do administrador e os parâmetros em vigor.";
            }
            default -> {
                SecaoVisaoGeral s = new SecaoVisaoGeral(app, this::mostrar);
                atualizaveis.put("visao", s);
                corpo = s;
                titulo = "Visão geral";
                subtitulo = "Os números do banco agora e o que merece sua atenção.";
            }
        }
        return Secao.com(titulo, subtitulo, corpo);
    }

    void mostrar(String id) {
        JComponent secao = criadas.get(id);
        if (secao == null) {
            secao = criarSecao(id);
            Ui.estilizar(secao);
            criadas.put(id, secao);
            area.add(secao, id);
        }
        cards.show(area, id);
        menuLateral.selecionar(id);
        Atualizavel a = atualizaveis.get(id);
        if (a != null) a.atualizar();
        aoMudar.accept(id);
    }
}
