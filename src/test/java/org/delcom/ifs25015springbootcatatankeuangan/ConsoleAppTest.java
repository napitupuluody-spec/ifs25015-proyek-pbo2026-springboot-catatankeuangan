package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.framework.console.ConsoleApp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleAppTest {

    private String runMain(String input, String... args) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            ConsoleApp.main(args);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void mainUsesTheDataFileGivenAsArgument(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("arg.tsv");

        String output = runMain("1\nGaji\n1000\nx\n", file.toString());

        assertTrue(output.contains("Berhasil menambah transaksi: 1 | Gaji | Rp 1000 | Pemasukan"));
        assertEquals(1, Files.readAllLines(file).size());
    }

    @Test
    void mainFallsBackToTheSystemProperty(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("prop.tsv");
        String previous = System.getProperty("keuangan.data");
        System.setProperty("keuangan.data", file.toString());
        try {
            String output = runMain("1\nHasil\n500\nx\n");

            assertTrue(output.contains("Berhasil menambah transaksi: 1 | Hasil | Rp 500 | Pemasukan"));
            assertTrue(Files.exists(file));
        } finally {
            if (previous == null) {
                System.clearProperty("keuangan.data");
            } else {
                System.setProperty("keuangan.data", previous);
            }
        }
        assertEquals("data/transaksi.tsv", ConsoleApp.DEFAULT_DATA_FILE);
        assertNull(System.getProperty("keuangan.data.unset"));
    }
}
