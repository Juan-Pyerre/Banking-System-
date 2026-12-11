package domain;

import java.time.LocalDateTime;

/**
 * Chave Pix cadastrada numa conta.
 * @param valor valor normalizado: CPF só com dígitos, celular como +55DDDNNNNNNNNN, e-mail em minúsculas, aleatória em UUID
 */
public record ChavePix(int id, int contaId, TipoChavePix tipo, String valor, LocalDateTime criadaEm) {
    /** CPF 123.456.789-09, celular (11) 98765-4321; e-mail e aleatória como estão. */
    public String valorFormatado() {
        return formatar(tipo, valor);
    }

    public static String formatar(TipoChavePix tipo, String valor) {
        if (tipo == TipoChavePix.CPF && valor.length() == 11) {
            return valor.substring(0, 3) + "." + valor.substring(3, 6) + "." + valor.substring(6, 9) + "-" + valor.substring(9);
        }
        if (tipo == TipoChavePix.CELULAR && valor.length() == 14 && valor.startsWith("+55")) {
            return "(" + valor.substring(3, 5) + ") " + valor.substring(5, 10) + "-" + valor.substring(10);
        }
        return valor;
    }
}
