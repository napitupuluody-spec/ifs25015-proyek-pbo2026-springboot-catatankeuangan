package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RoomStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RoomUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomUseCaseTest {

    private final KosFixture kos = new KosFixture();
    private final RoomUseCase rooms = kos.rooms;

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new RoomUseCase(null, kos.tenantRepo));
        assertThrows(NullPointerException.class, () -> new RoomUseCase(kos.roomRepo, null));
    }

    @Test
    void addRoomTrimsInputAndNormalizesNote() throws Exception {
        Room room = rooms.addRoom(1, "  A1  ", 900_000L, "  dekat tangga ");
        assertEquals("A1", room.getName());
        assertEquals("dekat tangga", room.getNote());
        assertEquals(900_000L, room.getMonthlyRate());
        assertEquals(1, room.getUserId());
        assertNull(rooms.addRoom(1, "A2", 1L, null).getNote());
        assertNull(rooms.addRoom(1, "A3", 1L, "   ").getNote());
        assertEquals(50, rooms.addRoom(1, "x".repeat(50), 1L, "n".repeat(200)).getName().length());
    }

    @Test
    void addRoomValidatesEveryField() throws Exception {
        rooms.addRoom(1, "A1", 100L, null);
        assertThrows(ValidationException.class, () -> rooms.addRoom(0, "B1", 100L, null));
        assertThrows(ValidationException.class, () -> rooms.addRoom(1, null, 100L, null));
        assertThrows(ValidationException.class, () -> rooms.addRoom(1, "   ", 100L, null));
        assertThrows(ValidationException.class, () -> rooms.addRoom(1, "x".repeat(51), 100L, null));
        assertThrows(ValidationException.class, () -> rooms.addRoom(1, "a1", 100L, null));
        assertThrows(ValidationException.class, () -> rooms.addRoom(1, "B1", 0L, null));
        assertThrows(ValidationException.class, () -> rooms.addRoom(1, "B1", 100L, "n".repeat(201)));
        // another owner may reuse the name
        assertEquals("A1", rooms.addRoom(2, "A1", 100L, null).getName());
        assertEquals(2, kos.roomRepo.findAll().size());
    }

    @Test
    void updateRoomChangesFieldsAndAllowsKeepingItsOwnName() throws Exception {
        Room a1 = rooms.addRoom(1, "A1", 100L, null);
        rooms.addRoom(1, "A2", 100L, null);

        Room updated = rooms.updateRoom(1, a1.getId(), "A1", 200L, "baru");
        assertEquals(200L, updated.getMonthlyRate());
        assertEquals("baru", updated.getNote());
        assertEquals("Kamar Mawar", rooms.updateRoom(1, a1.getId(), " Kamar Mawar ", 200L, null).getName());

        assertThrows(ValidationException.class, () -> rooms.updateRoom(1, a1.getId(), "a2", 200L, null));
        assertThrows(ValidationException.class, () -> rooms.updateRoom(1, a1.getId(), "Kamar Mawar", 0L, null));
        assertThrows(ValidationException.class,
                () -> rooms.updateRoom(1, a1.getId(), "Kamar Mawar", 1L, "n".repeat(201)));
        assertEquals("Kamar Mawar", kos.roomRepo.findById(a1.getId()).orElseThrow().getName());
    }

    @Test
    void roomLookupChecksIdsExistenceAndOwnership() throws Exception {
        Room a1 = rooms.addRoom(1, "A1", 100L, null);
        assertEquals(a1.getId(), rooms.getRoom(1, a1.getId()).getId());
        assertThrows(ValidationException.class, () -> rooms.getRoom(0, a1.getId()));
        assertThrows(ValidationException.class, () -> rooms.getRoom(1, 0));
        assertThrows(EntityNotFoundException.class, () -> rooms.getRoom(1, 999));
        assertThrows(ValidationException.class, () -> rooms.getRoom(2, a1.getId()));
        assertThrows(ValidationException.class, () -> rooms.updateRoom(2, a1.getId(), "X", 1L, null));
    }

    @Test
    void deleteRejectsRoomsWithTenantsButRemovesEmptyOnes() throws Exception {
        Room empty = rooms.addRoom(1, "A1", 100L, null);
        Room occupied = rooms.addRoom(1, "A2", 100L, null);
        Room history = rooms.addRoom(1, "A3", 100L, null);
        kos.tenants.moveIn(1, "Siti", null, occupied.getId(), LocalDate.of(2026, 1, 1));
        var former = kos.tenants.moveIn(1, "Dewi", null, history.getId(), LocalDate.of(2026, 1, 1));
        kos.tenants.moveOut(1, former.getId(), LocalDate.of(2026, 2, 1));

        assertThrows(ValidationException.class, () -> rooms.deleteRoom(1, occupied.getId()));
        assertThrows(ValidationException.class, () -> rooms.deleteRoom(1, history.getId()));
        assertThrows(EntityNotFoundException.class, () -> rooms.deleteRoom(1, 999));
        assertThrows(ValidationException.class, () -> rooms.deleteRoom(2, empty.getId()));

        rooms.deleteRoom(1, empty.getId());
        assertTrue(kos.roomRepo.findById(empty.getId()).isEmpty());
        assertEquals(2, kos.roomRepo.findAll().size());
    }

    @Test
    void listRoomsShowsOccupantsInNameOrder() throws Exception {
        Room b1 = rooms.addRoom(1, "b1", 100L, null);
        Room a2 = rooms.addRoom(1, "A2", 100L, null);
        Room a1 = rooms.addRoom(1, "A1", 100L, null);
        rooms.addRoom(2, "Z9", 100L, null);
        var siti = kos.tenants.moveIn(1, "Siti", null, a1.getId(), LocalDate.of(2026, 1, 1));
        var dewi = kos.tenants.moveIn(1, "Dewi", null, a2.getId(), LocalDate.of(2026, 1, 1));
        kos.tenants.moveOut(1, dewi.getId(), LocalDate.of(2026, 3, 1));

        List<RoomStatus> list = rooms.listRooms(1);

        assertEquals(List.of("A1", "A2", "b1"), list.stream().map(s -> s.room().getName()).toList());
        assertTrue(list.get(0).isOccupied());
        assertEquals(siti.getId(), list.get(0).occupant().getId());
        assertFalse(list.get(1).isOccupied());
        assertNull(list.get(2).occupant());
        assertEquals(b1.getId(), list.get(2).room().getId());
        assertThrows(ValidationException.class, () -> rooms.listRooms(0));
    }
}
