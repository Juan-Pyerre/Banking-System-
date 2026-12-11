package domain;

/** Pix enviado: a transação da origem, o destino confirmado e a mensagem de sucesso pronta para a tela. */
public record ResultadoPix(Transacao enviada, DestinoPix destino, String mensagem) { }
