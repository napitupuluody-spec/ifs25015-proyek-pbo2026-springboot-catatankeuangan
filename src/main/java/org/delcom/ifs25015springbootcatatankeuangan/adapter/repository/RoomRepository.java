package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;

import java.util.Comparator;
import java.util.List;

/**
 * In-memory {@link IRoomRepository} adapter for fast unit testing.
 */
public class RoomRepository extends InMemoryRepository<Room> implements IRoomRepository {

    @Override
    protected int getId(Room entity) {
        return entity.getId();
    }

    @Override
    public synchronized Room create(int userId, String name, long monthlyRate, String note) {
        return save(new Room(nextId(), userId, name, monthlyRate, note));
    }

    @Override
    public synchronized List<Room> findByUserId(int userId) {
        return findBy(room -> room.getUserId() == userId).stream()
                .sorted(Comparator.comparingInt(Room::getId))
                .toList();
    }

    @Override
    public synchronized Room update(Room room) {
        return save(room);
    }
}
