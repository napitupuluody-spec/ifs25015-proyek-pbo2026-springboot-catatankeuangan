package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TenantInfo;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.TenantUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenantUseCaseTest {

    private static final LocalDate DAY = LocalDate.of(2026, 5, 10);

    private final KosFixture kos = new KosFixture();
    private final TenantUseCase tenants = kos.tenants;

    private Room room(String name) throws Exception {
        return kos.rooms.addRoom(1, name, 900_000L, null);
    }

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new TenantUseCase(null, kos.roomRepo, kos.rentRepo));
        assertThrows(NullPointerException.class, () -> new TenantUseCase(kos.tenantRepo, null, kos.rentRepo));
        assertThrows(NullPointerException.class, () -> new TenantUseCase(kos.tenantRepo, kos.roomRepo, null));
    }

    @Test
    void moveInStoresTrimmedValuesAndOptionalPhone() throws Exception {
        Room a1 = room("A1");
        Tenant siti = tenants.moveIn(1, "  Siti Rahma  ", " +62 812-3456 ", a1.getId(), DAY);
        assertEquals("Siti Rahma", siti.getFullName());
        assertEquals("+62 812-3456", siti.getPhone());
        assertEquals(a1.getId(), siti.getRoomId());
        assertEquals(DAY, siti.getMoveInDate());
        assertTrue(siti.isActive());

        Room a2 = room("A2");
        assertNull(tenants.moveIn(1, "Dewi", null, a2.getId(), DAY).getPhone());
        Room a3 = room("A3");
        assertNull(tenants.moveIn(1, "Putri", "  ", a3.getId(), DAY).getPhone());
        Room a4 = room("A4");
        assertEquals(100, tenants.moveIn(1, "x".repeat(100), null, a4.getId(), DAY).getFullName().length());
    }

    @Test
    void moveInValidatesInputAndRoom() throws Exception {
        Room a1 = room("A1");
        assertThrows(ValidationException.class, () -> tenants.moveIn(0, "Siti", null, a1.getId(), DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, null, null, a1.getId(), DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "  ", null, a1.getId(), DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "x".repeat(101), null, a1.getId(), DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "Siti", "abc", a1.getId(), DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "Siti", "123", a1.getId(), DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "Siti", null, a1.getId(), null));
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "Siti", null, 0, DAY));
        assertThrows(EntityNotFoundException.class, () -> tenants.moveIn(1, "Siti", null, 999, DAY));
        assertThrows(ValidationException.class, () -> tenants.moveIn(2, "Siti", null, a1.getId(), DAY));
        assertEquals(0, kos.tenantRepo.findAll().size());
    }

    @Test
    void aRoomCanOnlyHaveOneActiveTenantUntilTheyMoveOut() throws Exception {
        Room a1 = room("A1");
        Tenant first = tenants.moveIn(1, "Siti", null, a1.getId(), DAY);
        assertThrows(ValidationException.class, () -> tenants.moveIn(1, "Dewi", null, a1.getId(), DAY));

        tenants.moveOut(1, first.getId(), DAY.plusDays(20));
        Tenant second = tenants.moveIn(1, "Dewi", null, a1.getId(), DAY.plusDays(21));
        assertTrue(second.isActive());
        assertFalse(kos.tenantRepo.findById(first.getId()).orElseThrow().isActive());
    }

    @Test
    void updateTenantChangesNameAndPhone() throws Exception {
        Tenant siti = tenants.moveIn(1, "Siti", null, room("A1").getId(), DAY);

        Tenant updated = tenants.updateTenant(1, siti.getId(), " Siti Rahmawati ", "0812345678");
        assertEquals("Siti Rahmawati", updated.getFullName());
        assertEquals("0812345678", updated.getPhone());
        assertNull(tenants.updateTenant(1, siti.getId(), "Siti", null).getPhone());

        assertThrows(ValidationException.class, () -> tenants.updateTenant(1, siti.getId(), " ", null));
        assertThrows(ValidationException.class, () -> tenants.updateTenant(1, siti.getId(), "Siti", "x"));
        assertThrows(ValidationException.class, () -> tenants.updateTenant(1, 0, "Siti", null));
        assertThrows(EntityNotFoundException.class, () -> tenants.updateTenant(1, 999, "Siti", null));
        assertThrows(ValidationException.class, () -> tenants.updateTenant(2, siti.getId(), "Siti", null));
        assertThrows(ValidationException.class, () -> tenants.getTenant(0, siti.getId()));
    }

    @Test
    void moveOutValidatesState() throws Exception {
        Tenant siti = tenants.moveIn(1, "Siti", null, room("A1").getId(), DAY);

        assertThrows(ValidationException.class, () -> tenants.moveOut(1, siti.getId(), null));
        assertThrows(ValidationException.class, () -> tenants.moveOut(1, siti.getId(), DAY.minusDays(1)));
        Tenant left = tenants.moveOut(1, siti.getId(), DAY);
        assertEquals(DAY, left.getMoveOutDate());
        assertFalse(left.isActive());
        assertThrows(ValidationException.class, () -> tenants.moveOut(1, siti.getId(), DAY.plusDays(1)));
    }

    @Test
    void deleteIsBlockedByPaymentHistory() throws Exception {
        Tenant paying = tenants.moveIn(1, "Siti", null, room("A1").getId(), DAY);
        Tenant free = tenants.moveIn(1, "Dewi", null, room("A2").getId(), DAY);
        kos.rent.recordPayment(1, paying.getId(), DAY, 900_000L);
        kos.rent.recordPayment(1, free.getId(), DAY.plusMonths(1), 1_000L);
        kos.rentRepo.deleteById(2);

        assertThrows(ValidationException.class, () -> tenants.deleteTenant(1, paying.getId()));
        tenants.deleteTenant(1, free.getId());

        assertTrue(kos.tenantRepo.findById(free.getId()).isEmpty());
        assertTrue(kos.tenantRepo.findById(paying.getId()).isPresent());
        assertThrows(EntityNotFoundException.class, () -> tenants.deleteTenant(1, 999));
    }

    @Test
    void listTenantsPutsActiveFirstThenFormerNewestFirst() throws Exception {
        Room a1 = room("A1");
        Room a2 = room("A2");
        Room a3 = room("A3");
        Room a4 = room("A4");
        Room a5 = room("A5");
        Tenant budi = tenants.moveIn(1, "budi", null, a1.getId(), DAY);
        Tenant ani = tenants.moveIn(1, "Ani", null, a2.getId(), DAY);
        Tenant twin = tenants.moveIn(1, "ANI", null, a5.getId(), DAY);
        Tenant old1 = tenants.moveIn(1, "Old One", null, a3.getId(), DAY);
        Tenant old2 = tenants.moveIn(1, "Old Two", null, a4.getId(), DAY);
        tenants.moveOut(1, old1.getId(), DAY.plusDays(5));
        tenants.moveOut(1, old2.getId(), DAY.plusDays(30));
        tenants.moveIn(2, "Orang lain", null, kos.rooms.addRoom(2, "Z", 1L, null).getId(), DAY);

        List<TenantInfo> list = tenants.listTenants(1);

        assertEquals(List.of(ani.getId(), twin.getId(), budi.getId(), old2.getId(), old1.getId()),
                list.stream().map(info -> info.tenant().getId()).toList());
        assertEquals("A2", list.get(0).roomName());

        kos.roomRepo.deleteById(a2.getId());
        assertEquals("-", tenants.listTenants(1).get(0).roomName());
        assertThrows(ValidationException.class, () -> tenants.listTenants(0));
    }
}
