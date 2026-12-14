package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DashboardSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.MonthlyFigure;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Computes the dashboard figures and the yearly report for the boarding house.
 */
public class DashboardUseCase {

    private static final int MONTHS = 12;

    private final ITransactionRepository transactionRepository;
    private final IRoomRepository roomRepository;
    private final ITenantRepository tenantRepository;
    private final RentUseCase rentUseCase;

    public DashboardUseCase(
            ITransactionRepository transactionRepository,
            IRoomRepository roomRepository,
            ITenantRepository tenantRepository,
            RentUseCase rentUseCase
    ) {
        this.transactionRepository = Objects.requireNonNull(
                transactionRepository,
                "transactionRepository tidak boleh null"
        );
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository tidak boleh null");
        this.tenantRepository = Objects.requireNonNull(tenantRepository, "tenantRepository tidak boleh null");
        this.rentUseCase = Objects.requireNonNull(rentUseCase, "rentUseCase tidak boleh null");
    }

    /**
     * Builds the dashboard summary for the month and year of {@code today}.
     *
     * @param userId owner user ID
     * @param today  reference date
     * @return dashboard figures
     * @throws ValidationException if {@code userId <= 0}
     */
    public DashboardSummary summarize(int userId, LocalDate today) throws ValidationException {
        validateUserId(userId);
        int year = today.getYear();
        List<Room> rooms = roomRepository.findByUserId(userId);
        List<Tenant> tenants = tenantRepository.findByUserId(userId);
        List<Transaction> transactions = transactionRepository.findByUserId(userId);

        Set<Integer> occupiedRoomIds = new HashSet<>();
        int activeTenants = 0;
        int moveIns = 0;
        int moveOuts = 0;
        for (Tenant tenant : tenants) {
            if (tenant.isActive()) {
                activeTenants++;
                occupiedRoomIds.add(tenant.getRoomId());
            }
            if (tenant.getMoveInDate().getYear() == year) {
                moveIns++;
            }
            if (!tenant.isActive() && tenant.getMoveOutDate().getYear() == year) {
                moveOuts++;
            }
        }
        int occupied = (int) rooms.stream().filter(room -> occupiedRoomIds.contains(room.getId())).count();

        List<MonthlyFigure> months = figures(transactions, year);
        MonthlyFigure current = months.get(today.getMonthValue() - 1);
        long incomeYear = months.stream().mapToLong(MonthlyFigure::income).sum();
        long expenseYear = months.stream().mapToLong(MonthlyFigure::expense).sum();
        List<MonthlyFigure> previous = figures(transactions, year - 1);
        long incomePrev = previous.stream().mapToLong(MonthlyFigure::income).sum();
        long expensePrev = previous.stream().mapToLong(MonthlyFigure::expense).sum();

        return new DashboardSummary(
                YearMonth.from(today),
                rooms.size(),
                occupied,
                rooms.size() - occupied,
                activeTenants,
                current.income(),
                current.expense(),
                months,
                moveIns,
                moveOuts,
                incomeYear,
                expenseYear,
                changePercent(incomeYear, incomePrev),
                changePercent(expenseYear, expensePrev),
                rentUseCase.unpaidTenants(userId, today)
        );
    }

    /**
     * Monthly income and expense for a calendar year (always 12 entries).
     *
     * @param userId owner user ID
     * @param year   calendar year
     * @return figures for January to December
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<MonthlyFigure> yearReport(int userId, int year) throws ValidationException {
        validateUserId(userId);
        return figures(transactionRepository.findByUserId(userId), year);
    }

    /**
     * Years that have transactions plus the current year, newest first.
     *
     * @param userId owner user ID
     * @param today  reference date
     * @return years for the report filter
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<Integer> availableYears(int userId, LocalDate today) throws ValidationException {
        validateUserId(userId);
        TreeSet<Integer> years = new TreeSet<>();
        years.add(today.getYear());
        for (Transaction tx : transactionRepository.findByUserId(userId)) {
            years.add(tx.getCreatedAt().getYear());
        }
        return new ArrayList<>(years.descendingSet());
    }

    /**
     * Percent change from {@code previous} to {@code current}.
     *
     * @param current  current value
     * @param previous previous value
     * @return percent change, or {@code null} when {@code previous} is not positive
     */
    static Double changePercent(long current, long previous) {
        if (previous <= 0) {
            return null;
        }
        return (current - previous) * 100.0 / previous;
    }

    private static List<MonthlyFigure> figures(List<Transaction> transactions, int year) {
        long[] income = new long[MONTHS];
        long[] expense = new long[MONTHS];
        for (Transaction tx : transactions) {
            if (tx.getCreatedAt().getYear() != year) {
                continue;
            }
            int index = tx.getCreatedAt().getMonthValue() - 1;
            if (tx.getType() == TransactionType.INCOME) {
                income[index] += tx.getAmount();
            } else {
                expense[index] += tx.getAmount();
            }
        }
        List<MonthlyFigure> figures = new ArrayList<>(MONTHS);
        for (int i = 0; i < MONTHS; i++) {
            figures.add(new MonthlyFigure(i + 1, income[i], expense[i]));
        }
        return figures;
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
    }
}
