package gui.ds;

import static org.junit.jupiter.api.Assertions.*;

import domain.TipoTransacao;
import domain.Transacao;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JComponent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Contraste das paletas, pintura de todos os componentes/ícones nos dois temas e ouvintes de tema. */
class DesignSystemTest {

    @AfterEach
    void voltarAoClaro() { Tema.definir(false); }

    private static void conferir(String nome, Color texto, Color fundo, double minimo) {
        double c = Tokens.contraste(texto, fundo);
        assertTrue(c >= minimo, nome + ": contraste " + String.format("%.2f", c) + " < " + minimo
                + " (tema " + (Tema.escuro() ? "escuro" : "claro") + ")");
    }

    @Test
    void contrasteAAnosDoisTemas() {
        for (boolean escuro : new boolean[] {false, true}) {
            Tema.definir(escuro);
            for (Color fundo : new Color[] {Tokens.fundo(), Tokens.superficie(), Tokens.superficieAlta(), Tokens.campo()}) {
                conferir("texto", Tokens.texto(), fundo, 4.5);
                conferir("textoSuave", Tokens.textoSuave(), fundo, 4.5);
                conferir("acento", Tokens.acento(), fundo, 4.5);
            }
            conferir("textoSobrePrimaria/primaria", Tokens.textoSobrePrimaria(), Tokens.primaria(), 4.5);
            conferir("textoSobrePrimaria/hover", Tokens.textoSobrePrimaria(), Tokens.primariaHover(), 4.5);
            conferir("textoSobrePrimaria/pressionada", Tokens.textoSobrePrimaria(), Tokens.primariaPressionada(), 4.5);
            conferir("sucesso", Tokens.sucesso(), Tokens.superficie(), 4.5);
            conferir("erro", Tokens.erro(), Tokens.superficie(), 4.5);
            conferir("aviso", Tokens.aviso(), Tokens.superficie(), 4.5);
            conferir("info", Tokens.info(), Tokens.superficie(), 4.5);
            conferir("sucesso/chip", Tokens.sucesso(), Tokens.sucessoFundo(), 4.5);
            conferir("erro/chip", Tokens.erro(), Tokens.erroFundo(), 4.5);
            conferir("aviso/chip", Tokens.aviso(), Tokens.avisoFundo(), 4.5);
            conferir("info/chip", Tokens.info(), Tokens.infoFundo(), 4.5);
            assertEquals(6, Tokens.categorias().length);
        }
    }

    @Test
    void contrasteConhecido() {
        assertEquals(21.0, Tokens.contraste(Color.BLACK, Color.WHITE), 0.01);
        assertEquals(1.0, Tokens.contraste(Color.WHITE, Color.WHITE), 0.001);
    }

    @Test
    void todosOsComponentesPintamNosDoisTemas() {
        for (boolean escuro : new boolean[] {false, true}) {
            Tema.definir(escuro);
            BufferedImage img = Vitrine.renderizar(Vitrine.montar(), 1000);
            assertTrue(img.getHeight() > 500);
            assertTrue(pintou(img), "vitrine vazia no tema " + (escuro ? "escuro" : "claro"));
        }
    }

    @Test
    void todosOsIconesPintamNosDoisTemas() {
        for (boolean escuro : new boolean[] {false, true}) {
            Tema.definir(escuro);
            for (Icones.Nome n : Icones.Nome.values()) {
                for (int tam : new int[] {16, 24, 48}) {
                    BufferedImage img = new BufferedImage(tam, tam, BufferedImage.TYPE_INT_ARGB);
                    java.awt.Graphics2D g = img.createGraphics();
                    Icones.icone(n, tam).paintIcon(null, g, 0, 0);
                    g.dispose();
                    assertTrue(pintou(img), "ícone " + n + " não desenhou nada em " + tam + " px");
                }
            }
            assertTrue(pintou(Vitrine.renderizar(Vitrine.iconesPainel(), 700)));
        }
    }

    @Test
    void itemListaTrataTodosOsTiposDeTransacao() {
        for (TipoTransacao t : TipoTransacao.values()) {
            ItemLista item = ItemLista.transacao(Transacao.nova(1, t, new BigDecimal("10.00"), null, null, null));
            assertNotNull(item);
            assertTrue(Vitrine.renderizar(item, 400).getHeight() > 10);
        }
    }

    @Test
    void campoValorDigitaEmCentavos() {
        CampoValor c = new CampoValor();
        assertNull(c.valor());
        c.campo().setText("1");
        assertEquals(new BigDecimal("0.01"), c.valor());
        c.campo().setText("12345");
        assertEquals(new BigDecimal("123.45"), c.valor());
        c.valor(new BigDecimal("1250.50"));
        assertEquals(new BigDecimal("1250.50"), c.valor());
        c.texto("");
        assertNull(c.valor());
    }

    @Test
    void campoSenhaEscondeETextoSimples() {
        CampoSenha s = new CampoSenha("PIN");
        s.campo().setText("1234");
        assertEquals("1234", s.senha());
        CampoTexto t = new CampoTexto("Nome");
        t.texto("Ana");
        assertEquals("Ana", t.texto());
        t.erro("Preencha o nome.");
        t.erro(null);
    }

    @Test
    void temaAvisaOuvintesEPodeSerRemovido() {
        AtomicInteger n = new AtomicInteger();
        Runnable ouvinte = n::incrementAndGet;
        Tema.definir(false);
        Tema.ouvir(ouvinte);
        Tema.definir(true);
        assertTrue(Tema.escuro());
        assertEquals(1, n.get());
        Tema.definir(false);
        assertEquals(2, n.get());
        Tema.pararDeOuvir(ouvinte);
        Tema.definir(true);
        assertEquals(2, n.get());
    }

    @Test
    void alternarInverteEGravaPreferencia() {
        AtomicInteger gravou = new AtomicInteger();
        Tema.registrarGravador(e -> gravou.incrementAndGet());
        Tema.definir(false);
        Tema.alternar();
        assertTrue(Tema.escuro());
        assertEquals(1, gravou.get());
        Tema.registrarGravador(null);
    }

    @Test
    void coresMudamComOTema() {
        Tema.definir(false);
        Color claro = Tokens.fundo();
        Tema.definir(true);
        assertNotEquals(claro, Tokens.fundo());
    }

    @Test
    void graficosSemDadosNaoQuebram() {
        for (JComponent c : new JComponent[] {new GraficoRosca(), new GraficoBarras(), new GraficoLinha(), new BarraProgresso()}) {
            c.setSize(300, 200);
            BufferedImage img = new BufferedImage(300, 200, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();
            c.paint(g);
            g.dispose();
        }
    }

    private static boolean pintou(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++)
                if ((img.getRGB(x, y) >>> 24) != 0) return true;
        return false;
    }
}
