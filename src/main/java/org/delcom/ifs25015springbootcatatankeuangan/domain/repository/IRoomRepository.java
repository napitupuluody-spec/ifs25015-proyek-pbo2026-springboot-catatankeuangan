package org.delcom.ifs25015springbootcatatankeuangan.domain.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;

import java.util.List;

/**
 * Repository port for {@link Room} records.
 */
public interface IRoomRepository extends IRepository<Room, Integer> {

    Room create(int userId, String name, long monthlyRate, String note);

    List<Room> findByUserId(int userId);

    Room update(Room room);
}
