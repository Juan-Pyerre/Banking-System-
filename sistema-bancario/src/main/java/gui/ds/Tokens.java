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

    // ---- marca (iguais nos dois temas) — paleta sóbria (Q15): grafite, verde-escuro e neutros quentes
    public static final Color GRAFITE = new Color(0x23272A);
    public static final Color VERDE = new Color(0x2F5D4E);
    public static final Color VERDE_ESCURO = new Color(0x264C40);
    public static final Color VERDE_CLARO = new Color(0x5E8C7C);
    public static final Color SALVIA = new Color(0x9DBDB0);

    // nomes antigos (paleta roxa, Q10), mantidos só para compatibilidade: apontam para a paleta sóbria
    /** @deprecated use {@link #GRAFITE} */ @Deprecated public static final Color NOITE = GRAFITE;
    /** @deprecated use {@link #VERDE_ESCURO} */ @Deprecated public static final Color ROXO_PROFUNDO = VERDE_ESCURO;
    /** @deprecated use {@link #VERDE} */ @Deprecated public static final Color ROXO = VERDE;
    /** @deprecated use {@link #VERDE_CLARO} */ @Deprecated public static final Color LILAS = VERDE_CLARO;
    /** @deprecated use {@link #SALVIA} */ @Deprecated public static final Color CIANO = SALVIA;

    // ---- espaçamento (px)
    public static final int ESP_1 = 4, ESP_2 = 8, ESP_3 = 12, ESP_4 = 16, ESP_5 = 24, ESP_6 = 32, ESP_7 = 48;
    // ---- raios
    public static final int RAIO_P = 8, RAIO_M = 12, RAIO_G = 16, RAIO_XG = 24;

    // ---- paletas (claro, escuro)
    private static Color c(int rgb) { return new Color(rgb); }
    private static Color c(int rgb, int alfa) { return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alfa); }
    private static Color t(Color claro, Color escuro) { return Tema.escuro() ? escuro : claro; }

    private static final Color FUNDO_C = c(0xF4F3F0), FUNDO_E = c(0x16181A);
    private static final Color SUP_C = c(0xFFFFFF), SUP_E = c(0x202326);
    private static final Color SUP_ALTA_C = c(0xFFFFFF), SUP_ALTA_E = c(0x2A2D31);
    private static final Color CAMPO_C = c(0xFAF9F7), CAMPO_E = c(0x1B1D20);
    private static final Color TEXTO_C = c(0x1E2124), TEXTO_E = c(0xECEBE8);
    private static final Color SUAVE_C = c(0x5F6368), SUAVE_E = c(0xA7ABAD);
    private static final Color BORDA_C = c(0xDAD8D2), BORDA_E = c(0x33373B);
    private static final Color DIV_C = c(0xE9E7E2), DIV_E = c(0x2A2D31);
    private static final Color PRIM_C = VERDE, PRIM_E = c(0x3B6A5A);
    private static final Color PRIM_H_C = VERDE_ESCURO, PRIM_H_E = c(0x447565);
    private static final Color PRIM_P_C = c(0x1F3F35), PRIM_P_E = c(0x325A4C);
    private static final Color ACENTO_C = VERDE, ACENTO_E = c(0x8FB8A8);
    private static final Color OK_C = c(0x356B4C), OK_E = c(0x86BC97);
    private static final Color ERRO_C = c(0xA23B33), ERRO_E = c(0xE3928A);
    private static final Color AVISO_C = c(0x94512A), AVISO_E = c(0xD9A27A);
    private static final Color INFO_C = c(0x4D5A56), INFO_E = c(0xB3BDB9);
    private static final Color OK_F_C = c(0xE6EFE9), OK_F_E = c(0x1F2E26);
    private static final Color ERRO_F_C = c(0xF5E5E3), ERRO_F_E = c(0x3A2422);
    private static final Color AVISO_F_C = c(0xF4EAE1), AVISO_F_E = c(0x382A20);
    private static final Color INFO_F_C = c(0xECEDEA), INFO_F_E = c(0x272A2C);
    private static final Color SOMBRA_C = c(0x000000, 20), SOMBRA_E = c(0x000000, 90);
    private static final Color SEL_C = c(0xE2EAE6), SEL_E = c(0x2D3B36);
    private static final Color TRILHO_C = c(0xE6E4DF), TRILHO_E = c(0x2E3236);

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

    // gráficos: só verdes e cinzas (Q15), com luminâncias bem separadas
    private static final Color[] CAT_C = {c(0x2F5D4E), c(0x8A9590), c(0x6F9C8A), c(0x3E4448), c(0xB9C9C1), c(0x5B6B64)};
    private static final Color[] CAT_E = {c(0x7FAE9C), c(0xC4CAC6), c(0x4C7A69), c(0x8E9692), c(0xA9C9BC), c(0x5E6663)};

    /** Seis tons distinguíveis para gráficos. */
    public static Color[] categorias() { return (Tema.escuro() ? CAT_E : CAT_C).clone(); }

    /** Cor sólida dos destaques (cartão de saldo, avatar, cabeçalhos): sem degradê (Q15). */
    public static Color corDestaque() { return Tema.escuro() ? c(0x2C4A40) : VERDE; }

    /**
     * Mantido pela API (0.1.x): devolve uma pintura <b>sólida</b> na cor de destaque. O nome ficou, o degradê saiu (Q15).
     */
    public static GradientPaint gradienteMarca(float x0, float y0, float x1, float y1) {
        Color cor = corDestaque();
        return new GradientPaint(x0, y0, cor, x1, y1, cor);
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
