import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.io.PrintWriter;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

/** Roda todos os testes JUnit 5 sem Maven. Usado por scripts/testar.ps1. */
public class RodarTestes {
    public static void main(String[] args) {
        // sem argumento roda tudo; com argumento (ex.: "servico") roda só aquele pacote
        LauncherDiscoveryRequest pedido = request().selectors(selectPackage(args.length > 0 ? args[0] : "")).build();
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener ouvinte = new SummaryGeneratingListener();
        launcher.execute(pedido, ouvinte);
        TestExecutionSummary resumo = ouvinte.getSummary();
        PrintWriter saida = new PrintWriter(System.out);
        resumo.printFailuresTo(saida, 20);
        resumo.printTo(saida);
        saida.flush();
        System.exit(resumo.getTotalFailureCount() == 0 && resumo.getTestsFoundCount() > 0 ? 0 : 1);
    }
}
