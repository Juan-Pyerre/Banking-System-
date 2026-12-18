package gui;

import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JTable;
import javax.swing.ToolTipManager;

/** Pequenas ajudas para tabelas: dica com o texto inteiro da célula (mensagens longas ficam cortadas na coluna). */
final class PainelTabelas {
    private PainelTabelas() { }

    /** Ao passar o mouse numa célula, mostra o texto completo dela numa dica (quebrada em linhas de até ~90 caracteres). */
    static void dicaNasCelulas(JTable tabela) {
        ToolTipManager.sharedInstance().registerComponent(tabela);
        tabela.addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                Point p = e.getPoint();
                int linha = tabela.rowAtPoint(p), coluna = tabela.columnAtPoint(p);
                if (linha < 0 || coluna < 0) {
                    tabela.setToolTipText(null);
                    return;
                }
                Object v = tabela.getValueAt(linha, coluna);
                String texto = v == null ? "" : v.toString();
                tabela.setToolTipText(texto.length() < 25 ? null : html(texto));
            }
        });
    }

    private static String html(String texto) {
        String seguro = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><div style='width:420px'>" + seguro + "</div></html>";
    }
}
