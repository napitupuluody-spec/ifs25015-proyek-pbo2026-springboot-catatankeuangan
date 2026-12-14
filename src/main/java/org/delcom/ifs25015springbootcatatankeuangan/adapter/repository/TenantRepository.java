package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * In-memory {@link ITenantRepository} adapter for fast unit testing.
 */
public class TenantRepository extends InMemoryRepository<Tenant> implements ITenantRepository {

    @Override
    protected int getId(Tenant entity) {
        return entity.getId();
    }

    @Override
    public synchronized Tenant create(int userId, String fullName, String phone, int roomId, LocalDate moveInDate) {
        return save(new Tenant(nextId(), userId, fullName, phone, roomId, moveInDate, null, LocalDateTime.now()));
    }

    @Override
    public synchronized List<Tenant> findByUserId(int userId) {
        return findBy(tenant -> tenant.getUserId() == userId).stream()
                .sorted(Comparator.comparingInt(Tenant::getId))
                .toList();
    }

    @Override
    public synchronized Tenant update(Tenant tenant) {
        return save(tenant);
    }
}
