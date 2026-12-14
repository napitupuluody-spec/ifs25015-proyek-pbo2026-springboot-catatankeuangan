package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * An active tenant who has not paid the rent of the current month yet.
 *
 * @param tenant    the tenant
 * @param roomName  room name
 * @param amountDue the room's monthly rate
 */
public record UnpaidRent(Tenant tenant, String roomName, long amountDue) {
}
