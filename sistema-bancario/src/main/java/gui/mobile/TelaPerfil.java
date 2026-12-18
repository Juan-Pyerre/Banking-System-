package gui.mobile;

import domain.Conta;
import gui.ds.Alternador;
import gui.ds.Avatar;
import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Perfil: dados da conta, tema claro/escuro e sair. */
final class TelaPerfil extends Tela {
    private final Coluna col = new Coluna();

    TelaPerfil(AppCelular app) {
        super(app);
        col.setBorder(BorderFactory.createEmptyBorder(4, 24, 24, 24));
        add(Tela.rolagem(col), BorderLayout.CENTER);
    }

    @Override boolean atualizaAoVoltar() { return true; }

    @Override void aoMostrar() { montar(); }

    @Override void aoTema() { montar(); }

    private void montar() {
        Conta c = app.conta();
        if (c == null) return;
        col.removeAll();
        Rotulo titulo = Rotulo.titulo("Perfil");
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(titulo);
        col.add(Tela.espaco(20));
        String nome = app.nomeDoCliente();
        col.add(Tela.centrado(new Avatar(nome, 76)));
        col.add(Tela.espaco(10));
        col.add(Tela.centrado(Rotulo.subtitulo(nome)));
        col.add(Tela.centrado(Rotulo.suave(Fmt.tipoConta(c) + " · conta " + c.getId())));
        col.add(Tela.espaco(22));

        Superficie dados = cartao();
        dados.add(linha("Situação", situacao(c)));
        dados.add(linha("Saldo", app.saldoOculto() ? "R$ ••••••" : Fmt.moeda(c.getSaldo())));
        if (c.limiteChequeEspecial().signum() > 0) dados.add(linha("Cheque especial", Fmt.moeda(c.limiteChequeEspecial())));
        dados.add(linha("Limite de saque hoje", Fmt.moeda(c.limiteDiarioRestante())));
        col.add(dados);
        col.add(Tela.espaco(14));

        Superficie tema = new Superficie(20, Cores::superficie, new BorderLayout(14, 0)).comBorda();
        tema.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel oi = new JPanel(new java.awt.GridBagLayout());
        oi.setOpaque(false);
        oi.add(new Emblema(Cores.escuro() ? Icones.Nome.LUA : Icones.Nome.SOL, Cores::infoFundo, Cores::primaria, 40));
        tema.add(oi, BorderLayout.WEST);
        JPanel t = Folhas.coluna();
        t.add(javax.swing.Box.createVerticalGlue());
        t.add(Rotulo.forte("Tema escuro"));
        t.add(Rotulo.legenda("Vale também para o computador"));
        t.add(javax.swing.Box.createVerticalGlue());
        tema.add(t, BorderLayout.CENTER);
        JPanel a = new JPanel(new java.awt.GridBagLayout());
        a.setOpaque(false);
        a.add(new Alternador(Cores.escuro(), v -> { if (v != Cores.escuro()) Cores.alternarTema(); }));
        tema.add(a, BorderLayout.EAST);
        tema.setAlignmentX(Component.LEFT_ALIGNMENT);
        tema.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        col.add(tema);
        col.add(Tela.espaco(24));
        col.add(Tela.esticar(BotaoApp.perigo("Sair da conta", () -> app.confirmar("Sair do app?",
                "Para voltar, entre de novo com o número da conta e o PIN.", "Sair", true, () -> app.sair(null))).icone(Icones.Nome.SAIR)));
        col.revalidate();
        col.repaint();
    }

    private static String situacao(Conta c) {
        String s = c.getStatus().name();
        return s.charAt(0) + s.substring(1).toLowerCase();
    }

    private static Superficie cartao() {
        Superficie s = new Superficie(20, Cores::superficie, null).comBorda();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        return s;
    }

    private static JComponent linha(String rotulo, String valor) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        p.add(Rotulo.suave(rotulo), BorderLayout.WEST);
        p.add(Rotulo.forte(valor), BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }
}
