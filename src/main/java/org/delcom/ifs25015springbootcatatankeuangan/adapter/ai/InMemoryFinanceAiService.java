package org.delcom.ifs25015springbootcatatankeuangan.adapter.ai;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.DomainException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IFinanceAiService;

import java.util.List;
import java.util.Locale;

/**
 * Deterministic in-memory AI stub used for offline unit tests.
 */
public class InMemoryFinanceAiService implements IFinanceAiService {

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        String trimmed = prompt == null ? "" : prompt.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException("Prompt AI tidak boleh kosong.");
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.contains("gaji")) {
            return List.of(
                    new AiGeneratedTransaction("Gaji Bulanan", 5_000_000L, TransactionType.INCOME),
                    new AiGeneratedTransaction("Belanja Kebutuhan Harian", 250_000L, TransactionType.EXPENSE)
            );
        }
        return List.of(
                new AiGeneratedTransaction("Catatan: " + trimmed, 100_000L, TransactionType.EXPENSE)
        );
    }
}
