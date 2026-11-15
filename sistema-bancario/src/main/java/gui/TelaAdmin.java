package gui;

import app.Aplicacao;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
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
    private final Map<String, ItemMenu> itens = new LinkedHashMap<>();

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
        JPanel menu = new JPanel();
        menu.setBackground(Ui.NOITE);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        menu.setPreferredSize(new Dimension(250, 10));
        JLabel titulo = new JLabel("ADMINISTRAÇÃO");
        titulo.setForeground(Ui.CIANO);
        titulo.setFont(Ui.fonte(Font.BOLD, 12));
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 10, 12, 0));
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(titulo);
        for (String[] s : SECOES) {
            ItemMenu item = new ItemMenu(s[1]);
            item.addActionListener(e -> mostrar(s[0]));
            item.setAlignmentX(LEFT_ALIGNMENT);
            itens.put(s[0], item);
            menu.add(item);
            menu.add(javax.swing.Box.createVerticalStrut(4));
        }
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
        itens.forEach((chave, item) -> item.setSelecionado(chave.equals(id)));
        Atualizavel a = atualizaveis.get(id);
        if (a != null) a.atualizar();
        aoMudar.accept(id);
    }

    /** Botão do menu lateral. */
    private static final class ItemMenu extends JButton {
        private boolean selecionado;

        ItemMenu(String texto) {
            super(texto);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(Ui.fonte(Font.BOLD, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(226, 42));
        }

        void setSelecionado(boolean s) {
            selecionado = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            if (selecionado) {
                g.setColor(Ui.ROXO_PROFUNDO);
                g.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
                g.setColor(Ui.CIANO);
                g.fillRoundRect(0, 9, 4, h - 18, 4, 4);
            } else if (getModel().isRollover()) {
                g.setColor(new Color(255, 255, 255, 22));
                g.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            }
            g.setFont(getFont());
            g.setColor(selecionado ? Color.WHITE : new Color(0xCFC9E8));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), 18, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }
}
