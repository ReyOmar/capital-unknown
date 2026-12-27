package com.capitalunknown.usecase.dashboard;

import com.capitalunknown.model.dashboard.Dashboard;
import com.capitalunknown.model.dashboard.gateways.DashboardGateway;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

public record DashboardQuery(DashboardGateway gateway, OwnerDirectory owners, Clock clock) {
    public Mono<Dashboard> current(UUID owner) {
        return owners.profile(owner).flatMap(profile -> {
            var today = LocalDate.now(clock.withZone(ZoneId.of(profile.timeZone())));
            return gateway.read(owner, today.withDayOfMonth(1));
        });
    }
}
