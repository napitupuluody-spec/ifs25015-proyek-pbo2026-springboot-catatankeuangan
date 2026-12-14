package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * A boarding-house room (kamar) with its monthly rent rate.
 */
public class Room {

    private final int id;
    private final int userId;
    private String name;
    private long monthlyRate;
    private String note;

    public Room(int id, int userId, String name, long monthlyRate, String note) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.monthlyRate = monthlyRate;
        this.note = note;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getMonthlyRate() {
        return monthlyRate;
    }

    public void setMonthlyRate(long monthlyRate) {
        this.monthlyRate = monthlyRate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
