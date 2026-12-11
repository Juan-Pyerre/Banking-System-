package arquivo;

import domain.Comprovante;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import util.Dinheiro;

/** Exporta o comprovante em TXT (UTF-8) ou PDF 1.4 escrito à mão (Helvetica, WinAnsiEncoding). */
public final class ExportadorComprovante {
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private ExportadorComprovante() { }

    /** comprovante_<8 primeiros do protocolo>.txt */
    public static Path exportarTxt(Comprovante c, Path pasta) throws IOException {
        Path destino = caminho(c, pasta, "txt");
        Files.writeString(destino, textoSimples(c), StandardCharsets.UTF_8);
        return destino;
    }

    /** comprovante_<8 primeiros do protocolo>.pdf */
    public static Path exportarPdf(Comprovante c, Path pasta) throws IOException {
        Path destino = caminho(c, pasta, "pdf");
        Files.write(destino, gerarPdf(c));
        return destino;
    }

    private static Path caminho(Comprovante c, Path pasta, String extensao) throws IOException {
        Files.createDirectories(pasta);
        String p = c.protocolo();
        return pasta.resolve("comprovante_" + p.substring(0, Math.min(8, p.length())) + "." + extensao);
    }

    private static String textoSimples(Comprovante c) {
        List<String[]> linhas = linhas(c);
        int largura = linhas.stream().mapToInt(l -> l[0].length()).max().orElse(0);
        String barra = "=".repeat(52);
        StringBuilder sb = new StringBuilder(barra).append("\r\n").append("JY BANK\r\n").append(c.titulo()).append("\r\n").append(barra).append("\r\n");
        for (String[] l : linhas) sb.append(String.format("%-" + largura + "s : %s", l[0], l[1])).append("\r\n");
        return sb.append(barra).append("\r\n").toString();
    }

    private static List<String[]> linhas(Comprovante c) {
        List<String[]> linhas = new ArrayList<>();
        linhas.add(new String[] {"Protocolo", c.protocolo()});
        linhas.add(new String[] {"Data e hora", c.dataHora().format(DATA_HORA)});
        linhas.add(new String[] {"Valor", Dinheiro.formatar(c.valor())});
        if (c.tarifa().compareTo(BigDecimal.ZERO) > 0) linhas.add(new String[] {"Tarifa", Dinheiro.formatar(c.tarifa())});
        for (Comprovante.Linha l : c.detalhes()) linhas.add(new String[] {l.rotulo(), l.valor()});
        linhas.add(new String[] {"Autenticação", c.autenticacao()});
        return linhas;
    }

    // ------------------------------------------------------------------ PDF

    private static byte[] gerarPdf(Comprovante c) throws IOException {
        StringBuilder conteudo = new StringBuilder();
        // faixa roxa no topo
        conteudo.append("0.306 0.078 0.549 rg 0 742 595 100 re f\n");
        texto(conteudo, "F2", 26, 1, 1, 1, 50, 790, "JY Bank");
        texto(conteudo, "F1", 12, 0.592, 0.875, 0.988, 50, 765, "Comprovante de operação");
        texto(conteudo, "F2", 18, 0.172, 0.027, 0.208, 50, 705, c.titulo());
        conteudo.append("0.52 0.54 0.89 RG 1.5 w 50 693 m 545 693 l S\n");

        float y = 665;
        for (String[] l : linhas(c)) {
            texto(conteudo, "F2", 10, 0.38, 0.24, 0.76, 50, y, l[0].toUpperCase());
            List<String> partes = quebrar(l[1], 62);
            for (String parte : partes) {
                texto(conteudo, "F1", 12, 0.1, 0.1, 0.12, 190, y, parte);
                y -= 17;
            }
            y -= 9;
        }
        conteudo.append("0.52 0.54 0.89 RG 0.8 w 50 ").append(y + 6).append(" m 545 ").append(y + 6).append(" l S\n");
        texto(conteudo, "F1", 9, 0.4, 0.4, 0.4, 50, y - 12, "Documento gerado pelo JY Bank (sistema de demonstração). Confira a autenticação para validar os dados.");

        byte[] fluxo = conteudo.toString().getBytes(WIN_ANSI);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        out.write("%PDF-1.4\n%".getBytes(StandardCharsets.ISO_8859_1));
        out.write(new byte[] {(byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});
        String[] objetos = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"
        };
        for (int i = 0; i < objetos.length; i++) {
            offsets.add(out.size());
            out.write(((i + 1) + " 0 obj\n" + objetos[i] + "\nendobj\n").getBytes(StandardCharsets.ISO_8859_1));
        }
        offsets.add(out.size());
        out.write(("6 0 obj\n<< /Length " + fluxo.length + " >>\nstream\n").getBytes(StandardCharsets.ISO_8859_1));
        out.write(fluxo);
        out.write("\nendstream\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        int xref = out.size();
        StringBuilder x = new StringBuilder("xref\n0 7\n0000000000 65535 f \n");
        for (int o : offsets) x.append(String.format("%010d 00000 n \n", o));
        x.append("trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        out.write(x.toString().getBytes(StandardCharsets.ISO_8859_1));
        return out.toByteArray();
    }

    private static void texto(StringBuilder sb, String fonte, int tamanho, double r, double g, double b, float x, float y, String texto) {
        sb.append(String.format(java.util.Locale.ROOT, "%.3f %.3f %.3f rg BT /%s %d Tf %.1f %.1f Td (", r, g, b, fonte, tamanho, x, y));
        // o fluxo é convertido para windows-1252 depois; aqui só escapamos ( ) \ e o resto passa como caractere
        for (char ch : texto.toCharArray()) {
            if (ch == '(' || ch == ')' || ch == '\\') sb.append('\\');
            sb.append(ch);
        }
        sb.append(") Tj ET\n");
    }

    private static List<String> quebrar(String texto, int max) {
        List<String> linhas = new ArrayList<>();
        String resto = texto == null ? "" : texto;
        while (resto.length() > max) {
            int corte = resto.lastIndexOf(' ', max);
            if (corte <= 0) corte = max;
            linhas.add(resto.substring(0, corte).trim());
            resto = resto.substring(corte).trim();
        }
        linhas.add(resto);
        return linhas;
    }
}
