package gui.mobile;

import gui.MonitorInatividade;
import java.awt.Component;
import java.util.function.Supplier;
import javax.swing.JPanel;
import javax.swing.Timer;
import servico.SessaoCliente;

/** Controla a expiração da sessão do app por inatividade: aviso em folha inferior 30 s antes e saída automática (Q7). */
final class Sessao {
    private final AppCelular app;
    private final Component raiz;
    /** Os testes trocam por uma sessão de poucos segundos. */
    Supplier<SessaoCliente> fabrica = SessaoCliente::new;
    private SessaoCliente sessao;
    private MonitorInatividade monitor;
    private Timer contagem;

    Sessao(AppCelular app, Component raiz) {
        this.app = app;
        this.raiz = raiz;
    }

    void iniciar() {
        parar();
        sessao = fabrica.get();
        monitor = new MonitorInatividade(app, sessao, this::avisar, this::expirar);
        monitor.iniciar();
    }

    void parar() {
        if (contagem != null) { contagem.stop(); contagem = null; }
        if (monitor != null) { monitor.parar(); monitor = null; }
        sessao = null;
    }

    boolean ativa() { return monitor != null; }

    private void avisar() {
        SessaoCliente s = sessao;
        MonitorInatividade m = monitor;
        if (s == null || m == null) return;
        JPanel p = Folhas.coluna();
        Rotulo titulo = Rotulo.subtitulo("Você ainda está aí?");
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(titulo);
        p.add(Tela.espaco(8));
        Rotulo texto = Rotulo.suave("");
        texto.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(texto);
        Runnable atualizar = () -> {
            long seg = s.restante().toSeconds();
            texto.setText(Rotulo.html("Por segurança, sua sessão será encerrada em " + seg + " s por falta de uso.", Folhas.LARGURA));
        };
        atualizar.run();
        p.add(Tela.espaco(22));
        p.add(Tela.esticar(BotaoApp.primario("Continuar conectado", () -> {
            m.continuar();
            app.fecharFolha();
            if (contagem != null) contagem.stop();
        })));
        p.add(Tela.espaco(8));
        p.add(Tela.esticar(BotaoApp.fantasma("Sair agora", () -> {
            if (contagem != null) contagem.stop();
            app.fecharFolha();
            app.sair(null);
        })));
        if (contagem != null) contagem.stop();
        contagem = new Timer(1000, e -> atualizar.run());
        contagem.start();
        app.folha(p, false);
    }

    private void expirar() {
        String msg = sessao == null ? new SessaoCliente().mensagemExpirada() : sessao.mensagemExpirada();
        if (contagem != null) { contagem.stop(); contagem = null; }
        app.sair(msg);
    }
}
