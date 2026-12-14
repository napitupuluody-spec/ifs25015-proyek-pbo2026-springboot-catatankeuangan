package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TenantInfo;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Use cases for tenants (penghuni): move in, edit, move out, delete, list.
 */
public class TenantUseCase {

    static final int MAX_NAME_LENGTH = 100;

    private static final Pattern PHONE_PATTERN = Pattern.compile("[0-9+\\- ]{6,30}");

    private final ITenantRepository tenantRepository;
    private final IRoomRepository roomRepository;
    private final IRentPaymentRepository rentPaymentRepository;

    public TenantUseCase(
            ITenantRepository tenantRepository,
            IRoomRepository roomRepository,
            IRentPaymentRepository rentPaymentRepository
    ) {
        this.tenantRepository = Objects.requireNonNull(tenantRepository, "tenantRepository tidak boleh null");
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository tidak boleh null");
        this.rentPaymentRepository = Objects.requireNonNull(
                rentPaymentRepository,
                "rentPaymentRepository tidak boleh null"
        );
    }

    /**
     * Registers a new tenant in a vacant room.
     *
     * @param userId     owner user ID
     * @param fullName   tenant name
     * @param phone      optional phone number (digits, +, -, spaces)
     * @param roomId     room the tenant moves into
     * @param moveInDate date of moving in
     * @return persisted tenant
     * @throws ValidationException     if validation fails or the room is occupied
     * @throws EntityNotFoundException if the room does not exist
     */
    public Tenant moveIn(int userId, String fullName, String phone, int roomId, LocalDate moveInDate)
            throws ValidationException, EntityNotFoundException {
        validateUserId(userId);
        String validName = validateName(fullName);
        String validPhone = normalizePhone(phone);
        if (moveInDate == null) {
            throw new ValidationException("Tanggal masuk wajib diisi.");
        }
        requireOwnedRoom(userId, roomId);
        boolean occupied = tenantRepository.findByUserId(userId).stream()
                .anyMatch(tenant -> tenant.isActive() && tenant.getRoomId() == roomId);
        if (occupied) {
            throw new ValidationException("Kamar sudah terisi.");
        }
        return tenantRepository.create(userId, validName, validPhone, roomId, moveInDate);
    }

    /**
     * Updates the name and phone of a tenant.
     *
     * @param userId   owner user ID
     * @param tenantId tenant ID
     * @param fullName new name
     * @param phone    new optional phone
     * @return updated tenant
     * @throws ValidationException     if validation or ownership fails
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public Tenant updateTenant(int userId, int tenantId, String fullName, String phone)
            throws ValidationException, EntityNotFoundException {
        Tenant tenant = getTenant(userId, tenantId);
        String validName = validateName(fullName);
        String validPhone = normalizePhone(phone);
        tenant.setFullName(validName);
        tenant.setPhone(validPhone);
        return tenantRepository.update(tenant);
    }

    /**
     * Marks an active tenant as moved out, which frees the room.
     *
     * @param userId   owner user ID
     * @param tenantId tenant ID
     * @param date     move-out date, not before the move-in date
     * @return updated tenant
     * @throws ValidationException     if the tenant already left or the date is invalid
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public Tenant moveOut(int userId, int tenantId, LocalDate date)
            throws ValidationException, EntityNotFoundException {
        Tenant tenant = getTenant(userId, tenantId);
        if (!tenant.isActive()) {
            throw new ValidationException("Penghuni sudah keluar.");
        }
        if (date == null) {
            throw new ValidationException("Tanggal keluar wajib diisi.");
        }
        if (date.isBefore(tenant.getMoveInDate())) {
            throw new ValidationException("Tanggal keluar tidak boleh sebelum tanggal masuk.");
        }
        tenant.moveOut(date);
        return tenantRepository.update(tenant);
    }

    /**
     * Deletes a tenant that has no rent payment history.
     *
     * @param userId   owner user ID
     * @param tenantId tenant ID
     * @throws ValidationException     if the tenant has payment history
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public void deleteTenant(int userId, int tenantId) throws ValidationException, EntityNotFoundException {
        Tenant tenant = getTenant(userId, tenantId);
        boolean hasPayments = rentPaymentRepository.findByUserId(userId).stream()
                .anyMatch(payment -> payment.tenantId() == tenantId);
        if (hasPayments) {
            throw new ValidationException("Penghuni memiliki riwayat pembayaran sewa. Gunakan \"Keluar\" saja.");
        }
        tenantRepository.deleteById(tenant.getId());
    }

    /**
     * Lists tenants: active ones first (by name), then former tenants (latest move-out first).
     *
     * @param userId owner user ID
     * @return tenants with their room names
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<TenantInfo> listTenants(int userId) throws ValidationException {
        validateUserId(userId);
        Comparator<Tenant> order = Comparator
                .comparing((Tenant tenant) -> !tenant.isActive())
                .thenComparing(tenant -> tenant.isActive() ? tenant.getFullName().toLowerCase() : "")
                .thenComparing(Comparator.comparing(
                        (Tenant tenant) -> tenant.isActive() ? LocalDate.MIN : tenant.getMoveOutDate()).reversed())
                .thenComparingInt(Tenant::getId);
        return tenantRepository.findByUserId(userId).stream()
                .sorted(order)
                .map(tenant -> new TenantInfo(
                        tenant,
                        roomRepository.findById(tenant.getRoomId()).map(Room::getName).orElse("-")
                ))
                .toList();
    }

    /**
     * Loads a tenant owned by {@code userId}.
     *
     * @param userId   owner user ID
     * @param tenantId tenant ID
     * @return the tenant
     * @throws ValidationException     if IDs are invalid or the tenant belongs to someone else
     * @throws EntityNotFoundException if the tenant does not exist
     */
    public Tenant getTenant(int userId, int tenantId) throws ValidationException, EntityNotFoundException {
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

    private void requireOwnedRoom(int userId, int roomId) throws ValidationException, EntityNotFoundException {
        if (roomId <= 0) {
            throw new ValidationException("ID kamar tidak valid.");
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Kamar tidak ditemukan."));
        if (room.getUserId() != userId) {
            throw new ValidationException("Anda tidak memiliki akses ke kamar ini.");
        }
    }

    private static String validateName(String fullName) throws ValidationException {
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama penghuni wajib diisi.");
        }
        String trimmed = fullName.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Nama penghuni maksimal " + MAX_NAME_LENGTH + " karakter.");
        }
        return trimmed;
    }

    private static String normalizePhone(String phone) throws ValidationException {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String trimmed = phone.trim();
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Nomor telepon tidak valid.");
        }
        return trimmed;
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
    }
}
