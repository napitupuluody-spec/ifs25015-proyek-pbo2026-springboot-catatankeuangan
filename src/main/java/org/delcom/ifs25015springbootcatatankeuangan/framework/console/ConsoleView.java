package org.delcom.ifs25015springbootcatatankeuangan.framework.console;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.SortOption;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.DomainException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Text-menu (console) front end for Catatan Keuangan.
 *
 * <p>It only talks to {@link FinanceUseCase} and {@link FinancePresenter}; it holds no business rules.
 * Every prompt is written without a trailing newline and the answer is read from {@code in}, so the
 * transcript produced for a piped input is exactly the sequence of prints (inputs are not echoed).</p>
 */
public class ConsoleView {

    /** The console UI is single-user; every record belongs to this fixed local user. */
    static final int LOCAL_USER_ID = 1;

    private static final String CANCEL = "x";
    private static final String EMPTY_LIST = "- Belum ada transaksi!\n";
    private static final String NOT_FOUND = "- Transaksi tidak ditemukan!\n";
    private static final String INVALID_CHOICE = "[!] Pilihan tidak dimengerti.\n";
    private static final String MENU = """
            Menu:
            1. Tambah Pemasukan
            2. Tambah Pengeluaran
            3. Cari
            4. Urutkan
            5. Lihat Saldo
            6. Hapus
            7. Reset Data
            x. Keluar
            """;
    private static final String SORT_MENU = """
            1. Jumlah (Terkecil)
            2. Jumlah (Terbesar)
            3. Pemasukan Dulu
            4. Pengeluaran Dulu
            x. Batal
            """;

    private final FinanceUseCase financeUseCase;
    private final FinancePresenter presenter;
    private final BufferedReader in;
    private final PrintStream out;

    public ConsoleView(FinanceUseCase financeUseCase, FinancePresenter presenter, BufferedReader in, PrintStream out) {
        this.financeUseCase = financeUseCase;
        this.presenter = presenter;
        this.in = in;
        this.out = out;
    }

    /**
     * Runs the menu loop until the user chooses {@code x} (or the input ends).
     */
    public void run() {
        boolean running = true;
        boolean firstScreen = true;
        while (running) {
            if (!firstScreen) {
                print("\n");
            }
            firstScreen = false;
            try {
                showDashboard();
                print("Pilih : ");
                running = handleChoice(readLine());
            } catch (ValidationException ex) {
                print("[!] Error: " + ex.getMessage() + "\n");
            }
        }
        out.flush();
    }

    private boolean handleChoice(String choice) throws ValidationException {
        switch (choice) {
            case "1" -> addTransaction(TransactionType.INCOME);
            case "2" -> addTransaction(TransactionType.EXPENSE);
            case "3" -> searchTransactions();
            case "4" -> sortTransactions();
            case "5" -> showBalance();
            case "6" -> deleteTransaction();
            case "7" -> resetData();
            case "x", "X" -> {
                return false;
            }
            default -> print(INVALID_CHOICE);
        }
        return true;
    }

    private void showDashboard() throws ValidationException {
        print("Daftar Transaksi:\n");
        printTransactions(
                financeUseCase.listTransactions(LOCAL_USER_ID, null, TransactionTypeFilter.ALL, SortOption.ID_ASC),
                EMPTY_LIST
        );
        print(presenter.formatPlainBalance(financeUseCase.getBalance(LOCAL_USER_ID)) + "\n");
        print(MENU);
    }

    private void addTransaction(TransactionType type) throws ValidationException {
        print("[Tambah " + type.label() + "]\n");
        String description = ask("Keterangan (x Jika Batal) : ");
        if (isCancel(description)) {
            return;
        }
        long amount;
        try {
            amount = FinanceUseCase.parseAmountText(ask("Jumlah : "));
        } catch (ValidationException ex) {
            print("[!] Error: Jumlah tidak valid!\n");
            return;
        }
        Transaction saved = financeUseCase.addTransaction(LOCAL_USER_ID, description, amount, type, null);
        print("Berhasil menambah transaksi: " + presenter.formatPlainLine(saved) + "\n");
    }

    private void searchTransactions() throws ValidationException {
        print("[Cari Transaksi]\n");
        String keyword = ask("Kata Kunci (x Jika Batal) : ");
        if (isCancel(keyword)) {
            return;
        }
        print("Hasil Pencarian: \"" + keyword + "\"\n");
        printTransactions(
                financeUseCase.listTransactions(LOCAL_USER_ID, keyword, TransactionTypeFilter.ALL, SortOption.ID_ASC),
                NOT_FOUND
        );
    }

    private void sortTransactions() throws ValidationException {
        print("[Urutkan Transaksi]\n");
        print(SORT_MENU);
        String choice = ask("Pilih : ");
        SortOption option = switch (choice) {
            case "1" -> SortOption.AMOUNT_ASC;
            case "2" -> SortOption.AMOUNT_DESC;
            case "3" -> SortOption.INCOME_FIRST;
            case "4" -> SortOption.EXPENSE_FIRST;
            default -> null;
        };
        if (option == null) {
            if (!isCancel(choice)) {
                print(INVALID_CHOICE);
            }
            return;
        }
        print("Daftar Transaksi (Terurut):\n");
        printTransactions(
                financeUseCase.listTransactions(LOCAL_USER_ID, null, TransactionTypeFilter.ALL, option),
                EMPTY_LIST
        );
    }

    private void showBalance() throws ValidationException {
        print("Saldo saat ini: " + presenter.formatPlainCurrency(financeUseCase.getBalance(LOCAL_USER_ID)) + "\n");
    }

    private void deleteTransaction() {
        print("[Hapus Transaksi]\n");
        String idText = ask("ID Transaksi (x Jika Batal) : ");
        if (isCancel(idText)) {
            return;
        }
        int id;
        try {
            id = Integer.parseInt(idText);
        } catch (NumberFormatException ex) {
            print("[!] ID tidak valid!\n");
            return;
        }
        try {
            financeUseCase.deleteTransaction(LOCAL_USER_ID, id);
            print("Berhasil menghapus transaksi.\n");
        } catch (DomainException ex) {
            print("[!] Gagal menghapus transaksi dengan ID: " + id + ".\n");
        }
    }

    private void resetData() throws ValidationException {
        print("[Reset Data]\n");
        String answer = ask("Apakah Anda yakin ingin menghapus semua data? (y/n) : ");
        if (answer.equalsIgnoreCase("y")) {
            financeUseCase.resetTransactions(LOCAL_USER_ID);
            print("Berhasil menghapus semua data transaksi.\n");
        }
    }

    private void printTransactions(List<Transaction> transactions, String emptyMessage) {
        if (transactions.isEmpty()) {
            print(emptyMessage);
            return;
        }
        transactions.forEach(tx -> print(presenter.formatPlainLine(tx) + "\n"));
    }

    private String ask(String prompt) {
        print(prompt);
        return readLine();
    }

    /**
     * Reads one trimmed line. End of input behaves like the user typing {@code x}, which cancels the
     * current prompt and finally leaves the menu loop.
     */
    private String readLine() {
        try {
            String line = in.readLine();
            return line == null ? CANCEL : line.trim();
        } catch (IOException ex) {
            throw new UncheckedIOException("Gagal membaca input konsol.", ex);
        }
    }

    private static boolean isCancel(String value) {
        return CANCEL.equalsIgnoreCase(value);
    }

    private void print(String text) {
        out.print(text);
        out.flush();
    }
}
