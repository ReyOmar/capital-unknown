package com.capitalunknown.model.dashboard.gateways;

import com.capitalunknown.model.dashboard.Dashboard;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

public interface DashboardGateway {
    Mono<Dashboard> read(UUID owner, LocalDate monthStart);
}
