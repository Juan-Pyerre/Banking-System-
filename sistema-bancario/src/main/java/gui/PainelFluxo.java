package gui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Painel que distribui os filhos em linhas e quebra para a linha de baixo quando falta largura (botões em janela estreita). */
class PainelFluxo extends JPanel {

    PainelFluxo(int alinhamento, int espacoH, int espacoV) {
        super(new LayoutQuebra(alinhamento, espacoH, espacoV));
        setOpaque(false);
    }

    /** FlowLayout que informa a altura real quando os componentes quebram linha. */
    private static final class LayoutQuebra extends FlowLayout {
        LayoutQuebra(int alinhamento, int h, int v) { super(alinhamento, h, v); }

        @Override public Dimension preferredLayoutSize(Container pai) { return medir(pai, true); }

        @Override public Dimension minimumLayoutSize(Container pai) {
            Dimension d = medir(pai, false);
            d.width -= getHgap() + 1;
            return d;
        }

        private Dimension medir(Container pai, boolean preferido) {
            synchronized (pai.getTreeLock()) {
                int larguraPai = pai.getSize().width;
                if (larguraPai == 0) {
                    Container c = pai.getParent();
                    larguraPai = c != null && c.getWidth() > 0 ? c.getWidth() : Integer.MAX_VALUE;
                }
                Insets in = pai.getInsets();
                int maxLargura = larguraPai - in.left - in.right - getHgap() * 2;
                Dimension total = new Dimension(0, 0);
                int larguraLinha = 0, alturaLinha = 0;
                for (Component c : pai.getComponents()) {
                    if (!c.isVisible()) continue;
                    Dimension d = preferido ? c.getPreferredSize() : c.getMinimumSize();
                    if (larguraLinha + d.width > maxLargura && larguraLinha > 0) {
                        total.width = Math.max(total.width, larguraLinha);
                        total.height += alturaLinha + getVgap();
                        larguraLinha = 0;
                        alturaLinha = 0;
                    }
                    if (larguraLinha > 0) larguraLinha += getHgap();
                    larguraLinha += d.width;
                    alturaLinha = Math.max(alturaLinha, d.height);
                }
                total.width = Math.max(total.width, larguraLinha);
                total.height += alturaLinha;
                total.width += in.left + in.right + getHgap() * 2;
                total.height += in.top + in.bottom + getVgap() * 2;
                return total;
            }
        }
    }

    @Override public void setBounds(int x, int y, int w, int h) {
        boolean mudouLargura = w != getWidth();
        super.setBounds(x, y, w, h);
        if (mudouLargura) SwingUtilities.invokeLater(() -> { revalidate(); });
    }
}
