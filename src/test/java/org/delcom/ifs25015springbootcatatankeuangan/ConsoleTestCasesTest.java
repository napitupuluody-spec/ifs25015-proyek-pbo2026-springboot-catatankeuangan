package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.framework.console.ConsoleApp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Replays the 20 official test cases (TC-01 .. TC-20) against the console edition.
 *
 * <p>The cases are cumulative: every case starts with the data left behind by the previous one, exactly
 * like running the program 20 times in a row against the same data file. TC-01 starts from an empty store.</p>
 */
class ConsoleTestCasesTest {

    private static final int TOTAL_CASES = 20;

    @Test
    void replaysAllTestCasesInSequenceAgainstOnePersistentDataFile(@TempDir Path tempDir) throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("transaksi.tsv");

        for (int i = 1; i <= TOTAL_CASES; i++) {
            String name = String.format("TC-%02d", i);
            String input = resource("/testcases/" + name + ".in");
            String expected = resource("/testcases/" + name + ".out");

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            ConsoleApp.run(
                    new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                    new PrintStream(buffer, true, StandardCharsets.UTF_8),
                    dataFile
            );
            String actual = buffer.toString(StandardCharsets.UTF_8);

            assertEquals(expected.stripTrailing(), actual.stripTrailing(), name + " output tidak sesuai");
        }
    }

    private static String resource(String path) throws IOException {
        try (InputStream stream = ConsoleTestCasesTest.class.getResourceAsStream(path)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
