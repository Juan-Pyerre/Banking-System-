import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Gera o monograma JY da paleta sóbria (Q15) — quadrado grafite, letras brancas e um traço verde — em todos os
 * tamanhos usados pelo programa, mais o logo e o .ico do instalador. Tudo desenhado aqui, sem baixar nada.
 *
 * Uso (de dentro de sistema-bancario/):  java scripts/GerarIcones.java
 */
public class GerarIcones {
    static final Color GRAFITE = new Color(0x23272A);
    static final Color VERDE = new Color(0x5E8C7C);   // traço: tom claro do verde, visível sobre o grafite
    static final Color BRANCO = new Color(0xF4F3F0);

    public static void main(String[] args) throws Exception {
        Font roboto;
        try (InputStream in = Files.newInputStream(Path.of("src/main/resources/fontes/Roboto-Bold.ttf"))) {
            roboto = Font.createFont(Font.TRUETYPE_FONT, in);
        }
        Path pasta = Path.of("src/main/resources/imagens");
        List<BufferedImage> paraIco = new ArrayList<>();
        for (int t : new int[] {16, 24, 32, 48, 64, 128, 256, 512}) {
            BufferedImage img = icone(t, roboto);
            ImageIO.write(img, "png", pasta.resolve("icone-" + t + ".png").toFile());
            if (t <= 256) paraIco.add(img);
        }
        ImageIO.write(icone(512, roboto), "png", new File("assets/icone.png"));
        ImageIO.write(logo(roboto), "png", pasta.resolve("logo.png").toFile());
        escreverIco(paraIco, Path.of("assets/icone.ico"));
        System.out.println("Ícones gerados em " + pasta + " e assets/");
    }

    static Graphics2D qualidade(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g;
    }

    /** Quadrado arredondado grafite com "JY" branco e um traço verde embaixo. */
    static BufferedImage icone(int t, Font base) {
        BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = qualidade(img);
        double r = t * 0.22;
        g.setColor(GRAFITE);
        g.fill(new RoundRectangle2D.Double(0, 0, t, t, r * 2, r * 2));
        g.setFont(base.deriveFont(Font.BOLD, t * 0.46f));
        FontMetrics fm = g.getFontMetrics();
        String s = "JY";
        int x = (t - fm.stringWidth(s)) / 2;
        int y = (int) (t * 0.47 + fm.getAscent() * 0.36);
        g.setColor(BRANCO);
        g.drawString(s, x, y);
        if (t >= 24) {
            g.setColor(VERDE);
            g.setStroke(new BasicStroke(Math.max(1.5f, t * 0.05f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int y2 = (int) (t * 0.78);
            g.drawLine((int) (t * 0.30), y2, (int) (t * 0.70), y2);
        }
        g.dispose();
        return img;
    }

    /** Logo horizontal (fundo transparente): monograma + "JY Bank" em grafite. */
    static BufferedImage logo(Font base) {
        int w = 856, h = 512;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = qualidade(img);
        BufferedImage ic = icone(256, base);
        g.drawImage(ic, 24, (h - 256) / 2, null);
        g.setColor(GRAFITE);
        g.setFont(base.deriveFont(Font.BOLD, 150f));
        FontMetrics fm = g.getFontMetrics();
        int y = h / 2 + fm.getAscent() / 2 - 20;
        g.drawString("JY", 312, y);
        g.setColor(new Color(0x2F5D4E));
        g.setFont(base.deriveFont(Font.BOLD, 96f));
        g.drawString("Bank", 316, y + 110);
        g.dispose();
        return img;
    }

    /** .ico com as imagens em PNG dentro (formato aceito pelo Windows Vista em diante e pelo jpackage). */
    static void escreverIco(List<BufferedImage> imagens, Path destino) throws Exception {
        List<byte[]> pngs = new ArrayList<>();
        for (BufferedImage i : imagens) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(i, "png", out);
            pngs.add(out.toByteArray());
        }
        int cabecalho = 6 + 16 * pngs.size();
        int total = cabecalho + pngs.stream().mapToInt(b -> b.length).sum();
        ByteBuffer buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        buf.putShort((short) 0).putShort((short) 1).putShort((short) pngs.size());
        int deslocamento = cabecalho;
        for (int k = 0; k < pngs.size(); k++) {
            int t = imagens.get(k).getWidth();
            buf.put((byte) (t >= 256 ? 0 : t)).put((byte) (t >= 256 ? 0 : t)).put((byte) 0).put((byte) 0);
            buf.putShort((short) 1).putShort((short) 32).putInt(pngs.get(k).length).putInt(deslocamento);
            deslocamento += pngs.get(k).length;
        }
        for (byte[] b : pngs) buf.put(b);
        Files.write(destino, buf.array());
    }
}
