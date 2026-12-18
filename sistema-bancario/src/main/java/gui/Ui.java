package gui;

import domain.BancoException;
import gui.ds.Botao;
import gui.ds.Tema;
import gui.ds.Tokens;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import util.Dinheiro;

/** Tema JY Bank e pequenas ferramentas para montar as telas: botões, cartões, tabelas, diálogos e tarefas em segundo plano. */
final class Ui {
    // ---- paleta da marca (igual nos dois temas)
    static final Color NOITE = Tokens.NOITE;
    static final Color ROXO_PROFUNDO = Tokens.ROXO_PROFUNDO;
    static final Color ROXO = Tokens.ROXO;
    static final Color LILAS = Tokens.LILAS;
    static final Color CIANO = Tokens.CIANO;

    // ---- cores que mudam com o tema (claro/escuro); espelham gui.ds.Tokens e são atualizadas a cada troca
    static Color FUNDO, CARTAO, CAMPO, TEXTO, TEXTO_SUAVE, BORDA, LINHA_ALT, SELECAO, SELECAO_ABA, TRILHO;
    static Color DESTAQUE, ACENTO, VERDE, VERMELHO, LARANJA;
    static Color SEC_FUNDO, SEC_HOVER, SEC_PRESSIONADO, SEC_TEXTO, SEC_BORDA, POLEGAR, POLEGAR_HOVER, SOMBRA;

    static {
        sincronizar();
        Tema.ouvirAntes(Ui::sincronizar);
    }

    static boolean escuro() { return Tema.escuro(); }

    /** Troca a paleta (sem avisar ouvintes). Depois, chame instalarTema() e reconstrua as telas para valer em tudo. */
    static void definirTema(boolean modoEscuro) {
        Tema.definirSilencioso(modoEscuro);
        sincronizar();
    }

