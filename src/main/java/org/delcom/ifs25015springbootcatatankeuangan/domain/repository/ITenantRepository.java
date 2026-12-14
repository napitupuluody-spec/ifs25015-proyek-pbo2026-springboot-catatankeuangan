package org.delcom.ifs25015springbootcatatankeuangan.domain.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository port for {@link Tenant} records.
 */
public interface ITenantRepository extends IRepository<Tenant, Integer> {

    Tenant create(int userId, String fullName, String phone, int roomId, LocalDate moveInDate);

    List<Tenant> findByUserId(int userId);

    Tenant update(Tenant tenant);
}
