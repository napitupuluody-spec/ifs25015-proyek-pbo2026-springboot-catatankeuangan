package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

import java.time.YearMonth;
import java.util.List;

/**
 * Everything the dashboard shows.
 *
 * @param month           month the "this month" figures refer to
 * @param totalRooms      number of rooms
 * @param occupiedRooms   rooms with an active tenant
 * @param vacantRooms     rooms without an active tenant
 * @param activeTenants   number of active tenants
 * @param incomeMonth     income of {@code month}
 * @param expenseMonth    expense of {@code month}
 * @param months          12 monthly figures of the year of {@code month}
 * @param moveInsYear     tenants who moved in during the year
 * @param moveOutsYear    tenants who moved out during the year
 * @param incomeYear      income of the year
 * @param expenseYear     expense of the year
 * @param incomeChange    percent change of year income against the previous year, {@code null} when unknown
 * @param expenseChange   percent change of year expense against the previous year, {@code null} when unknown
 * @param unpaid          active tenants who have not paid this month's rent
 */
public record DashboardSummary(
        YearMonth month,
        int totalRooms,
        int occupiedRooms,
        int vacantRooms,
        int activeTenants,
        long incomeMonth,
        long expenseMonth,
        List<MonthlyFigure> months,
        int moveInsYear,
        int moveOutsYear,
        long incomeYear,
        long expenseYear,
        Double incomeChange,
        Double expenseChange,
        List<UnpaidRent> unpaid
) {
}