    /** Copia as cores atuais dos tokens para os campos estáticos usados pelas telas antigas. */
    static void sincronizar() {
        boolean e = Tema.escuro();
        FUNDO = Tokens.fundo();           CARTAO = Tokens.superficie();   CAMPO = Tokens.campo();
        TEXTO = Tokens.texto();           TEXTO_SUAVE = Tokens.textoSuave(); BORDA = Tokens.borda();
        LINHA_ALT = Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.04);
        SELECAO = Tokens.selecao();       SELECAO_ABA = Tokens.misturar(Tokens.primaria(), Tokens.fundo(), 0.14);
        TRILHO = Tokens.trilho();         DESTAQUE = e ? CIANO : Tokens.acento(); ACENTO = Tokens.acento();
        VERDE = Tokens.sucesso();         VERMELHO = Tokens.erro();       LARANJA = Tokens.aviso();
        SEC_FUNDO = Tokens.superficie();  SEC_HOVER = Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.08);
        SEC_PRESSIONADO = Tokens.selecao(); SEC_TEXTO = Tokens.acento();  SEC_BORDA = e ? LILAS : ROXO;
        POLEGAR = Tokens.comAlfa(Tokens.textoSuave(), 90); POLEGAR_HOVER = Tokens.comAlfa(Tokens.textoSuave(), 150);
        SOMBRA = Tokens.sombra();
    }

    static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private Ui() { }

    static Font fonte(int estilo, float tamanho) { return Marca.fonte(estilo, tamanho); }

    // ================================================================== tema

    static void instalarTema() { Tema.instalarVisual(); }

    /** Aplica o estilo nos campos, abas e áreas de rolagem de uma tela inteira (chame depois de montar a tela). */
    static void estilizar(Component c) {
        if (c instanceof gui.ds.CampoTexto) return; // os componentes de gui.ds já se desenham sozinhos
        if (c instanceof JScrollPane rolagem && Boolean.TRUE.equals(rolagem.getClientProperty("jy.rolagem"))) {
            estilizar(rolagem.getViewport());
            return;
        }
        if (c instanceof JTabbedPane abas) {
            AbaUI.instalar(abas);
            abas.setFont(fonte(Font.BOLD, 13));
        } else if (c instanceof JScrollPane rolagem) {
            // tabelas, listas e áreas de texto ganham contorno; a rolagem de uma página inteira fica sem moldura
            Component visao = rolagem.getViewport().getView();
            if (visao instanceof JTable || visao instanceof JTextArea || visao instanceof JList<?>) {
                rolagem.setBorder(new LineBorder(BORDA));
                rolagem.getViewport().setBackground(CAMPO);
            } else {
                rolagem.setBorder(new EmptyBorder(0, 0, 0, 0));
                rolagem.setViewportBorder(null); // o Nimbus põe uma moldura própria em volta da área visível
                rolagem.getViewport().setBackground(FUNDO);
            }
            rolagem.getVerticalScrollBar().setUI(new BarraRolagemUI());
            rolagem.getHorizontalScrollBar().setUI(new BarraRolagemUI());
            rolagem.getVerticalScrollBar().setPreferredSize(new Dimension(12, 12));
            rolagem.getHorizontalScrollBar().setPreferredSize(new Dimension(12, 12));
        } else if (c instanceof JSpinner spinner) {
            spinner.setBorder(new LineBorder(BORDA, 1, true));
            if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
                editor.getTextField().setBorder(new EmptyBorder(5, 8, 5, 8));
                editor.getTextField().setBackground(CAMPO);
                editor.getTextField().setForeground(TEXTO);
                editor.getTextField().setCaretColor(ACENTO);
            }
            return;
        } else if (c instanceof JComboBox<?> caixa) {
            caixa.setUI(new CaixaUI());
            caixa.setRenderer(RENDERIZADOR_TIPO);
            caixa.setFont(fonte(Font.PLAIN, 14));
            return;
        } else if (c instanceof JTextField campo) {
            campo.setBorder(bordaCampo());
            campo.setBackground(CAMPO);
            campo.setForeground(TEXTO);
            campo.setCaretColor(ACENTO);
            campo.setSelectionColor(ROXO);
            campo.setSelectedTextColor(Color.WHITE);
            if (campo.getClientProperty("jy.foco") == null) {
                campo.putClientProperty("jy.foco", Boolean.TRUE);
                campo.addFocusListener(new java.awt.event.FocusAdapter() {
                    @Override public void focusGained(java.awt.event.FocusEvent e) { campo.repaint(); }
                    @Override public void focusLost(java.awt.event.FocusEvent e) { campo.repaint(); }
                });
            }
        } else if (c instanceof JTextArea area) {
            area.setBorder(new EmptyBorder(8, 10, 8, 10));
            area.setBackground(CAMPO);
            area.setForeground(TEXTO);
        }
        if (c instanceof Container pai) {
            for (Component filho : pai.getComponents()) estilizar(filho);
        }
    }

    static javax.swing.border.Border bordaCampo() { return new BordaCampo(); }

    /** Borda arredondada de campo de texto; fica roxa e mais grossa quando o campo tem o foco. */
    private static final class BordaCampo extends javax.swing.border.AbstractBorder {
        @Override public Insets getBorderInsets(Component c) { return new Insets(7, 11, 7, 11); }

        @Override public Insets getBorderInsets(Component c, Insets i) {
            i.set(7, 11, 7, 11);
            return i;
        }

        @Override
        public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int raio = Tokens.RAIO_P * 2;
            // cobre os cantos retos do campo com a cor do que está atrás dele
            java.awt.geom.Area cantos = new java.awt.geom.Area(new java.awt.Rectangle(x, y, w, h));
            cantos.subtract(new java.awt.geom.Area(new java.awt.geom.RoundRectangle2D.Double(x, y, w, h, raio, raio)));
            g.setColor(corAtras(c));
            g.fill(cantos);
            boolean foco = c.isFocusOwner();
            g.setColor(foco ? Tokens.primaria() : Tokens.borda());
            g.setStroke(new java.awt.BasicStroke(foco ? 2f : 1f));
            double e = foco ? 1 : 0.5;
            g.draw(new java.awt.geom.RoundRectangle2D.Double(x + e, y + e, w - 2 * e, h - 2 * e, raio, raio));
            g.dispose();
        }

        private static Color corAtras(Component c) {
            for (Container p = c.getParent(); p != null; p = p.getParent()) {
                if (p instanceof gui.ds.Cartao) return Tokens.superficie();
                if (p.isOpaque()) return p.getBackground();
            }
            return Tokens.fundo();
        }
    }

    // ================================================================== componentes

    /** Botão arredondado da marca. Principal: roxo cheio. Secundário: branco com contorno roxo. */
    static final class BotaoJy extends JButton {
        private final boolean principal;
        private final boolean fantasma;

        BotaoJy(String texto, boolean principal) { this(texto, principal, false); }

        BotaoJy(String texto, boolean principal, boolean fantasma) {
            super(texto);
            this.principal = principal;
            this.fantasma = fantasma;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0));
            setFont(fonte(Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 36, 38);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            ButtonModel m = getModel();
            Color fundo, texto, borda = null;
            if (fantasma) {
                // sobre o cabeçalho escuro: contorno claro e fundo translúcido
                fundo = !isEnabled() ? new Color(255, 255, 255, 10) : m.isPressed() ? new Color(255, 255, 255, 60)
                        : m.isRollover() ? new Color(255, 255, 255, 38) : new Color(255, 255, 255, 18);
                texto = Color.WHITE;
                borda = new Color(255, 255, 255, 110);
            } else if (!isEnabled()) {
                fundo = principal ? (Tema.escuro() ? new Color(0x303437) : new Color(0xD6D4CF)) : CARTAO;
                texto = Tema.escuro() ? new Color(0x7C8185) : new Color(0x8E9290);
                borda = principal ? null : BORDA;
            } else if (principal) {
                fundo = m.isPressed() ? Tokens.primariaPressionada() : m.isRollover() ? Tokens.primariaHover() : Tokens.primaria();
                texto = Color.WHITE;
            } else {
                fundo = m.isPressed() ? SEC_PRESSIONADO : m.isRollover() ? SEC_HOVER : SEC_FUNDO;
                texto = SEC_TEXTO;
                borda = SEC_BORDA;
            }
            g.setColor(fundo);
            g.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            if (borda != null) {
                g.setColor(borda);
                g.setStroke(new java.awt.BasicStroke(1.4f));
                g.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
            }
            if (isFocusOwner() && isEnabled()) {
                g.setColor(Tema.escuro() ? LILAS : CIANO);
                g.setStroke(new java.awt.BasicStroke(2f));
                g.drawRoundRect(2, 2, w - 5, h - 5, 10, 10);
            }
            g.setFont(getFont());
            g.setColor(texto);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    static JButton botao(String texto, Runnable acao) { return criarBotao(texto, acao, true); }

    /** Botão translúcido para usar sobre o cabeçalho em degradê. */
    static JButton botaoFantasma(String texto, Runnable acao) {
        JButton b = new BotaoJy(texto, false, true);
        b.addActionListener(e -> {
            try {
                acao.run();
            } catch (RuntimeException ex) {
                erro((Component) e.getSource(), mensagem(ex));
            }
        });
        return b;
    }

    /** Botão de ação secundária (contorno roxo). */
    static JButton botaoSec(String texto, Runnable acao) { return criarBotao(texto, acao, false); }

    private static JButton criarBotao(String texto, Runnable acao, boolean principal) {
        Botao b = new Botao(texto).estilo(principal ? Botao.Estilo.PRIMARIO : Botao.Estilo.SECUNDARIO);
        b.addActionListener(e -> {
            try {
                acao.run();
            } catch (RuntimeException ex) {
                erro((Component) e.getSource(), mensagem(ex));
            }
        });
        return b;
    }

    static JLabel rotuloTitulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(fonte(Font.BOLD, 20));
        l.setForeground(TEXTO);
        return l;
    }

    /** Formulário "rótulo: campo" em grade. Use: formulario("Valor", campo1, "Outro", campo2). */
    static JPanel formulario(Object... paresRotuloCampo) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        for (int i = 0; i + 1 < paresRotuloCampo.length; i += 2) {
            int linha = i / 2;
            GridBagConstraints r = new GridBagConstraints();
            r.gridx = 0;
            r.gridy = linha;
            r.anchor = GridBagConstraints.EAST;
            r.insets = new Insets(5, 0, 5, 10);
            JLabel rotulo = new JLabel(String.valueOf(paresRotuloCampo[i]));
            rotulo.setForeground(TEXTO_SUAVE);
            rotulo.setFont(fonte(Font.PLAIN, 13));
            p.add(rotulo, r);
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 1;
            c.gridy = linha;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(5, 0, 5, 0);
            p.add((JComponent) paresRotuloCampo[i + 1], c);
        }
        return p;
    }

    /** Linha de campos lado a lado: "Rótulo" campo "Rótulo" campo... */
    static JPanel formularioHorizontal(Object... paresRotuloCampo) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setOpaque(false);
        for (int i = 0; i + 1 < paresRotuloCampo.length; i += 2) {
            JLabel rotulo = new JLabel(String.valueOf(paresRotuloCampo[i]));
            rotulo.setForeground(TEXTO_SUAVE);
            p.add(rotulo);
            p.add((JComponent) paresRotuloCampo[i + 1]);
        }
        return p;
    }

    static JPanel cartao(String titulo, JComponent conteudo, JButton botao) {
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(conteudo, BorderLayout.NORTH);
        if (botao != null) {
            JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            rodape.setOpaque(false);
            rodape.add(botao);
            centro.add(rodape, BorderLayout.CENTER);
        }
        return new gui.ds.Cartao(titulo).comPadding(Tokens.ESP_4).comConteudo(centro);
    }

    /** Fixa só a LARGURA de um componente; a altura continua sendo a que o conteúdo precisa (calculada na hora de desenhar). */
    static JPanel comLargura(JComponent filho, int largura) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(largura, filho.getPreferredSize().height); }
        };
        p.setOpaque(false);
        p.add(filho, BorderLayout.CENTER);
        return p;
    }

    /** Impede que um componente seja esticado na vertical além da altura que ele precisa. */
    static <T extends JComponent> T compacto(T componente) {
        componente.setMaximumSize(new Dimension(Integer.MAX_VALUE, componente.getPreferredSize().height));
        return componente;
    }

    static String nomeTipo(domain.TipoTransacao tipo) {
        return tipo.rotulo();
    }

    /** Mostra os tipos de transação com nomes legíveis dentro de uma caixa de seleção. */
    static final DefaultListCellRenderer RENDERIZADOR_TIPO = new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean sel, boolean foco) {
            Object texto = valor instanceof domain.TipoTransacao t ? nomeTipo(t) : valor;
            super.getListCellRendererComponent(lista, texto, indice, false, false);
            setOpaque(true);
            setBorder(new EmptyBorder(6, 10, 6, 10));
            setForeground(TEXTO);
            setBackground(sel && indice >= 0 ? SELECAO : CAMPO);
            return this;
        }
    };

    // ================================================================== tabelas

    /** Célula de tabela da marca: linhas zebradas, margem interna e seleção em lilás. */
    static class RenderizadorTabela extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada, boolean foco, int linha, int coluna) {
            super.getTableCellRendererComponent(tabela, valor, false, false, linha, coluna);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setHorizontalAlignment(SwingConstants.LEFT);
            setForeground(TEXTO);
            setBackground(selecionada ? SELECAO : linha % 2 == 0 ? CARTAO : LINHA_ALT);
            return this;
        }
    }

    static DefaultTableModel modelo(String... colunas) {
        return new DefaultTableModel(colunas, 0) {
            @Override public boolean isCellEditable(int linha, int coluna) { return false; }
        };
    }

    static JTable tabela(DefaultTableModel modelo) {
        JTable t = new JTable(modelo);
        t.setRowHeight(36);
        t.setFont(fonte(Font.PLAIN, 13));
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        RenderizadorTabela celula = new RenderizadorTabela();
        t.setDefaultRenderer(Object.class, celula);
        t.setDefaultRenderer(Integer.class, celula);
        t.setDefaultRenderer(String.class, celula);

        JTableHeader cabecalho = t.getTableHeader();
        cabecalho.setReorderingAllowed(false);
        cabecalho.setPreferredSize(new Dimension(0, 38));
        cabecalho.setDefaultRenderer((tabela, valor, sel, foco, linha, coluna) -> {
            JLabel l = new JLabel(String.valueOf(valor)) {
                @Override protected void paintComponent(Graphics g) {
                    g.setColor(getBackground());
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(BORDA);
                    g.fillRect(0, getHeight() - 1, getWidth(), 1);
                    super.paintComponent(g);
                }
            };
            l.setOpaque(false);
            l.setBackground(Tokens.campo());
            l.setForeground(TEXTO_SUAVE);
            l.setFont(fonte(Font.BOLD, 12));
            l.setBorder(new EmptyBorder(0, 12, 0, 12));
            return l;
        });
        return t;
    }

    static JLabel mensagem() {
        JLabel l = new JLabel(" ");
        l.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        l.setHorizontalAlignment(SwingConstants.LEFT);
        l.setFont(fonte(Font.BOLD, 13));
        l.setForeground(TEXTO_SUAVE);
        return l;
    }

    static void definirMensagem(JLabel rotulo, String texto, boolean sucesso) {
        rotulo.setForeground(sucesso ? VERDE : VERMELHO);
        rotulo.setText(texto);
    }

    // ================================================================== leitura de campos

    static BigDecimal lerValor(JTextField campo, String nome) {
        try {
            return Dinheiro.ler(campo.getText());
        } catch (RuntimeException e) {
            throw new BancoException.OperacaoInvalida("Informe um valor válido em \"" + nome + "\" (exemplo: 150,00).");
        }
    }

    static BigDecimal lerValorOpcional(JTextField campo, String nome) {
        return campo.getText().isBlank() ? null : lerValor(campo, nome);
    }

    static LocalDate lerDataOpcional(JTextField campo, String nome) {
        if (campo.getText().isBlank()) return null;
        try {
            return LocalDate.parse(campo.getText().trim(), DATA);
        } catch (DateTimeParseException e) {
            throw new BancoException.OperacaoInvalida("Data inválida em \"" + nome + "\". Use dd/mm/aaaa.");
        }
    }

    static int lerInteiro(JTextField campo, String nome) {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new BancoException.OperacaoInvalida("Informe um número válido em \"" + nome + "\".");
        }
    }

    // ================================================================== diálogos

    static void erro(Component pai, String texto) {
        JOptionPane.showMessageDialog(pai, texto, Marca.NOME, JOptionPane.WARNING_MESSAGE);
    }

    static void info(Component pai, String texto) {
        JOptionPane.showMessageDialog(pai, texto, Marca.NOME, JOptionPane.INFORMATION_MESSAGE);
    }

    static boolean confirmar(Component pai, String texto) {
        return JOptionPane.showConfirmDialog(pai, texto, Marca.NOME, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Pede uma senha (campo escondido). Devolve null se o usuário cancelar. A senha é pedida ANTES de a operação começar. */
    static String pedirSenha(Component pai, String texto) {
        JPasswordField campo = new JPasswordField(14);
        campo.setBorder(bordaCampo());
        int r = JOptionPane.showConfirmDialog(pai, new Object[] {texto, campo}, Marca.NOME + " - Autenticação",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return r == JOptionPane.OK_OPTION ? new String(campo.getPassword()) : null;
    }

    static String mensagem(Throwable t) {
        if ((t instanceof BancoException || t instanceof IllegalArgumentException) && t.getMessage() != null) {
            return t.getMessage();
        }
        return "Erro inesperado: " + t;
    }

    // ================================================================== tarefas em segundo plano (a tela nunca trava)

    static <T> void executar(Component pai, Callable<T> tarefa, Consumer<T> aoConcluir) {
        executar(pai, tarefa, aoConcluir, causa -> erro(pai, mensagem(causa)));
    }

    static <T> void executar(Component pai, Callable<T> tarefa, Consumer<T> aoConcluir, Consumer<Throwable> aoFalhar) {
        Window janela = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        if (janela != null) janela.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return tarefa.call();
            }

            @Override
            protected void done() {
                if (janela != null) janela.setCursor(Cursor.getDefaultCursor());
                T resultado;
                try {
                    resultado = get();
                } catch (ExecutionException e) {
                    aoFalhar.accept(e.getCause());
                    return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                aoConcluir.accept(resultado);
            }
        }.execute();
    }

    static void rodar(Component pai, Runnable tarefa, Runnable depois) {
        executar(pai, () -> { tarefa.run(); return Boolean.TRUE; }, r -> depois.run());
    }
}
