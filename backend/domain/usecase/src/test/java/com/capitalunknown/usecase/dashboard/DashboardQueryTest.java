package com.capitalunknown.usecase.dashboard;

import com.capitalunknown.model.dashboard.Dashboard;
import com.capitalunknown.model.owner.Owner;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardQueryTest {
    @Test
    void resolvesMonthInOwnerZoneAtMidnight() {
        var owners = mock(OwnerDirectory.class);
        var id = UUID.randomUUID();
        when(owners.profile(id)).thenReturn(Mono.just(new Owner(id, "Test", "test@example.test", "COP", "America/Bogota")));
        var start = Instant.parse("2026-03-01T05:00:00Z");
        for (int offset : List.of(-1, 0)) {
            var clock = Clock.fixed(start.plusSeconds(offset), ZoneOffset.UTC);
            var query = new DashboardQuery((owner, month) -> Mono.just(new Dashboard(month, BigDecimal.ZERO,
                    BigDecimal.ZERO, List.of(), List.of())), owners, clock);
            StepVerifier.create(query.current(id).map(Dashboard::month))
                    .expectNext(LocalDate.of(2026, offset == 0 ? 3 : 2, 1)).verifyComplete();
        }
    }
}
