package gui.ds;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/** Valores de design do JY Bank: cores (por tema), espaçamentos, raios e tipografia. */
public final class Tokens {
    private Tokens() { }

    // ---- marca (iguais nos dois temas)
    public static final Color NOITE = new Color(0x2C0735);
    public static final Color ROXO_PROFUNDO = new Color(0x4E148C);
    public static final Color ROXO = new Color(0x613DC1);
    public static final Color LILAS = new Color(0x858AE3);
    public static final Color CIANO = new Color(0x97DFFC);

    // ---- espaçamento (px)
    public static final int ESP_1 = 4, ESP_2 = 8, ESP_3 = 12, ESP_4 = 16, ESP_5 = 24, ESP_6 = 32, ESP_7 = 48;
    // ---- raios
    public static final int RAIO_P = 8, RAIO_M = 12, RAIO_G = 16, RAIO_XG = 24;

    // ---- paletas (claro, escuro)
    private static Color c(int rgb) { return new Color(rgb); }
    private static Color c(int rgb, int alfa) { return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alfa); }
    private static Color t(Color claro, Color escuro) { return Tema.escuro() ? escuro : claro; }

    private static final Color FUNDO_C = c(0xF5F3FB), FUNDO_E = c(0x120A1F);
    private static final Color SUP_C = c(0xFFFFFF), SUP_E = c(0x1D1232);
    private static final Color SUP_ALTA_C = c(0xFFFFFF), SUP_ALTA_E = c(0x2A1B47);
    private static final Color CAMPO_C = c(0xF3F0FB), CAMPO_E = c(0x150C25);
    private static final Color TEXTO_C = c(0x1B1530), TEXTO_E = c(0xF2EEFB);
    private static final Color SUAVE_C = c(0x5E5979), SUAVE_E = c(0xB6AED2);
    private static final Color BORDA_C = c(0xDCD6F0), BORDA_E = c(0x3B2B5C);
    private static final Color DIV_C = c(0xECE8F8), DIV_E = c(0x2E2049);
    private static final Color PRIM_C = ROXO, PRIM_E = c(0x6D49D6);
    private static final Color PRIM_H_C = c(0x7048D3), PRIM_H_E = c(0x7E5CE6);
    private static final Color PRIM_P_C = ROXO_PROFUNDO, PRIM_P_E = c(0x5836B5);
    private static final Color ACENTO_C = c(0x5B34BA), ACENTO_E = CIANO;
    private static final Color OK_C = c(0x0B7A52), OK_E = c(0x3DDC97);
    private static final Color ERRO_C = c(0xC2253F), ERRO_E = c(0xFF7D95);
    private static final Color AVISO_C = c(0x935200), AVISO_E = c(0xFFB84D);
    private static final Color INFO_C = c(0x2F55C8), INFO_E = c(0x8FB5FF);
    private static final Color OK_F_C = c(0xE2F6EE), OK_F_E = c(0x12382B);
    private static final Color ERRO_F_C = c(0xFCE6EA), ERRO_F_E = c(0x45182A);
    private static final Color AVISO_F_C = c(0xFFF0D6), AVISO_F_E = c(0x45300F);
    private static final Color INFO_F_C = c(0xE4ECFF), INFO_F_E = c(0x1A2B52);
    private static final Color SOMBRA_C = c(0x3C1E78, 28), SOMBRA_E = c(0x000000, 90);
    private static final Color SEL_C = c(0xE7E1F9), SEL_E = c(0x3A2B66);
    private static final Color TRILHO_C = c(0xE7E2F5), TRILHO_E = c(0x30214D);

    public static Color fundo() { return t(FUNDO_C, FUNDO_E); }
    public static Color superficie() { return t(SUP_C, SUP_E); }
    /** Cartão elevado, folhas e menus. */
    public static Color superficieAlta() { return t(SUP_ALTA_C, SUP_ALTA_E); }
    public static Color campo() { return t(CAMPO_C, CAMPO_E); }
    public static Color texto() { return t(TEXTO_C, TEXTO_E); }
    public static Color textoSuave() { return t(SUAVE_C, SUAVE_E); }
    public static Color textoSobrePrimaria() { return Color.WHITE; }
    public static Color borda() { return t(BORDA_C, BORDA_E); }
    public static Color divisor() { return t(DIV_C, DIV_E); }
    public static Color primaria() { return t(PRIM_C, PRIM_E); }
    public static Color primariaHover() { return t(PRIM_H_C, PRIM_H_E); }
    public static Color primariaPressionada() { return t(PRIM_P_C, PRIM_P_E); }
    public static Color acento() { return t(ACENTO_C, ACENTO_E); }
    public static Color sucesso() { return t(OK_C, OK_E); }
    public static Color erro() { return t(ERRO_C, ERRO_E); }
    public static Color aviso() { return t(AVISO_C, AVISO_E); }
    public static Color info() { return t(INFO_C, INFO_E); }
    public static Color sucessoFundo() { return t(OK_F_C, OK_F_E); }
    public static Color erroFundo() { return t(ERRO_F_C, ERRO_F_E); }
    public static Color avisoFundo() { return t(AVISO_F_C, AVISO_F_E); }
    public static Color infoFundo() { return t(INFO_F_C, INFO_F_E); }
    public static Color sombra() { return t(SOMBRA_C, SOMBRA_E); }
    public static Color selecao() { return t(SEL_C, SEL_E); }
    public static Color trilho() { return t(TRILHO_C, TRILHO_E); }

    private static final Color[] CAT_C = {c(0x613DC1), c(0x0E8FA3), c(0xD6336C), c(0xD9822B), c(0x2F7DE1), c(0x2E9E6B)};
    private static final Color[] CAT_E = {c(0x9B7BFF), c(0x4FD1E8), c(0xFF6FA1), c(0xFFB454), c(0x6AA4FF), c(0x4EDC9C)};

    /** Seis cores distinguíveis para gráficos. */
    public static Color[] categorias() { return (Tema.escuro() ? CAT_E : CAT_C).clone(); }

    public static GradientPaint gradienteMarca(float x0, float y0, float x1, float y1) {
        return new GradientPaint(x0, y0, ROXO_PROFUNDO, x1, y1, Tema.escuro() ? c(0x7A55E0) : ROXO);
    }

    // ---- tipografia
    public enum Tipo { DISPLAY, TITULO, SUBTITULO, CORPO, CORPO_FORTE, LEGENDA, NUMERO }

    private static boolean fontesCarregadas;
    private static String familia = Font.SANS_SERIF;
    private static final Map<Tipo, Font> FONTES = new EnumMap<>(Tipo.class);

    /** Registra a Roboto embutida; se falhar segue com a fonte padrão do Java. */
    public static synchronized void carregarFontes() {
        if (fontesCarregadas) return;
        fontesCarregadas = true;
        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            for (String arquivo : new String[] {"/fontes/Roboto-Regular.ttf", "/fontes/Roboto-Bold.ttf"}) {
                try (InputStream in = Tokens.class.getResourceAsStream(arquivo)) {
                    if (in == null) return;
                    Font f = Font.createFont(Font.TRUETYPE_FONT, in);
                    ge.registerFont(f);
                    familia = f.getFamily();
                }
            }
        } catch (Exception e) {
            familia = Font.SANS_SERIF;
        }
    }

    /** Fonte da marca com estilo e tamanho livres (usada por gui.Marca). */
    public static Font fonte(int estilo, float tamanho) {
        carregarFontes();
        return new Font(familia, estilo, 14).deriveFont(estilo, tamanho);
    }

    public static synchronized Font fonte(Tipo tipo) {
        Font f = FONTES.get(tipo);
        if (f == null) {
            f = switch (tipo) {
                case DISPLAY -> fonte(Font.BOLD, 32);
                case TITULO -> fonte(Font.BOLD, 22);
                case SUBTITULO -> fonte(Font.BOLD, 17);
                case CORPO -> fonte(Font.PLAIN, 14);
                case CORPO_FORTE -> fonte(Font.BOLD, 14);
                case LEGENDA -> fonte(Font.PLAIN, 12);
                case NUMERO -> fonte(Font.BOLD, 28);
            };
            FONTES.put(tipo, f);
        }
        return f;
    }

    private static double luminancia(Color c) {
        double[] v = {c.getRed() / 255.0, c.getGreen() / 255.0, c.getBlue() / 255.0};
        for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    /** Razão de contraste WCAG entre duas cores (1 a 21). */
    public static double contraste(Color a, Color b) {
        double la = luminancia(a), lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** Mistura {@code a} sobre {@code b} (0 = b, 1 = a). */
    public static Color misturar(Color a, Color b, double p) {
        return new Color((int) Math.round(a.getRed() * p + b.getRed() * (1 - p)),
                (int) Math.round(a.getGreen() * p + b.getGreen() * (1 - p)),
                (int) Math.round(a.getBlue() * p + b.getBlue() * (1 - p)));
    }

    public static Color escuroOuClaro(Color escuro, Color claro) { return Tema.escuro() ? escuro : claro; }

    public static Color comAlfa(Color c, int alfa) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), alfa); }
}
