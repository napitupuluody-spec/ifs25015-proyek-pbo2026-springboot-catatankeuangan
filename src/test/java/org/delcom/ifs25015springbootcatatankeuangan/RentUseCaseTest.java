package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.UnpaidRent;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RentUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RentUseCaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private final KosFixture kos = new KosFixture();
    private final RentUseCase rent = kos.rent;

    private Tenant tenant(String roomName, String name, LocalDate moveIn) throws Exception {
        Room room = kos.rooms.addRoom(1, roomName, 900_000L, null);
        return kos.tenants.moveIn(1, name, null, room.getId(), moveIn);
    }

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class,
                () -> new RentUseCase(null, kos.tenantRepo, kos.roomRepo, kos.finance));
        assertThrows(NullPointerException.class,
                () -> new RentUseCase(kos.rentRepo, null, kos.roomRepo, kos.finance));
        assertThrows(NullPointerException.class,
                () -> new RentUseCase(kos.rentRepo, kos.tenantRepo, null, kos.finance));
        assertThrows(NullPointerException.class,
                () -> new RentUseCase(kos.rentRepo, kos.tenantRepo, kos.roomRepo, null));
    }

    @Test
    void recordingAPaymentCreatesTheMatchingIncomeTransaction() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 10, 20));
        LocalDateTime paidAt = LocalDateTime.of(2026, 12, 5, 9, 0);

        RentPayment payment = rent.recordPayment(1, siti.getId(), LocalDate.of(2026, 12, 17), 900_000L, paidAt);

        assertEquals(LocalDate.of(2026, 12, 1), payment.period());
        assertEquals(900_000L, payment.amount());
        assertEquals(paidAt, payment.paidAt());
        Transaction tx = kos.txRepo.findById(payment.transactionId()).orElseThrow();
        assertEquals(TransactionType.INCOME, tx.getType());
        assertEquals(900_000L, tx.getAmount());
        assertEquals("Sewa A1 - Siti (12/2026)", tx.getDescription());
        assertEquals(paidAt, tx.getCreatedAt());
        assertEquals(900_000L, kos.finance.getBalance(1));
    }

    @Test
    void paymentWithoutExplicitTimeUsesNow() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 10, 20));

        RentPayment payment = rent.recordPayment(1, siti.getId(), TODAY, 900_000L);

        assertNotNull(payment.paidAt());
        assertTrue(payment.id() > 0);
    }

    @Test
    void paymentRulesAreEnforced() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 10, 20));
        Tenant dewi = tenant("A2", "Dewi", LocalDate.of(2026, 8, 3));
        kos.tenants.moveOut(1, dewi.getId(), LocalDate.of(2026, 10, 25));

        rent.recordPayment(1, siti.getId(), TODAY, 900_000L);

        assertThrows(ValidationException.class, () -> rent.recordPayment(1, siti.getId(), TODAY.plusDays(3), 900_000L));
        assertThrows(ValidationException.class, () -> rent.recordPayment(1, siti.getId(), null, 900_000L));
        assertThrows(ValidationException.class,
                () -> rent.recordPayment(1, siti.getId(), LocalDate.of(2026, 9, 30), 900_000L));
        assertThrows(ValidationException.class,
                () -> rent.recordPayment(1, siti.getId(), LocalDate.of(2026, 11, 1), 0L));
        // a former tenant may still settle months up to the month they left
        rent.recordPayment(1, dewi.getId(), LocalDate.of(2026, 10, 1), 900_000L);
        assertThrows(ValidationException.class,
                () -> rent.recordPayment(1, dewi.getId(), LocalDate.of(2026, 11, 1), 900_000L));

        assertThrows(ValidationException.class, () -> rent.recordPayment(0, siti.getId(), TODAY, 1L));
        assertThrows(ValidationException.class, () -> rent.recordPayment(1, 0, TODAY, 1L));
        assertThrows(EntityNotFoundException.class, () -> rent.recordPayment(1, 999, TODAY, 1L));
        assertThrows(ValidationException.class, () -> rent.recordPayment(2, siti.getId(), TODAY, 1L));
        assertEquals(2, kos.rentRepo.findAll().size());
        assertEquals(2, kos.txRepo.findAll().size());
    }

    @Test
    void paymentsAreListedNewestFirst() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 1, 1));
        RentPayment first = rent.recordPayment(1, siti.getId(), LocalDate.of(2026, 10, 1), 1L,
                LocalDateTime.of(2026, 10, 5, 9, 0));
        RentPayment second = rent.recordPayment(1, siti.getId(), LocalDate.of(2026, 11, 1), 1L,
                LocalDateTime.of(2026, 11, 5, 9, 0));

        assertEquals(List.of(second.id(), first.id()), rent.listPayments(1).stream().map(RentPayment::id).toList());
        assertTrue(rent.listPayments(2).isEmpty());
        assertThrows(ValidationException.class, () -> rent.listPayments(0));
    }

    @Test
    void unpaidTenantsListsOnlyActiveTenantsWhoOweThisMonth() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 1, 1));
        Tenant dewi = tenant("A2", "dewi", LocalDate.of(2026, 1, 1));
        Tenant putri = tenant("A3", "Putri", LocalDate.of(2026, 1, 1));
        Tenant late = tenant("A4", "Penghuni Januari", LocalDate.of(2027, 1, 5));
        Tenant gone = tenant("A5", "Sudah Keluar", LocalDate.of(2026, 1, 1));
        kos.tenants.moveOut(1, gone.getId(), LocalDate.of(2026, 11, 30));
        rent.recordPayment(1, putri.getId(), TODAY, 900_000L);
        rent.recordPayment(1, siti.getId(), LocalDate.of(2026, 11, 1), 900_000L);

        List<UnpaidRent> unpaid = rent.unpaidTenants(1, TODAY);

        assertEquals(List.of(dewi.getId(), siti.getId()), unpaid.stream().map(u -> u.tenant().getId()).toList());
        assertEquals("A2", unpaid.get(0).roomName());
        assertEquals(900_000L, unpaid.get(0).amountDue());
        assertTrue(unpaid.stream().noneMatch(u -> u.tenant().getId() == late.getId()));

        kos.roomRepo.deleteById(kos.tenantRepo.findById(dewi.getId()).orElseThrow().getRoomId());
        UnpaidRent withoutRoom = rent.unpaidTenants(1, TODAY).get(0);
        assertEquals("-", withoutRoom.roomName());
        assertEquals(0L, withoutRoom.amountDue());
        assertThrows(ValidationException.class, () -> rent.unpaidTenants(0, TODAY));
    }

    @Test
    void suggestedAmountIsTheRoomRate() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 1, 1));

        assertEquals(900_000L, rent.suggestedAmount(1, siti.getId()));
        assertThrows(ValidationException.class, () -> rent.suggestedAmount(1, 0));
        assertThrows(EntityNotFoundException.class, () -> rent.suggestedAmount(1, 999));

        kos.roomRepo.deleteById(kos.tenantRepo.findById(siti.getId()).orElseThrow().getRoomId());
        assertEquals(0L, rent.suggestedAmount(1, siti.getId()));
    }

    @Test
    void paymentDescriptionFallsBackWhenTheRoomIsGone() throws Exception {
        Tenant siti = tenant("A1", "Siti", LocalDate.of(2026, 1, 1));
        kos.roomRepo.deleteById(siti.getRoomId());

        rent.recordPayment(1, siti.getId(), TODAY, 500_000L);

        assertEquals("Sewa - - Siti (12/2026)", kos.txRepo.findAll().getFirst().getDescription());
    }
}
