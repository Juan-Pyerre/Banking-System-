package gui;

import app.Aplicacao;
import config.Configuracao;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import notificacao.Notificacao;
import notificacao.TipoNotificacao;

/** Todos os avisos do sistema, com filtro por tipo. Atualiza sozinha enquanto está na tela. */
class SecaoAlertas extends JPanel implements Atualizavel {
    private final Aplicacao app;
    private final DefaultTableModel modelo = Ui.modelo("Hora", "Tipo", "Conta", "O que aconteceu");
    private final JTable tabela = Ui.tabela(modelo);
    private final JComboBox<Object> filtro = new JComboBox<>();
    private final JLabel resumo = new JLabel(" ");
    private final Timer relogio = new Timer(2000, e -> atualizar());
    private int vistos = -1;
    private Object filtroVisto;

    SecaoAlertas(Aplicacao app) {
        super(new BorderLayout(0, 10));
        this.app = app;
        setOpaque(false);

        filtro.addItem("Todos os tipos");
        filtro.addItem("Só segurança");
        for (TipoNotificacao t : TipoNotificacao.values()) filtro.addItem(t);
        filtro.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s, boolean f) {
                Object texto = v instanceof TipoNotificacao t ? t.rotulo() : v;
                return Ui.RENDERIZADOR_TIPO.getListCellRendererComponent(l, texto, i, s, f);
            }
        });
        filtro.addActionListener(e -> atualizar());

        tabela.getColumnModel().getColumn(0).setMaxWidth(90);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(210);
        tabela.getColumnModel().getColumn(2).setMaxWidth(80);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(640);
        tabela.getColumnModel().getColumn(1).setCellRenderer(new Ui.RenderizadorTabela() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int l, int c) {
                super.getTableCellRendererComponent(t, v, sel, foco, l, c);
                for (TipoNotificacao tipo : TipoNotificacao.values()) {
                    if (tipo.rotulo().equals(String.valueOf(v))) {
                        setForeground(tipo.ehDeSeguranca() ? Ui.VERMELHO : Ui.TEXTO);
                        setFont(Ui.fonte(tipo.ehDeSeguranca() ? Font.BOLD : Font.PLAIN, 14));
                    }
                }
                return this;
            }
        });

        PainelTabelas.dicaNasCelulas(tabela);
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barra.setOpaque(false);
        JLabel f = new JLabel("Mostrar");
        f.setForeground(Ui.TEXTO_SUAVE);
        barra.add(f);
        barra.add(filtro);
        barra.add(Ui.botaoSec("Atualizar", this::atualizar));
        resumo.setForeground(Ui.TEXTO_SUAVE);
        resumo.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        add(resumo, BorderLayout.SOUTH);
    }

    @Override public void addNotify() { super.addNotify(); relogio.start(); }

    @Override public void removeNotify() { relogio.stop(); super.removeNotify(); }

    @Override
    public void atualizar() {
        List<Notificacao> todas = app.historico.todas();
        Object escolhido = filtro.getSelectedItem();
        if (todas.size() == vistos && escolhido == filtroVisto) return; // nada mudou: não mexe na tabela
        vistos = todas.size();
        filtroVisto = escolhido;
        modelo.setRowCount(0);
        int mostrados = 0;
        for (int i = todas.size() - 1; i >= 0; i--) {
            Notificacao n = todas.get(i);
            boolean passa = !(escolhido instanceof TipoNotificacao t) || n.tipo() == t;
            if ("Só segurança".equals(escolhido)) passa = n.tipo().ehDeSeguranca();
            if (!passa) continue;
            mostrados++;
            modelo.addRow(new Object[] {n.dataHora().toLocalTime().withNano(0).toString(), n.tipo().rotulo(),
                    n.contaId() == null ? "-" : "#" + n.contaId(), n.mensagem()});
        }
        if (todas.isEmpty()) {
            resumo.setText("Nenhum alerta nesta sessão. Eles aparecem aqui quando algo incomum acontece: fraude, operação duplicada, conta bloqueada, "
                    + "saldo baixo, metas e limites. Tudo também é gravado em " + Configuracao.ARQUIVO_LOG);
        } else if (mostrados == 0) {
            resumo.setText("Nenhum alerta desse tipo. Há " + todas.size() + " alertas de outros tipos: escolha \"Todos os tipos\".");
        } else {
            resumo.setText(mostrados + (mostrados == 1 ? " alerta" : " alertas") + " (de " + todas.size() + " nesta sessão). Tudo também é gravado em "
                    + Configuracao.ARQUIVO_LOG);
        }
    }
}
