package gui;

import java.awt.LayoutManager;

/** Painel com o visual de cartão da marca (superfície do tema, contorno e sombra suave). */
class CartaoSimples extends gui.ds.Cartao {
    CartaoSimples(LayoutManager layout) {
        super();
        setLayout(layout);
        comPadding(16);
    }
}
