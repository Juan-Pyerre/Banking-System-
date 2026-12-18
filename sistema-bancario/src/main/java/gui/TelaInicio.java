package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Primeira tela do sistema: quem está entrando, um cliente ou o administrador? */
class TelaInicio extends JPanel {

    TelaInicio(Runnable aoCliente, Runnable aoAdmin) {
        super(new GridBagLayout());
        setOpaque(false);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel(logoGrande(150));
        logo.setAlignmentX(CENTER_ALIGNMENT);
        JLabel titulo = new JLabel("Bem-vindo ao " + Marca.NOME);
        titulo.setFont(Ui.fonte(Font.BOLD, 32));
        titulo.setForeground(Ui.TEXTO);
        titulo.setAlignmentX(CENTER_ALIGNMENT);
        JLabel sub = new JLabel("Como você quer entrar?");
        sub.setFont(Ui.fonte(Font.PLAIN, 16));
        sub.setForeground(Ui.TEXTO_SUAVE);
        sub.setAlignmentX(CENTER_ALIGNMENT);

        JPanel cartoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 28, 0));
        cartoes.setOpaque(false);
        cartoes.add(new CartaoPerfil(IconeMarca.Tipo.PESSOA, "Sou cliente",
                "Abra uma conta corrente ou poupança, ou acesse a sua. Faça depósitos, saques e transferências e acompanhe seu extrato.",
                "Continuar como cliente", aoCliente));
        cartoes.add(new CartaoPerfil(IconeMarca.Tipo.ESCUDO, "Administrador",
                "Gerencie clientes e contas, acompanhe os alertas de segurança e rode as simulações de concorrência. Exige senha.",
                "Entrar como administrador", aoAdmin));
        cartoes.setAlignmentX(CENTER_ALIGNMENT);
        cartoes.setMinimumSize(cartoes.getPreferredSize());
        cartoes.setMaximumSize(cartoes.getPreferredSize());

        centro.add(logo);
        centro.add(javax.swing.Box.createVerticalStrut(10));
        centro.add(titulo);
        centro.add(javax.swing.Box.createVerticalStrut(6));
        centro.add(sub);
        centro.add(javax.swing.Box.createVerticalStrut(30));
        centro.add(cartoes);
        add(centro);
    }

    /** Logo na maior resolução disponível (256 px), reduzido com suavização para o tamanho pedido. */
    private static javax.swing.Icon logoGrande(int tamanho) {
        java.awt.Image base = Marca.icone(256);
        if (base == null) base = Marca.icone(128);
        return base == null ? null : new javax.swing.ImageIcon(base.getScaledInstance(tamanho, tamanho, java.awt.Image.SCALE_SMOOTH));
    }
}
