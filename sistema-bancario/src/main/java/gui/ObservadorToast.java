package gui;

import gui.ds.Avisos;
import javax.swing.SwingUtilities;
import notificacao.Notificacao;
import notificacao.ObservadorDeNotificacao;

/** Padrão Observer: transforma cada notificação do sistema em um aviso visual no canto da tela. */
public class ObservadorToast implements ObservadorDeNotificacao {
    @Override
    public void aoNotificar(Notificacao n) {
        Avisos.Tipo tipo = switch (n.tipo()) {
            case FRAUDE_SUSPEITA, CONTA_BLOQUEADA, DUPLICIDADE -> Avisos.Tipo.ERRO;
            case VALOR_ALTO, SALDO_BAIXO, LIMITE_GASTO -> Avisos.Tipo.AVISO;
            case META_ATINGIDA, TRANSFERENCIA_AGENDADA -> Avisos.Tipo.SUCESSO;
            default -> Avisos.Tipo.INFO;
        };
        String titulo = n.tipo().rotulo() + (n.contaId() == null ? "" : "  ·  conta " + n.contaId());
        SwingUtilities.invokeLater(() -> Toast.mostrar(titulo, n.mensagem(), tipo));
    }
}
