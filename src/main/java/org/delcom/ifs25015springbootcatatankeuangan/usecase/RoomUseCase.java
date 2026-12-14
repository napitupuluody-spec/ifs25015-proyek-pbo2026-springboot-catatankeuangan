package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RoomStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Use cases for rooms (kamar): CRUD with unique names and a vacant/occupied view.
 */
public class RoomUseCase {

    static final int MAX_NAME_LENGTH = 50;
    static final int MAX_NOTE_LENGTH = 200;

    private final IRoomRepository roomRepository;
    private final ITenantRepository tenantRepository;

    public RoomUseCase(IRoomRepository roomRepository, ITenantRepository tenantRepository) {
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository tidak boleh null");
        this.tenantRepository = Objects.requireNonNull(tenantRepository, "tenantRepository tidak boleh null");
    }

    /**
     * Adds a room.
     *
     * @param userId      owner user ID
     * @param name        room name, unique per owner (case-insensitive)
     * @param monthlyRate monthly rent, greater than 0
     * @param note        optional note
     * @return persisted room
     * @throws ValidationException if validation fails
     */
    public Room addRoom(int userId, String name, long monthlyRate, String note) throws ValidationException {
        validateUserId(userId);
        String validName = validateName(userId, name, 0);
        validateRate(monthlyRate);
        return roomRepository.create(userId, validName, monthlyRate, normalizeNote(note));
    }

    /**
     * Updates a room owned by {@code userId}.
     *
     * @param userId      owner user ID
     * @param roomId      room ID
     * @param name        new unique name
     * @param monthlyRate new monthly rent
     * @param note        new optional note
     * @return updated room
     * @throws ValidationException     if validation or ownership fails
     * @throws EntityNotFoundException if the room does not exist
     */
    public Room updateRoom(int userId, int roomId, String name, long monthlyRate, String note)
            throws ValidationException, EntityNotFoundException {
        Room room = getRoom(userId, roomId);
        String validName = validateName(userId, name, roomId);
        validateRate(monthlyRate);
        String validNote = normalizeNote(note);
        room.setName(validName);
        room.setMonthlyRate(monthlyRate);
        room.setNote(validNote);
        return roomRepository.update(room);
    }

    /**
     * Deletes a room that never had any tenant.
     *
     * @param userId owner user ID
     * @param roomId room ID
     * @throws ValidationException     if the room is occupied, has tenant history, or is not owned by the user
     * @throws EntityNotFoundException if the room does not exist
     */
    public void deleteRoom(int userId, int roomId) throws ValidationException, EntityNotFoundException {
        Room room = getRoom(userId, roomId);
        List<Tenant> residents = tenantRepository.findByUserId(userId).stream()
                .filter(tenant -> tenant.getRoomId() == roomId)
                .toList();
        if (residents.stream().anyMatch(Tenant::isActive)) {
            throw new ValidationException("Kamar sedang dihuni dan tidak dapat dihapus.");
        }
        if (!residents.isEmpty()) {
            throw new ValidationException("Kamar memiliki riwayat penghuni dan tidak dapat dihapus.");
        }
        roomRepository.deleteById(room.getId());
    }

    /**
     * Lists rooms with their active occupant, ordered by name.
     *
     * @param userId owner user ID
     * @return room statuses
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<RoomStatus> listRooms(int userId) throws ValidationException {
        validateUserId(userId);
        Map<Integer, Tenant> occupants = new HashMap<>();
        for (Tenant tenant : tenantRepository.findByUserId(userId)) {
            if (tenant.isActive()) {
                occupants.putIfAbsent(tenant.getRoomId(), tenant);
            }
        }
        return roomRepository.findByUserId(userId).stream()
                .sorted(Comparator.comparing((Room room) -> room.getName().toLowerCase()).thenComparingInt(Room::getId))
                .map(room -> new RoomStatus(room, occupants.get(room.getId())))
                .toList();
    }

    /**
     * Loads a room owned by {@code userId}.
     *
     * @param userId owner user ID
     * @param roomId room ID
     * @return the room
     * @throws ValidationException     if IDs are invalid or the room belongs to someone else
     * @throws EntityNotFoundException if the room does not exist
     */
    public Room getRoom(int userId, int roomId) throws ValidationException, EntityNotFoundException {
        validateUserId(userId);
        if (roomId <= 0) {
            throw new ValidationException("ID kamar tidak valid.");
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Kamar tidak ditemukan."));
        if (room.getUserId() != userId) {
            throw new ValidationException("Anda tidak memiliki akses ke kamar ini.");
        }
        return room;
    }

    private String validateName(int userId, String name, int ignoreRoomId) throws ValidationException {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama kamar wajib diisi.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Nama kamar maksimal " + MAX_NAME_LENGTH + " karakter.");
        }
        boolean duplicate = roomRepository.findByUserId(userId).stream()
                .anyMatch(room -> room.getId() != ignoreRoomId && room.getName().equalsIgnoreCase(trimmed));
        if (duplicate) {
            throw new ValidationException("Kamar dengan nama \"" + trimmed + "\" sudah ada.");
        }
        return trimmed;
    }

    private static void validateRate(long monthlyRate) throws ValidationException {
        if (monthlyRate <= 0) {
            throw new ValidationException("Tarif sewa bulanan harus lebih dari 0.");
        }
    }

    private static String normalizeNote(String note) throws ValidationException {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new ValidationException("Catatan kamar maksimal " + MAX_NOTE_LENGTH + " karakter.");
        }
        return trimmed;
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
    }
}
