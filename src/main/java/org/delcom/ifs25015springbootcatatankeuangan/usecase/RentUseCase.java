package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.UnpaidRent;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Use cases for monthly rent: recording payments (which create income transactions) and finding unpaid tenants.
 */
public class RentUseCase {

    private final IRentPaymentRepository rentPaymentRepository;
    private final ITenantRepository tenantRepository;
    private final IRoomRepository roomRepository;
    private final FinanceUseCase financeUseCase;

    public RentUseCase(
            IRentPaymentRepository rentPaymentRepository,
            ITenantRepository tenantRepository,
            IRoomRepository roomRepository,
            FinanceUseCase financeUseCase
    ) {
        this.rentPaymentRepository = Objects.requireNonNull(
                rentPaymentRepository,
                "rentPaymentRepository tidak boleh null"
        );
        this.tenantRepository = Objects.requireNonNull(tenantRepository, "tenantRepository tidak boleh null");
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository tidak boleh null");
        this.financeUseCase = Objects.requireNonNull(financeUseCase, "financeUseCase tidak boleh null");
    }

    /**
     * Records a rent payment made now.
     *
     * @param userId   owner user ID
     * @param tenantId paying tenant
     * @param period   any date inside the paid month
     * @param amount   amount paid
     * @return the stored payment
     * @throws ValidationException     if validation fails or the month was already paid
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public RentPayment recordPayment(int userId, int tenantId, LocalDate period, long amount)
            throws ValidationException, EntityNotFoundException {
        return recordPayment(userId, tenantId, period, amount, LocalDateTime.now());
    }

    /**
     * Records a rent payment made at {@code paidAt} and creates the matching income transaction.
     *
     * @param userId   owner user ID
     * @param tenantId paying tenant
     * @param period   any date inside the paid month
     * @param amount   amount paid
     * @param paidAt   payment time
     * @return the stored payment
     * @throws ValidationException     if validation fails or the month was already paid
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public RentPayment recordPayment(int userId, int tenantId, LocalDate period, long amount, LocalDateTime paidAt)
            throws ValidationException, EntityNotFoundException {
        Tenant tenant = requireOwnedTenant(userId, tenantId);
        if (period == null) {
            throw new ValidationException("Periode sewa wajib diisi.");
        }
        LocalDate month = period.withDayOfMonth(1);
        if (month.isBefore(tenant.getMoveInDate().withDayOfMonth(1))) {
            throw new ValidationException("Periode sewa sebelum tanggal masuk penghuni.");
        }
        if (!tenant.isActive() && month.isAfter(tenant.getMoveOutDate().withDayOfMonth(1))) {
            throw new ValidationException("Periode sewa setelah penghuni keluar.");
        }
        boolean alreadyPaid = rentPaymentRepository.findByUserId(userId).stream()
                .anyMatch(payment -> payment.tenantId() == tenantId && payment.period().equals(month));
        String label = periodLabel(month);
        if (alreadyPaid) {
            throw new ValidationException("Sewa periode " + label + " sudah dibayar.");
        }
        String roomName = roomRepository.findById(tenant.getRoomId()).map(Room::getName).orElse("-");
        Transaction transaction = financeUseCase.addTransactionOn(
                userId,
                "Sewa " + roomName + " - " + tenant.getFullName() + " (" + label + ")",
                amount,
                TransactionType.INCOME,
                null,
                paidAt
        );
        return rentPaymentRepository.create(userId, tenantId, month, amount, paidAt, transaction.getId());
    }

    /**
     * Lists the user's rent payments, newest first.
     *
     * @param userId owner user ID
     * @return payments
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<RentPayment> listPayments(int userId) throws ValidationException {
        validateUserId(userId);
        return rentPaymentRepository.findByUserId(userId).stream()
                .sorted(Comparator.comparing(RentPayment::paidAt).thenComparingInt(RentPayment::id).reversed())
                .toList();
    }

    /**
     * Finds active tenants who have not paid the rent of {@code today}'s month.
     *
     * @param userId owner user ID
     * @param today  reference date
     * @return unpaid tenants ordered by name
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<UnpaidRent> unpaidTenants(int userId, LocalDate today) throws ValidationException {
        validateUserId(userId);
        LocalDate month = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        Set<Integer> paid = new HashSet<>();
        for (RentPayment payment : rentPaymentRepository.findByUserId(userId)) {
            if (payment.period().equals(month)) {
                paid.add(payment.tenantId());
            }
        }
        List<UnpaidRent> unpaid = new ArrayList<>();
        for (Tenant tenant : tenantRepository.findByUserId(userId)) {
            if (tenant.isActive() && !tenant.getMoveInDate().isAfter(monthEnd) && !paid.contains(tenant.getId())) {
                Room room = roomRepository.findById(tenant.getRoomId()).orElse(null);
                unpaid.add(new UnpaidRent(
                        tenant,
                        room == null ? "-" : room.getName(),
                        room == null ? 0L : room.getMonthlyRate()
                ));
            }
        }
        unpaid.sort(Comparator.comparing((UnpaidRent item) -> item.tenant().getFullName().toLowerCase()));
        return unpaid;
    }

    /**
     * Suggested payment amount for a tenant: the monthly rate of the tenant's room.
     *
     * @param userId   owner user ID
     * @param tenantId tenant ID
     * @return the room's monthly rate, or 0 when the room is gone
     * @throws ValidationException     if IDs are invalid
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public long suggestedAmount(int userId, int tenantId) throws ValidationException, EntityNotFoundException {
        Tenant tenant = requireOwnedTenant(userId, tenantId);
        return roomRepository.findById(tenant.getRoomId()).map(Room::getMonthlyRate).orElse(0L);
    }

    private Tenant requireOwnedTenant(int userId, int tenantId) throws ValidationException, EntityNotFoundException {
        validateUserId(userId);
        if (tenantId <= 0) {
            throw new ValidationException("ID penghuni tidak valid.");
        }
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Penghuni tidak ditemukan."));
        if (tenant.getUserId() != userId) {
            throw new ValidationException("Anda tidak memiliki akses ke penghuni ini.");
        }
        return tenant;
    }

    private static String periodLabel(LocalDate month) {
        return String.format("%02d/%d", month.getMonthValue(), month.getYear());
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
    }
}
