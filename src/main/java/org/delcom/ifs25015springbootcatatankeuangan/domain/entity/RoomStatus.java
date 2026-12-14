package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * A room together with its current occupant.
 *
 * @param room     the room
 * @param occupant active tenant, or {@code null} when the room is vacant
 */
public record RoomStatus(Room room, Tenant occupant) {

    /**
     * Whether somebody currently lives in the room.
     *
     * @return {@code true} when an active tenant exists
     */
    public boolean isOccupied() {
        return occupant != null;
    }
}
