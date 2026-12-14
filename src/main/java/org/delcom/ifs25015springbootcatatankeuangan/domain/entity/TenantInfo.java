package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * A tenant together with the name of the room.
 *
 * @param tenant   the tenant
 * @param roomName room name, or {@code "-"} when the room no longer exists
 */
public record TenantInfo(Tenant tenant, String roomName) {
}
