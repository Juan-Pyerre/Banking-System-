package gui;

import app.Aplicacao;
import domain.BancoException;
import domain.Cliente;
import domain.Conta;
import domain.StatusConta;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import servico.Mensagens;
import util.Dinheiro;

/** Administração de clientes e contas: busca, cadastro e as ações (bloquear, desbloquear, encerrar, ver extrato). */
class SecaoContas extends JPanel implements Atualizavel {
    private record Linha(Conta conta, String cliente) { }

    private record ItemCliente(int id, String nome) {
        @Override public String toString() { return "#" + id + " - " + nome; }
    }

    private final Aplicacao app;
    private final DefaultTableModel modelo = Ui.modelo("Conta", "Cliente", "Tipo", "Situação", "Saldo");
    private final JTable tabela = Ui.tabela(modelo);
    private final JTextField busca = new JTextField(18);
    private final JLabel contexto = new JLabel(" ");
    private final JLabel mensagem = Ui.mensagem();
    private final JButton btExtrato = Ui.botao("Ver extrato", this::verExtrato);
    private final JButton btBloquear = Ui.botaoSec("Bloquear", () -> acao("bloquear"));
    private final JButton btDesbloquear = Ui.botaoSec("Desbloquear", () -> acao("desbloquear"));
    private final JButton btEncerrar = Ui.botaoSec("Encerrar conta", () -> acao("encerrar"));
    private List<Linha> todas = List.of();
    private final List<Linha> visiveis = new ArrayList<>();

