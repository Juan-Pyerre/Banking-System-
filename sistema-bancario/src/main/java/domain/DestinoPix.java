package domain;

/**
 * Resultado da consulta de uma chave: para quem o Pix iria.
 * @param nomeMascarado primeiro nome + inicial do sobrenome + " ••••" (ex.: "Maria S. ••••")
 * @param tipoConta     "Conta corrente" ou "Conta poupança"
 */
public record DestinoPix(ChavePix chave, int contaId, String nomeMascarado, String tipoConta) { }
