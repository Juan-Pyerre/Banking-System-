package gui.mobile;

import static gui.mobile.Apoio.*;

import app.Aplicacao;
import domain.Conta;
import gui.ds.Tema;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Grava um PNG de cada tela do app nos dois temas. Uso: {@code java -cp ... gui.mobile.GeradorPrevias [pasta]}
 * (padrão: build/app/previas).
 */
public final class GeradorPrevias {
    private static File pasta;
    private static JanelaCelular janela;
    private static String tema;

    private GeradorPrevias() { }

    public static void main(String[] args) throws Exception {
        pasta = new File(args.length > 0 ? args[0] : "build/app/previas");
        pasta.mkdirs();
        naTela(Tema::instalarVisual);
        for (boolean escuro : new boolean[] {false, true}) {
            tema = escuro ? "escuro" : "claro";
            naTela(() -> Tema.definir(escuro));
            gerar();
        }
        System.out.println("Prévias gravadas em " + pasta.getAbsolutePath());
        System.exit(0);
    }

    private static Tela topo() {
        return achar(janela, Navegador.class).stream().filter(Component::isVisible).findFirst().orElseThrow().topo();
    }

    private static void gerar() throws Exception {
        Aplicacao app = novaAplicacao();
        Conta conta = cenarioCompleto(app);
        Conta poupanca = conta(app, "Rita Nunes", "POUPANCA", "50.00");
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().irParaAcesso(null);
        });
        foto("01-acesso");
        naTela(() -> janela.celular().irParaAcesso("Sua sessão foi encerrada após 5 min sem uso. Entre de novo com o número da conta e o PIN."));
        foto("02-acesso-sessao-expirada");

        naTela(() -> janela.celular().entrar(conta));
        pausa();
        foto("03-inicio");
        naTela(() -> rolar(9999));
        foto("04-inicio-fim");
        naTela(() -> { rolar(0); janela.celular().saldoOculto(true); });
        foto("05-inicio-saldo-oculto");
        naTela(() -> janela.celular().saldoOculto(false));

        naTela(() -> janela.celular().abrirAba(Aba.PIX));
        pausa();
        foto("06-pix-enviar");
        naTela(() -> ((TelaPix) topo()).mostrarAba(1));
        pausa();
        foto("07-pix-chaves");
        naTela(() -> {
            ((TelaPix) topo()).mostrarAba(0);
            achar(topo(), CampoApp.class).get(0).texto("joao.alves@exemplo.com");
            achar(topo(), BotaoApp.class).get(0).doClick(0);
        });
        pausa();
        naTela(() -> { for (char d : "12590".toCharArray()) ((TelaValor) topo()).tecla(String.valueOf(d)); });
        foto("08-pix-valor");
        naTela(() -> ((TelaValor) topo()).botao().doClick(0));
        foto("09-pix-confirmar");
        naTela(() -> achar(janela.celular(), BotaoApp.class).stream().filter(b -> b.getText().equals("Enviar Pix")).findFirst().orElseThrow().doClick(0));
        pausa();
        foto("10-comprovante");

        naTela(() -> {
            janela.celular().abrirAba(Aba.INICIO);
            janela.celular().empilhar(new TelaTransferir(janela.celular()));
        });
        foto("11-transferir");
        naTela(() -> {
            janela.celular().voltar();
            janela.celular().empilhar(new TelaDepositar(janela.celular()));
            for (char d : "600000".toCharArray()) ((TelaValor) topo()).tecla(String.valueOf(d));
        });
        foto("12-depositar");
        naTela(() -> {
            janela.celular().voltar();
            janela.celular().pedirSenha("Senha de transação", "Valores a partir de R$ 5.000,00 pedem a senha de transação.", "Transferir", s -> { });
        });
        foto("13-senha");
        naTela(() -> { janela.celular().fecharFolha(); janela.celular().abrirAba(Aba.CARTOES); });
        pausa();
        foto("14-cartoes");
        naTela(() -> achar(topo(), Carrossel.class).get(0).selecionar(1));
        foto("15-cartoes-bloqueado");
        naTela(() -> achar(topo(), BotaoRedondo.class).get(0).getMouseListeners()[1].mouseReleased(null));
        naTela(() -> janela.celular().abrirAba(Aba.EXTRATO));
        pausa();
        foto("16-extrato");
        naTela(() -> ((TelaExtrato) topo()).filtrar(4));
        foto("17-extrato-cartao");
        naTela(() -> janela.celular().abrirAba(Aba.PERFIL));
        foto("18-perfil");
        naTela(() -> janela.celular().abrirAba(Aba.PIX));
        naTela(() -> janela.celular().mensagem("Pix não enviado", "Saldo insuficiente: você tem R$ 120,00 disponíveis e tentou enviar R$ 500,00. Faça um depósito ou envie um valor menor.", Tipo.ERRO));
        foto("19-mensagem-erro");

        naTela(() -> { janela.celular().fecharFolha(); janela.celular().entrar(poupanca); janela.celular().abrirAba(Aba.CARTOES); });
        pausa();
        foto("20-cartoes-poupanca");
        naTela(() -> janela.celular().abrirAba(Aba.EXTRATO));
        pausa();
        foto("21-extrato-conta-nova");
        naTela(() -> { janela.descartar(); janela = null; });

        // aviso de sessão prestes a expirar
        naTela(() -> {
            janela = JanelaCelular.criar(app, 1.0);
            janela.celular().sessao().fabrica = () -> new servico.SessaoCliente(java.time.Duration.ofSeconds(32),
                    java.time.Duration.ofSeconds(30), java.time.Clock.systemUTC());
            janela.celular().entrar(conta);
        });
        Thread.sleep(3200);
        foto("22-aviso-de-sessao");
        naTela(() -> { janela.descartar(); janela = null; });

        // tela baixa do PC: o celular inteiro reduzido a 70%
        naTela(() -> {
            janela = JanelaCelular.criar(app, 0.7);
            janela.celular().entrar(conta);
        });
        pausa();
        foto("23-tela-baixa");
        naTela(() -> { janela.descartar(); janela = null; });
    }

    private static void rolar(int y) {
        layout(janela.getContentPane());
        for (javax.swing.JScrollPane s : achar(topo(), javax.swing.JScrollPane.class)) s.getVerticalScrollBar().setValue(y);
    }

    private static void pausa() throws InterruptedException {
        Thread.sleep(700);
        naTela(() -> { });
    }

    private static void foto(String nome) throws IOException {
        BufferedImage img = new BufferedImage(Corpo.LARGURA, Corpo.ALTURA, BufferedImage.TYPE_INT_ARGB);
        naTela(() -> {
            janela.validate();
            layout(janela.getContentPane());
            layout(janela.getContentPane());
            Graphics2D g = img.createGraphics();
            g.setColor(new Color(0x8D8A99));
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            janela.getContentPane().paint(g);
            g.dispose();
        });
        ImageIO.write(img, "png", new File(pasta, tema + "-" + nome + ".png"));
    }
}
