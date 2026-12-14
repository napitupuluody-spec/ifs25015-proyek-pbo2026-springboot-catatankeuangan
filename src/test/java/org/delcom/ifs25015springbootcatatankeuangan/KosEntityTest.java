package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DashboardSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.MonthlyFigure;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RoomStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TenantInfo;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.UnpaidRent;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KosEntityTest {

    @Test
    void roomHoldsEditableFields() {
        Room room = new Room(3, 7, "A1", 900_000L, null);
        assertEquals(3, room.getId());
        assertEquals(7, room.getUserId());
        assertNull(room.getNote());

        room.setName("A2");
        room.setMonthlyRate(1_000_000L);
        room.setNote("balkon");
        assertEquals("A2", room.getName());
        assertEquals(1_000_000L, room.getMonthlyRate());
        assertEquals("balkon", room.getNote());
    }

    @Test
    void tenantIsActiveUntilMoveOut() {
        LocalDate in = LocalDate.of(2026, 1, 5);
        Tenant tenant = new Tenant(1, 2, "Siti", null, 9, in, null, null);

        assertEquals(1, tenant.getId());
        assertEquals(2, tenant.getUserId());
        assertEquals(9, tenant.getRoomId());
        assertEquals(in, tenant.getMoveInDate());
        assertNotNull(tenant.getCreatedAt());
        assertTrue(tenant.isActive());
        assertNull(tenant.getMoveOutDate());

        tenant.setFullName("Siti R");
        tenant.setPhone("0812345678");
        tenant.moveOut(in.plusDays(30));
        assertEquals("Siti R", tenant.getFullName());
        assertEquals("0812345678", tenant.getPhone());
        assertFalse(tenant.isActive());
        assertEquals(in.plusDays(30), tenant.getMoveOutDate());

        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 8, 0);
        assertEquals(created, new Tenant(2, 2, "A", null, 1, in, null, created).getCreatedAt());
    }

    @Test
    void recordsExposeTheirValues() {
        Room room = new Room(1, 1, "A1", 1L, null);
        Tenant tenant = new Tenant(1, 1, "Siti", null, 1, LocalDate.of(2026, 1, 1), null, null);

        assertTrue(new RoomStatus(room, tenant).isOccupied());
        assertFalse(new RoomStatus(room, null).isOccupied());
        assertEquals("A1", new TenantInfo(tenant, "A1").roomName());
        assertEquals(900L, new UnpaidRent(tenant, "A1", 900L).amountDue());
        assertEquals(-20L, new MonthlyFigure(3, 10L, 30L).net());

        RentPayment payment = new RentPayment(1, 1, 1, LocalDate.of(2026, 1, 1), 5L, LocalDateTime.now(), 4);
        assertEquals(4, payment.transactionId());

        DashboardSummary summary = new DashboardSummary(YearMonth.of(2026, 1), 1, 1, 0, 1, 0L, 0L, List.of(),
                0, 0, 0L, 0L, null, null, List.of());
        assertEquals(1, summary.totalRooms());
    }
}
