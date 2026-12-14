package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fills a brand-new account with example boarding-house data (rooms, tenants, six months of rent and expenses,
 * debts) so the dashboard and chart are not empty on the first run.
 *
 * <p>It only seeds when it is enabled and the account has no transactions, debts or rooms yet,
 * so restarting the application never duplicates the data.</p>
 */
public class SampleDataSeeder {

    private static final int MONTHS_OF_HISTORY = 6;

    private final FinanceUseCase financeUseCase;
    private final DebtUseCase debtUseCase;
    private final RoomUseCase roomUseCase;
    private final TenantUseCase tenantUseCase;
    private final RentUseCase rentUseCase;
    private final boolean enabled;

    public SampleDataSeeder(
            FinanceUseCase financeUseCase,
            DebtUseCase debtUseCase,
            RoomUseCase roomUseCase,
            TenantUseCase tenantUseCase,
            RentUseCase rentUseCase,
            boolean enabled
    ) {
        this.financeUseCase = Objects.requireNonNull(financeUseCase, "financeUseCase tidak boleh null");
        this.debtUseCase = Objects.requireNonNull(debtUseCase, "debtUseCase tidak boleh null");
        this.roomUseCase = Objects.requireNonNull(roomUseCase, "roomUseCase tidak boleh null");
        this.tenantUseCase = Objects.requireNonNull(tenantUseCase, "tenantUseCase tidak boleh null");
        this.rentUseCase = Objects.requireNonNull(rentUseCase, "rentUseCase tidak boleh null");
        this.enabled = enabled;
    }

    /**
     * Seeds example data for {@code userId} when appropriate.
     *
     * @param userId owner user ID
     * @param today  reference date; history is generated for the six months up to this date
     * @return {@code true} if data was created, {@code false} if seeding was skipped
     * @throws ValidationException     if {@code userId <= 0} or generated data is rejected
     * @throws EntityNotFoundException never in practice; declared by the use cases that are called
     */
    public boolean seed(int userId, LocalDate today) throws ValidationException, EntityNotFoundException {
        if (!enabled
                || financeUseCase.countTransactions(userId) > 0
                || !debtUseCase.listDebts(userId).isEmpty()
                || !roomUseCase.listRooms(userId).isEmpty()) {
            return false;
        }

        Room a1 = roomUseCase.addRoom(userId, "A1", 900_000L, "Lantai 1, kamar mandi dalam");
        Room a2 = roomUseCase.addRoom(userId, "A2", 900_000L, "Lantai 1, kamar mandi dalam");
        Room a3 = roomUseCase.addRoom(userId, "A3", 950_000L, "Lantai 1, dekat dapur");
        Room b1 = roomUseCase.addRoom(userId, "B1", 1_000_000L, "Lantai 2, balkon");
        Room b2 = roomUseCase.addRoom(userId, "B2", 1_000_000L, "Lantai 2, balkon");
        roomUseCase.addRoom(userId, "B3", 1_100_000L, "Lantai 2, AC");
        roomUseCase.addRoom(userId, "B4", 1_200_000L, "Lantai 2, AC dan kamar mandi dalam");

        List<Tenant> tenants = new ArrayList<>();
        tenants.add(tenantUseCase.moveIn(userId, "Siti Rahmawati", "081234567801", a1.getId(), today.minusMonths(8)));
        tenants.add(tenantUseCase.moveIn(userId, "Dewi Lestari", "081234567802", a2.getId(), today.minusMonths(6)));
        tenants.add(tenantUseCase.moveIn(userId, "Putri Ayu Ningrum", "081234567803", b1.getId(), today.minusMonths(3)));
        tenants.add(tenantUseCase.moveIn(userId, "Nadia Safitri", "081234567804", b2.getId(), today.minusMonths(2)));
        Tenant rina = tenantUseCase.moveIn(userId, "Rina Marlina", "081234567805", a3.getId(), today.minusMonths(7));
        // use the returned tenant: a database-backed repository returns a new object, not the one we created above
        tenants.add(tenantUseCase.moveOut(userId, rina.getId(), today.minusMonths(1)));

        for (int monthsAgo = MONTHS_OF_HISTORY - 1; monthsAgo >= 0; monthsAgo--) {
            LocalDate month = today.minusMonths(monthsAgo).withDayOfMonth(1);
            LocalDate payDay = cap(month.withDayOfMonth(5), today);
            for (Tenant tenant : tenants) {
                boolean started = !month.isBefore(tenant.getMoveInDate().withDayOfMonth(1));
                boolean stillThere = tenant.isActive() || !month.isAfter(tenant.getMoveOutDate().withDayOfMonth(1));
                boolean unpaidThisMonth = monthsAgo == 0 && "Nadia Safitri".equals(tenant.getFullName());
                if (started && stillThere && !unpaidThisMonth) {
                    long rate = rentUseCase.suggestedAmount(userId, tenant.getId());
                    rentUseCase.recordPayment(userId, tenant.getId(), month, rate, payDay.atTime(9, 0));
                }
            }
            addExpense(userId, "Listrik bulan ini", 420_000L + (monthsAgo % 3) * 30_000L, cap(month.withDayOfMonth(12), today));
            addExpense(userId, "Air PDAM", 150_000L, cap(month.withDayOfMonth(13), today));
            addExpense(userId, "Kebersihan dan sampah", 200_000L, cap(month.withDayOfMonth(14), today));
            addExpense(userId, "Internet WiFi", 300_000L, cap(month.withDayOfMonth(15), today));
            if (monthsAgo == 3) {
                addExpense(userId, "Perbaikan keran dan pipa", 275_000L, cap(month.withDayOfMonth(20), today));
            }
            if (monthsAgo == 1) {
                addExpense(userId, "Cat ulang dinding lorong", 600_000L, cap(month.withDayOfMonth(22), today));
            }
        }

        debtUseCase.addDebt(userId, "Nadia Safitri", 200_000L, DebtType.RECEIVABLE, today.minusDays(3), "Kekurangan sewa bulan lalu");
        debtUseCase.addDebt(userId, "Rina Marlina", 150_000L, DebtType.RECEIVABLE, today.plusDays(7), "Ganti kunci kamar yang hilang");
        debtUseCase.addDebt(userId, "Toko Bangunan Jaya", 300_000L, DebtType.PAYABLE, today.plusDays(14), "Bahan cat dan perlengkapan");
        return true;
    }

    private void addExpense(int userId, String description, long amount, LocalDate day) throws ValidationException {
        financeUseCase.addTransactionOn(userId, description, amount, TransactionType.EXPENSE, null, day.atTime(10, 0));
    }

    private static LocalDate cap(LocalDate day, LocalDate today) {
        return day.isAfter(today) ? today : day;
    }
}
