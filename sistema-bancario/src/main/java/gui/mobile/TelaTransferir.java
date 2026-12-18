package gui.mobile;

import domain.Conta;
import gui.ds.Icones;
import java.awt.BorderLayout;
import java.awt.Component;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import servico.PixService;

/** Transferência para outra conta: número da conta de destino, depois o valor, confirmação (e senha) e comprovante. */
final class TelaTransferir extends Tela {
    private final CampoApp conta = new CampoApp("Conta de destino", "Número da conta", false).aceitaSomenteDigitos(9);
    private final BotaoApp continuar;

    private record Destino(int id, String nome, String tipo) { }

    TelaTransferir(AppCelular app) {
        super(app);
        add(cabecalho("Transferir"), BorderLayout.NORTH);
        continuar = BotaoApp.primario("Continuar", this::buscar);

        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBorder(BorderFactory.createEmptyBorder(8, 24, 0, 24));
        Rotulo ajuda = Rotulo.suave(Rotulo.html("Informe o número da conta que vai receber. Você confere o nome antes de enviar.", 320));
        ajuda.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(ajuda);
        col.add(Tela.espaco(18));
        conta.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(conta);
        add(col, BorderLayout.CENTER);

        JPanel base = new JPanel();
        base.setOpaque(false);
        base.setLayout(new BoxLayout(base, BoxLayout.Y_AXIS));
        base.setBorder(BorderFactory.createEmptyBorder(0, 24, 26, 24));
        base.add(Tela.esticar(continuar));
        base.add(Tela.espaco(14));
        Teclado t = new Teclado(this::tecla, 52);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        base.add(t);
        add(base, BorderLayout.SOUTH);
        conta.campo().addActionListener(e -> buscar());
    }

    @Override boolean mostraAbas() { return false; }

    @Override void aoMostrar() { SwingUtilities.invokeLater(conta::pedirFoco); }

    private void tecla(String t) {
        String s = conta.texto();
        if (t.equals("<")) conta.texto(s.isEmpty() ? s : s.substring(0, s.length() - 1));
        else conta.texto(s + t);
    }

    private void buscar() {
        conta.erro(null);
        String s = conta.texto().trim();
        if (s.isEmpty()) { conta.erro("Digite o número da conta de destino."); return; }
        int id = Integer.parseInt(s);
        if (id == app.conta().getId()) {
            conta.erro("Essa é a sua própria conta. Digite o número de outra conta.");
            return;
        }
        continuar.ocupado(true);
        app.executar(() -> {
            Conta d = app.app.banco.obterConta(id);
            String nome = app.app.banco.obterCliente(d.getClienteId()).getNome();
            return new Destino(id, PixService.mascararNome(nome), Fmt.tipoConta(d));
        }, d -> {
            continuar.ocupado(false);
            pedirValor(d);
        }, m -> {
            continuar.ocupado(false);
            conta.erro(m);
        });
    }

    private void pedirValor(Destino d) {
        TelaValor[] tela = new TelaValor[1];
        tela[0] = new TelaValor(app, "Valor", new CartaoInfoApp(Icones.Nome.TRANSFERIR, d.nome(), d.tipo() + " · conta " + d.id()), null,
                "Continuar", v -> confirmar(tela[0], d, v));
        tela[0].apoio("Saldo disponível: " + Fmt.moeda(app.conta().saldoDisponivel()));
        app.empilhar(tela[0]);
    }

    private void confirmar(TelaValor tela, Destino d, BigDecimal v) {
        app.confirmar("Confirmar transferência", "Enviar " + Fmt.moeda(v) + " para " + d.nome() + " (conta " + d.id() + ")?",
                "Transferir", false, () -> {
                    if (app.app.banco.exigeSenhaReforcada(v)) {
                        app.pedirSenha("Senha de transação", "Valores a partir de " + Fmt.moeda(config.Configuracao.LIMITE_VALOR_ALTO)
                                + " pedem a senha de transação.", "Transferir", senha -> enviar(tela, d, v, senha));
                    } else {
                        enviar(tela, d, v, null);
                    }
                });
    }

    private void enviar(TelaValor tela, Destino d, BigDecimal v, String senha) {
        tela.botao().ocupado(true);
        int origem = app.conta().getId();
        app.executar(() -> app.app.banco.transferir(origem, d.id(), v, senha),
                t -> { tela.botao().ocupado(false); app.concluirComComprovante(t.protocolo()); },
                m -> { tela.botao().ocupado(false); app.mensagem("Transferência não realizada", m, Tipo.ERRO); });
    }
}
