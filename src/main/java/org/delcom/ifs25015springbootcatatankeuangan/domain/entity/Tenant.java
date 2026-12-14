package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A resident (penghuni) of a room. A tenant is active until a move-out date is set.
 */
public class Tenant {

    private final int id;
    private final int userId;
    private String fullName;
    private String phone;
    private final int roomId;
    private final LocalDate moveInDate;
    private LocalDate moveOutDate;
    private final LocalDateTime createdAt;

    public Tenant(
            int id,
            int userId,
            String fullName,
            String phone,
            int roomId,
            LocalDate moveInDate,
            LocalDate moveOutDate,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.roomId = roomId;
        this.moveInDate = moveInDate;
        this.moveOutDate = moveOutDate;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public int getRoomId() {
        return roomId;
    }

    public LocalDate getMoveInDate() {
        return moveInDate;
    }

    public LocalDate getMoveOutDate() {
        return moveOutDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Whether the tenant still lives in the room.
     *
     * @return {@code true} while no move-out date is set
     */
    public boolean isActive() {
        return moveOutDate == null;
    }

    /**
     * Records the move-out date.
     *
     * @param date date the tenant left
     */
    public void moveOut(LocalDate date) {
        this.moveOutDate = date;
    }
}
