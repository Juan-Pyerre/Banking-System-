package gui.mobile;

import domain.FiltroExtrato;
import domain.TipoTransacao;
import domain.Transacao;
import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Extrato agrupado por dia, com filtros; tocar numa linha abre o comprovante. */
final class TelaExtrato extends Tela {
    private static final int POR_VEZ = 60;

    private final Coluna lista = new Coluna();
    private final Segmentos filtro;
    private List<Transacao> todas = new ArrayList<>();
    private int limite = POR_VEZ;

    TelaExtrato(AppCelular app) {
        super(app);
        filtro = new Segmentos(0, i -> { limite = POR_VEZ; montar(); }, "Tudo", "Entradas", "Saídas", "Pix", "Cartão");

        JPanel topo = Folhas.coluna();
        topo.setBorder(BorderFactory.createEmptyBorder(4, 24, 12, 24));
        Rotulo titulo = Rotulo.titulo("Extrato");
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        topo.add(titulo);
        topo.add(Tela.espaco(14));
        filtro.setAlignmentX(Component.LEFT_ALIGNMENT);
        topo.add(filtro);
        add(topo, BorderLayout.NORTH);

        lista.setBorder(BorderFactory.createEmptyBorder(0, 16, 24, 16));
        add(Tela.rolagem(lista), BorderLayout.CENTER);
    }

    @Override boolean atualizaAoVoltar() { return true; }

    @Override void aoMostrar() {
        int id = app.conta().getId();
        app.executar(() -> {
            List<Transacao> t = new ArrayList<>(app.app.banco.extrato(id, FiltroExtrato.SEM_FILTRO));
            t.sort(Comparator.comparing(Transacao::dataHora).reversed());
            return t;
        }, r -> { todas = r; montar(); });
    }

    /** Para testes e prévias: escolhe o filtro (0 = Tudo … 4 = Cartão). */
    void filtrar(int i) { filtro.escolher(i); }

    private boolean passa(Transacao t) {
        return switch (filtro.escolhida()) {
            case 1 -> t.tipo().ehCredito();
            case 2 -> !t.tipo().ehCredito();
            case 3 -> t.tipo() == TipoTransacao.PIX_ENVIADO || t.tipo() == TipoTransacao.PIX_RECEBIDO;
            case 4 -> t.tipo() == TipoTransacao.COMPRA_CARTAO;
            default -> true;
        };
    }

    private void montar() {
        lista.removeAll();
        LocalDate dia = null;
        int mostradas = 0, total = 0;
        for (Transacao t : todas) {
            if (!passa(t)) continue;
            total++;
            if (mostradas >= limite) continue;
            LocalDate d = t.dataHora().toLocalDate();
            if (!d.equals(dia)) {
                dia = d;
                Rotulo r = Rotulo.secao(Fmt.rotuloDoDia(d));
                r.setBorder(BorderFactory.createEmptyBorder(12, 8, 4, 8));
                r.setAlignmentX(Component.LEFT_ALIGNMENT);
                lista.add(r);
            }
            lista.add(Tela.esticar(LinhaApp.transacao(t, () -> app.empilhar(new TelaComprovante(app, t.protocolo(), false)))));
            mostradas++;
        }
        if (total == 0) {
            lista.add(Tela.espaco(120));
            String texto = todas.isEmpty() ? "Faça um depósito ou um Pix e ele aparece aqui."
                    : "Não há operações deste tipo. Escolha \"Tudo\" para ver o extrato completo.";
            lista.add(Tela.esticar(Folhas.vazio(Icones.Nome.EXTRATO, "Nada por aqui", texto)));
        } else if (total > mostradas) {
            lista.add(Tela.espaco(10));
            lista.add(Tela.esticar(BotaoApp.secundario("Mostrar mais (" + (total - mostradas) + ")", () -> { limite += POR_VEZ; montar(); })));
        }
        lista.revalidate();
        lista.repaint();
    }
}
