package gui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/** Identidade visual do JY Bank: fonte e imagens (logo e ícones) embutidas no programa. */
final class Marca {
    static final String NOME = "JY Bank";
    static final String SUBTITULO = "Sistema Bancário";

    private Marca() { }

    static void carregarFontes() { gui.ds.Tokens.carregarFontes(); }

    static Font fonte(int estilo, float tamanho) { return gui.ds.Tokens.fonte(estilo, tamanho); }

    static Image icone(int tamanho) {
        try (InputStream in = Marca.class.getResourceAsStream("/imagens/icone-" + tamanho + ".png")) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    /** Ícones da janela (a barra de tarefas escolhe o tamanho certo). */
    static List<Image> icones() {
        List<Image> lista = new ArrayList<>();
        for (int t : new int[] {16, 32, 48, 64, 128, 256}) {
            Image i = icone(t);
            if (i != null) lista.add(i);
        }
        return lista;
    }

    /** Ícone do app redimensionado com suavização, para o cabeçalho. */
    static ImageIcon iconeEmTamanho(int tamanho) {
        Image base = icone(128);
        return base == null ? null : new ImageIcon(base.getScaledInstance(tamanho, tamanho, Image.SCALE_SMOOTH));
    }
}
