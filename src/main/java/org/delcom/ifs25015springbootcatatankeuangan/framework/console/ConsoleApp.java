package org.delcom.ifs25015springbootcatatankeuangan.framework.console;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.FileTransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Entry point of the console edition (no Spring, no database, no web server).
 *
 * <p>Data file: first CLI argument, otherwise system property {@code keuangan.data}, otherwise
 * {@code data/transaksi.tsv}.</p>
 */
public final class ConsoleApp {

    public static final String DEFAULT_DATA_FILE = "data/transaksi.tsv";

    private ConsoleApp() {
    }

    public static void main(String[] args) {
        String dataFile = args.length > 0 ? args[0] : System.getProperty("keuangan.data", DEFAULT_DATA_FILE);
        run(System.in, System.out, Path.of(dataFile));
    }

    /**
     * Wires repository, use case and view, then runs the menu loop.
     *
     * @param in       input stream with the user's answers
     * @param out      output stream for prompts and results
     * @param dataFile file used to persist transactions
     */
    public static void run(InputStream in, PrintStream out, Path dataFile) {
        FinanceUseCase useCase = new FinanceUseCase(new FileTransactionRepository(dataFile));
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        new ConsoleView(useCase, new FinancePresenter(), reader, out).run();
    }
}
