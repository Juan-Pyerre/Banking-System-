package gui.ds;

import domain.Transacao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import util.Dinheiro;

/** Linha de lista: ícone em círculo, título, subtítulo e valor à direita. */
public class ItemLista extends JPanel {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private boolean sobre, clicavel;

    public ItemLista(Icon icone, String titulo, String subtitulo, String valorDireita, Color corValor) {
        super(new BorderLayout(Tokens.ESP_3, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(Tokens.ESP_2, Tokens.ESP_3, Tokens.ESP_2, Tokens.ESP_3));
        JComponent bola = new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(40, 40); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Desenho.g2(g0);
                g.setColor(Tokens.misturar(corValor != null && !corValor.equals(Tokens.texto()) ? corValor : Tokens.primaria(), Tokens.superficie(), 0.14));
                g.fill(new Ellipse2D.Double(0, 0, 40, 40));
                if (icone != null) icone.paintIcon(this, g, (40 - icone.getIconWidth()) / 2, (40 - icone.getIconHeight()) / 2);
                g.dispose();
            }
        };
        JPanel meio = new JPanel();
        meio.setOpaque(false);
        meio.setLayout(new BoxLayout(meio, BoxLayout.Y_AXIS));
        JLabel t = Textos.corpo(titulo);
        t.setFont(Tokens.fonte(Tokens.Tipo.CORPO_FORTE));
        meio.add(Box.createVerticalGlue());
        meio.add(t);
        if (subtitulo != null && !subtitulo.isBlank()) meio.add(Textos.legenda(subtitulo));
        meio.add(Box.createVerticalGlue());
        add(bola, BorderLayout.WEST);
        add(meio, BorderLayout.CENTER);
        if (valorDireita != null) {
            JLabel v = Textos.corpo(valorDireita);
            v.setFont(Tokens.fonte(Tokens.Tipo.CORPO_FORTE));
            if (corValor != null) v.setForeground(corValor);
            add(v, BorderLayout.EAST);
        }
    }

    /** Ícone, cor e sinal pelo tipo da transação; tipos desconhecidos usam um padrão seguro. */
    public static ItemLista transacao(Transacao t) {
        String tipo = t.tipo().name();
        boolean credito = t.tipo().ehCredito();
        Icones.Nome nome = switch (tipo) {
            case "DEPOSITO" -> Icones.Nome.DEPOSITO;
            case "SAQUE" -> Icones.Nome.SAQUE;
            case "TRANSFERENCIA_ENVIADA", "TRANSFERENCIA_RECEBIDA" -> Icones.Nome.TRANSFERIR;
            case "PIX_ENVIADO", "PIX_RECEBIDO" -> Icones.Nome.PIX;
            case "COMPRA_CARTAO" -> Icones.Nome.COMPRA;
            case "ESTORNO_CREDITO", "ESTORNO_DEBITO" -> Icones.Nome.ESTORNO;
            case "RENDIMENTO" -> Icones.Nome.GRAFICO;
            case "TARIFA" -> Icones.Nome.RECIBO;
            default -> credito ? Icones.Nome.DEPOSITO : Icones.Nome.SAQUE;
        };
        Color cor = credito ? Tokens.sucesso() : Tokens.texto();
        String valor = (credito ? "+ " : "− ") + Dinheiro.formatar(t.valor());
        String sub = DATA.format(t.dataHora());
        if (t.descricao() != null && !t.descricao().isBlank()) sub += " · " + t.descricao();
        return new ItemLista(Icones.icone(nome, 20, credito ? Tokens.sucesso() : Tokens.acento()), t.tipo().rotulo(), sub, valor, cor);
    }

    public ItemLista aoClicar(Runnable acao) {
        clicavel = true;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { acao.run(); }
            @Override public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { sobre = false; repaint(); }
        });
        return this;
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    @Override
    protected void paintComponent(Graphics g0) {
        if (sobre && clicavel) {
            Graphics2D g = Desenho.g2(g0);
            g.setColor(Tokens.misturar(Tokens.primaria(), Tokens.superficie(), 0.07));
            g.fill(Desenho.rr(0, 0, getWidth(), getHeight(), Tokens.RAIO_M));
            g.dispose();
        }
    }
}
