package gui.ds;

import java.awt.BorderLayout;
import javax.swing.JPasswordField;

/** Campo de senha com botão de olho para mostrar ou ocultar. */
public class CampoSenha extends CampoTexto {
    private final char eco;

    public CampoSenha(String placeholder) {
        super(placeholder, Icones.Nome.CADEADO, new SenhaComDica());
        JPasswordField pf = (JPasswordField) campo();
        eco = pf.getEchoChar();
        Botao olho = Botao.icone(Icones.Nome.OLHO, "Mostrar senha", null);
        olho.tamanho(Botao.Tamanho.PEQUENO);
        olho.addActionListener(e -> {
            boolean oculta = pf.getEchoChar() != 0;
            pf.setEchoChar(oculta ? (char) 0 : eco);
            olho.setToolTipText(oculta ? "Ocultar senha" : "Mostrar senha");
            olho.comIcone(oculta ? Icones.Nome.OLHO_FECHADO : Icones.Nome.OLHO);
        });
        caixa().setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 42, 0, 6));
        caixa().add(olho, BorderLayout.EAST);
    }

    public String senha() { return new String(((JPasswordField) campo()).getPassword()); }
}
