package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.DebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.RentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.RoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DashboardUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DebtUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RentUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RoomUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.SampleDataSeeder;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.TenantUseCase;

/** Wires every boarding-house use case on in-memory repositories for unit tests. */
final class KosFixture {

    final TransactionRepository txRepo = new TransactionRepository();
    final RoomRepository roomRepo = new RoomRepository();
    final TenantRepository tenantRepo = new TenantRepository();
    final RentPaymentRepository rentRepo = new RentPaymentRepository();
    final DebtRepository debtRepo = new DebtRepository();

    final FinanceUseCase finance = new FinanceUseCase(txRepo);
    final RoomUseCase rooms = new RoomUseCase(roomRepo, tenantRepo);
    final TenantUseCase tenants = new TenantUseCase(tenantRepo, roomRepo, rentRepo);
    final RentUseCase rent = new RentUseCase(rentRepo, tenantRepo, roomRepo, finance);
    final DebtUseCase debts = new DebtUseCase(debtRepo, finance);
    final DashboardUseCase dashboard = new DashboardUseCase(txRepo, roomRepo, tenantRepo, rent);

    SampleDataSeeder seeder(boolean enabled) {
        return new SampleDataSeeder(finance, debts, rooms, tenants, rent, enabled);
    }
}
