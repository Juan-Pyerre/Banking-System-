package gui.ds;

import java.math.BigDecimal;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.AbstractDocument;
import util.Dinheiro;

/** Campo de dinheiro: digitação em centavos, da direita para a esquerda ("R$ 1.234,56"). */
public class CampoValor extends CampoTexto {
    private static final int MAX_DIGITOS = 12;
    private boolean ajustando;

    public CampoValor() {
        super("R$ 0,00", Icones.Nome.CARTEIRA);
        campo().setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        ((AbstractDocument) campo().getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                aplicar(fb, off, 0, s);
            }
            @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                aplicar(fb, off, len, s == null ? "" : s);
            }
            @Override public void remove(FilterBypass fb, int off, int len) throws BadLocationException {
                aplicar(fb, off, len, "");
            }
        });
    }

    private void aplicar(DocumentFilter.FilterBypass fb, int off, int len, String novo) throws BadLocationException {
        if (ajustando) { fb.replace(off, len, novo, null); return; }
        String atual = fb.getDocument().getText(0, fb.getDocument().getLength());
        String resultado = atual.substring(0, off) + novo + atual.substring(off + len);
        // remover um separador (ex.: backspace sobre ".") apaga o último dígito
        String digitos = resultado.replaceAll("\\D", "");
        if (novo.isEmpty() && digitos.equals(atual.replaceAll("\\D", "")) && !digitos.isEmpty()) {
            digitos = digitos.substring(0, digitos.length() - 1);
        }
        digitos = digitos.replaceFirst("^0+(?=\\d)", "");
        if (digitos.length() > MAX_DIGITOS) digitos = digitos.substring(0, MAX_DIGITOS);
        ajustando = true;
        try {
            fb.replace(0, fb.getDocument().getLength(), digitos.isEmpty() ? "" : formatar(new BigDecimal(digitos).movePointLeft(2)), null);
        } finally {
            ajustando = false;
        }
    }

    private static String formatar(BigDecimal v) { return Dinheiro.formatar(v); }

    /** Valor digitado, ou null se vazio. */
    public BigDecimal valor() {
        String d = texto().replaceAll("\\D", "");
        return d.isEmpty() ? null : new BigDecimal(d).movePointLeft(2);
    }

    public void valor(BigDecimal v) { texto(v == null ? "" : formatar(v.setScale(2, java.math.RoundingMode.HALF_UP))); }
}
