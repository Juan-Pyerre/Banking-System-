package domain;

/** Tipos de chave Pix aceitos (Q4). */
public enum TipoChavePix {
    CPF("CPF"), EMAIL("E-mail"), CELULAR("Celular"), ALEATORIA("Chave aleatória");

    private final String rotulo;
    TipoChavePix(String rotulo) { this.rotulo = rotulo; }

    public String rotulo() { return rotulo; }
}