    SecaoContas(Aplicacao app) {
        super(new BorderLayout(0, 10));
        this.app = app;
        setOpaque(false);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        esquerda.setOpaque(false);
        esquerda.add(Ui.botao("Novo cliente", this::novoCliente));
        esquerda.add(Ui.botao("Nova conta", this::novaConta));
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.setOpaque(false);
        JLabel lupa = new JLabel("Buscar");
        lupa.setForeground(Ui.TEXTO_SUAVE);
        busca.setToolTipText("Número da conta, nome do cliente, tipo ou situação");
        direita.add(lupa);
        direita.add(busca);
        barra.add(esquerda, BorderLayout.WEST);
        barra.add(direita, BorderLayout.EAST);

        tabela.getColumnModel().getColumn(0).setMaxWidth(80);
        tabela.getColumnModel().getColumn(3).setCellRenderer(new Ui.RenderizadorTabela() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int l, int c) {
                super.getTableCellRendererComponent(t, v, sel, foco, l, c);
                String s = String.valueOf(v);
                setForeground(s.equals("Ativa") ? Ui.VERDE : s.equals("Bloqueada") ? Ui.VERMELHO : Ui.TEXTO_SUAVE);
                setFont(Ui.fonte(Font.BOLD, 13));
                return this;
            }
        });
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) atualizarAcoes();
        });
        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        contexto.setForeground(Ui.TEXTO_SUAVE);
        contexto.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 4));
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        acoes.setOpaque(false);
        acoes.add(btExtrato);
        acoes.add(btBloquear);
        acoes.add(btDesbloquear);
        acoes.add(btEncerrar);
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.add(contexto, BorderLayout.NORTH);
        rodape.add(acoes, BorderLayout.CENTER);
        rodape.add(mensagem, BorderLayout.SOUTH);

        add(barra, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        atualizarAcoes();
    }

    @Override
    public void atualizar() {
        Ui.executar(this, () -> {
            Map<Integer, String> nomes = app.banco.nomesDosClientes();
            List<Linha> lista = new ArrayList<>();
            for (Conta c : app.banco.todasAsContas()) lista.add(new Linha(c, nomes.getOrDefault(c.getClienteId(), "(sem nome)")));
            return lista;
        }, lista -> {
            todas = lista;
            filtrar();
        });
    }

    private void filtrar() {
        Integer selecionada = null;
        int linhaAtual = tabela.getSelectedRow();
        if (linhaAtual >= 0 && linhaAtual < visiveis.size()) selecionada = visiveis.get(linhaAtual).conta().getId();
        String termo = busca.getText().trim().toLowerCase();
        modelo.setRowCount(0);
        visiveis.clear();
        for (Linha l : todas) {
            String tipo = l.conta().tipo().equals("POUPANCA") ? "poupança" : "corrente";
            String situacao = situacao(l.conta());
            String texto = (l.conta().getId() + " " + l.cliente() + " " + tipo + " " + situacao).toLowerCase();
            if (!termo.isEmpty() && !texto.contains(termo)) continue;
            visiveis.add(l);
            modelo.addRow(new Object[] {l.conta().getId(), l.cliente(), tipo.substring(0, 1).toUpperCase() + tipo.substring(1),
                    situacao, Dinheiro.formatar(l.conta().getSaldo())});
        }
        if (selecionada != null) {
            for (int i = 0; i < visiveis.size(); i++) {
                if (visiveis.get(i).conta().getId() == selecionada) tabela.setRowSelectionInterval(i, i);
            }
        }
        if (todas.isEmpty()) {
            contexto.setText("Ainda não há contas. Cadastre um cliente e abra a primeira conta com os botões acima.");
        } else if (visiveis.isEmpty()) {
            contexto.setText("Nenhuma conta corresponde a \"" + busca.getText().trim() + "\". Confira o texto ou limpe a busca.");
        } else {
            atualizarAcoes();
        }
    }

    private static String situacao(Conta c) {
        return switch (c.getStatus()) {
            case ATIVA -> "Ativa";
            case BLOQUEADA -> "Bloqueada";
            case ENCERRADA -> "Encerrada";
        };
    }

    private Linha selecionada() {
        int i = tabela.getSelectedRow();
        return i >= 0 && i < visiveis.size() ? visiveis.get(i) : null;
    }

    private void atualizarAcoes() {
        Linha l = selecionada();
        btExtrato.setEnabled(l != null);
        btBloquear.setEnabled(l != null && l.conta().getStatus() == StatusConta.ATIVA);
        btDesbloquear.setEnabled(l != null && l.conta().getStatus() == StatusConta.BLOQUEADA);
        btEncerrar.setEnabled(l != null && l.conta().getStatus() != StatusConta.ENCERRADA);
        if (l == null) {
            if (!todas.isEmpty() && !visiveis.isEmpty()) contexto.setText("Selecione uma conta na tabela para ver as ações disponíveis.");
            return;
        }
        Conta c = l.conta();
        String dica = switch (c.getStatus()) {
            case BLOQUEADA -> "Bloqueada: o cliente não consegue operar nem entrar. Desbloqueie para liberar o acesso (o contador de PIN é zerado).";
            case ENCERRADA -> "Encerrada: não aceita mais operações. Só dá para consultar o extrato.";
            case ATIVA -> c.getSaldo().signum() != 0
                    ? "Para encerrar, o saldo precisa estar zerado (hoje: " + Dinheiro.formatar(c.getSaldo()) + ")."
                    : "Saldo zerado: a conta pode ser encerrada.";
        };
        contexto.setText("Conta #" + c.getId() + " de " + l.cliente() + ". " + dica);
    }

    // ------------------------------------------------------------------ ações

    private void verExtrato() {
        Linha l = selecionada();
        if (l != null) new JanelaExtrato(app, l.conta(), l.cliente()).setVisible(true);
    }

    private void acao(String qual) {
        Linha l = selecionada();
        if (l == null) throw new BancoException.OperacaoInvalida("Selecione uma conta na tabela primeiro.");
        Conta c = l.conta();
        if (qual.equals("encerrar") && !Ui.confirmar(this, "Encerrar a conta #" + c.getId() + " de " + l.cliente()
                + "?\nDepois disso ela não aceita mais operações (o extrato continua disponível).")) return;
        if (qual.equals("bloquear") && !Ui.confirmar(this, "Bloquear a conta #" + c.getId() + " de " + l.cliente()
                + "?\nO cliente não conseguirá entrar nem operar até você desbloquear.")) return;
        Ui.executar(this, () -> {
            switch (qual) {
                case "bloquear" -> app.banco.bloquear(c.getId());
                case "desbloquear" -> app.banco.desbloquear(c.getId());
                default -> app.banco.encerrar(c.getId());
            }
            return switch (qual) {
                case "bloquear" -> "Conta #" + c.getId() + " (" + l.cliente() + ") bloqueada. Ela recusa depósitos, saques e transferências até ser desbloqueada.";
                case "desbloquear" -> "Conta #" + c.getId() + " (" + l.cliente() + ") desbloqueada. O contador de PIN foi zerado e o cliente já pode entrar.";
                default -> "Conta #" + c.getId() + " (" + l.cliente() + ") encerrada. Ela não aceita mais operações; o extrato continua disponível.";
            };
        }, texto -> {
            Ui.definirMensagem(mensagem, texto, true);
            atualizar();
        }, causa -> {
            Ui.definirMensagem(mensagem, Ui.mensagem(causa), false);
            Ui.erro(this, Ui.mensagem(causa));
            atualizar();
        });
    }

    private void novoCliente() {
        JTextField nome = new JTextField(24);
        Dialogo.abrir(this, "Novo cliente", "Cadastre o cliente. Depois use <b>Nova conta</b> para abrir uma conta para ele.",
                Ui.formulario("Nome completo", nome), "Cadastrar", () -> {
                    String n = nome.getText();
                    return () -> {
                        Cliente c = app.banco.criarCliente(n);
                        return "Cliente #" + c.getId() + " (" + c.getNome() + ") cadastrado. Agora abra uma conta para ele em Nova conta.";
                    };
                }, texto -> {
                    Ui.definirMensagem(mensagem, texto, true);
                    atualizar();
                });
    }

    private void novaConta() {
        List<Cliente> clientes = app.clientes.listar();
        if (clientes.isEmpty()) {
            Ui.erro(this, "Ainda não há clientes. Cadastre um cliente em \"Novo cliente\" antes de abrir uma conta.");
            return;
        }
        JComboBox<ItemCliente> cliente = new JComboBox<>();
        clientes.forEach(c -> cliente.addItem(new ItemCliente(c.getId(), c.getNome())));
        Linha l = selecionada();
        if (l != null) {
            for (int i = 0; i < cliente.getItemCount(); i++) if (cliente.getItemAt(i).id() == l.conta().getClienteId()) cliente.setSelectedIndex(i);
        }
        JComboBox<String> tipo = new JComboBox<>(new String[] {"Conta corrente", "Conta poupança"});
        JTextField saldo = new JTextField("0,00", 12);
        JPasswordField pin = new JPasswordField(12);
        JPasswordField senha = new JPasswordField(12);
        Dialogo.abrir(this, "Nova conta", "A conta é aberta já com o saldo inicial informado (use 0,00 para começar vazia). "
                        + "O PIN e a senha de transação ficam com o cliente.",
                Ui.formulario("Cliente", cliente, "Tipo", tipo, "Saldo inicial (R$)", saldo, "PIN (4 a 8 dígitos)", pin,
                        "Senha de transação", senha), "Abrir conta", () -> {
                    ItemCliente escolhido = (ItemCliente) cliente.getSelectedItem();
                    String t = tipo.getSelectedIndex() == 1 ? "POUPANCA" : "CORRENTE";
                    BigDecimal valor = Ui.lerValor(saldo, "Saldo inicial");
                    String p = new String(pin.getPassword());
                    String s = new String(senha.getPassword());
                    return () -> Mensagens.contaCriada(escolhido.nome(), app.banco.abrirConta(escolhido.id(), t, valor, p, s));
                }, texto -> {
                    Ui.definirMensagem(mensagem, texto, true);
                    atualizar();
                });
    }
}
