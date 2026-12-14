package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.framework.console.ConsoleView;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Edge cases of the console menu that the 20 official test cases do not exercise. */
class ConsoleViewTest {

    private FinanceUseCase useCase = new FinanceUseCase(new TransactionRepository());

    private String run(String... lines) {
        String input = lines.length == 0 ? "" : String.join("\n", lines) + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        new ConsoleView(
                useCase,
                new FinancePresenter(),
                new BufferedReader(new StringReader(input)),
                new PrintStream(buffer, true, StandardCharsets.UTF_8)
        ).run();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void endOfInputBehavesLikeExit() {
        String output = run();
        assertTrue(output.startsWith("Daftar Transaksi:\n- Belum ada transaksi!\nSaldo: Rp 0\nMenu:\n"));
        assertTrue(output.endsWith("x. Keluar\nPilih : "));
        assertEquals(1, output.split("Daftar Transaksi:", -1).length - 1);
    }

    @Test
    void uppercaseXExitsAndInvalidChoiceIsReported() {
        String output = run("zzz", "X");
        assertTrue(output.contains("Pilih : [!] Pilihan tidak dimengerti.\n\nDaftar Transaksi:"));
        assertEquals(2, output.split("Daftar Transaksi:", -1).length - 1);
    }

    @Test
    void blankDescriptionIsRejectedByTheUseCaseAndLoopContinues() {
        String output = run("1", "   ", "1000", "x");
        assertTrue(output.contains("Jumlah : [!] Error: Keterangan transaksi wajib diisi.\n\nDaftar Transaksi:\n- Belum"));
    }

    @Test
    void invalidAmountsAreRejectedWithTheFixedMessage() {
        String output = run("2", "Kopi", "0", "1", "Kopi", "x", "x");
        assertEquals(2, output.split("\\[!\\] Error: Jumlah tidak valid!", -1).length - 1);
        assertTrue(output.endsWith("Pilih : "));
    }

    @Test
    void expensesAboveTheBalanceAreRejectedWithTheRemainingBalance() throws Exception {
        useCase.addTransaction(1, "Gaji", 1_000L, TransactionType.INCOME, null);

        String output = run("2", "Laptop", "5000", "x");

        assertTrue(output.contains("Jumlah : [!] Error: Saldo tidak cukup (tersisa Rp 1000).\n\nDaftar Transaksi:"));
        assertEquals(1, useCase.countTransactions(1));
    }

    @Test
    void sortHandlesCancelInvalidChoiceAndEmptyList() {
        String empty = run("4", "3", "4");
        assertTrue(empty.contains("Pilih : Daftar Transaksi (Terurut):\n- Belum ada transaksi!\n\nDaftar"));

        String cancelled = run("4", "X", "x");
        assertFalse(cancelled.contains("Terurut"));
        assertFalse(cancelled.contains("[!]"));

        String invalid = run("4", "9", "x");
        assertTrue(invalid.contains("x. Batal\nPilih : [!] Pilihan tidak dimengerti.\n\nDaftar"));
    }

    @Test
    void sortsByAmountAndByTypeWithIdAsTieBreaker() throws Exception {
        useCase.addTransaction(1, "Gaji", 500L, TransactionType.INCOME, null);
        useCase.addTransaction(1, "Makan", 500L, TransactionType.EXPENSE, null);
        useCase.addTransaction(1, "Bonus", 900L, TransactionType.INCOME, null);

        String smallest = run("4", "1", "x");
        assertTrue(smallest.contains("(Terurut):\n1 | Gaji | Rp 500 | Pemasukan\n2 | Makan | Rp 500 | Pengeluaran\n3 | Bonus"));
        String biggest = run("4", "2", "x");
        assertTrue(biggest.contains("(Terurut):\n3 | Bonus | Rp 900 | Pemasukan\n1 | Gaji"));
        String incomeFirst = run("4", "3", "x");
        assertTrue(incomeFirst.contains("(Terurut):\n1 | Gaji | Rp 500 | Pemasukan\n3 | Bonus | Rp 900 | Pemasukan\n2 | Makan"));
        String expenseFirst = run("4", "4", "x");
        assertTrue(expenseFirst.contains("(Terurut):\n2 | Makan | Rp 500 | Pengeluaran\n1 | Gaji"));
    }

    @Test
    void searchIsCaseInsensitiveAndCancellable() throws Exception {
        useCase.addTransaction(1, "Gaji", 100_000L, TransactionType.INCOME, null);
        useCase.addTransaction(1, "Beli Kopi", 20_000L, TransactionType.EXPENSE, null);

        String found = run("3", "  KOPI ", "x");
        assertTrue(found.contains("Hasil Pencarian: \"KOPI\"\n2 | Beli Kopi | Rp 20000 | Pengeluaran\n"));
        assertTrue(run("3", "teh", "x").contains("Hasil Pencarian: \"teh\"\n- Transaksi tidak ditemukan!\n"));
        assertFalse(run("3", "X", "x").contains("Hasil Pencarian"));
    }

    @Test
    void deleteValidatesIdsAndReportsFailures() throws Exception {
        useCase.addTransaction(1, "Gaji", 100_000L, TransactionType.INCOME, null);
        useCase.addTransaction(1, "Beli Kopi", 20_000L, TransactionType.EXPENSE, null);

        assertTrue(run("6", "abc", "x").contains("[!] ID tidak valid!\n"));
        assertTrue(run("6", "99999999999", "x").contains("[!] ID tidak valid!\n"));
        assertTrue(run("6", "0", "x").contains("[!] Gagal menghapus transaksi dengan ID: 0.\n"));
        assertTrue(run("6", "-3", "x").contains("[!] Gagal menghapus transaksi dengan ID: -3.\n"));
        assertTrue(run("6", "42", "x").contains("[!] Gagal menghapus transaksi dengan ID: 42.\n"));
        assertTrue(run("6", "X", "x").contains("ID Transaksi (x Jika Batal) : \nDaftar"));
        assertEquals(2, useCase.countTransactions(1));
        assertTrue(run("6", "2", "x").contains("Berhasil menghapus transaksi.\n"));
        assertEquals(1, useCase.countTransactions(1));
    }

    @Test
    void resetNeedsConfirmationAndShowsBalanceAfterwards() throws Exception {
        useCase.addTransaction(1, "Gaji", 1_000L, TransactionType.INCOME, null);
        useCase.addTransaction(1, "Makan", 400L, TransactionType.EXPENSE, null);

        String balance = run("5", "x");
        assertTrue(balance.contains("Pilih : Saldo saat ini: Rp 600\n\nDaftar Transaksi:"));

        assertTrue(run("7", "n", "x").contains("(y/n) : \nDaftar Transaksi:\n1 | Gaji"));
        assertEquals(2, useCase.countTransactions(1));

        assertTrue(run("7", "Y", "x").contains("Berhasil menghapus semua data transaksi.\n\nDaftar Transaksi:\n- Belum"));
        assertEquals(0, useCase.countTransactions(1));
    }

    @Test
    void wrapsReaderFailuresInUncheckedIoException() {
        Reader broken = new Reader() {
            @Override
            public int read(char[] buffer, int offset, int length) throws IOException {
                throw new IOException("boom");
            }

            @Override
            public void close() {
                // nothing to release
            }
        };
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ConsoleView view = new ConsoleView(
                useCase, new FinancePresenter(), new BufferedReader(broken), new PrintStream(buffer));

        assertThrows(UncheckedIOException.class, view::run);
    }
}
