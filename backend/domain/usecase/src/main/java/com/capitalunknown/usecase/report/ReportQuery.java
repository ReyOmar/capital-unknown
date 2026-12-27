package com.capitalunknown.usecase.report;

import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import com.capitalunknown.model.report.Report;
import com.capitalunknown.model.report.gateways.ReportGateway;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public record ReportQuery(ReportGateway gateway, OwnerDirectory owners, Clock clock) {
    public Mono<Report> compare(UUID owner, YearMonth from, YearMonth to) {
        return owners.profile(owner).flatMap(profile -> {
            var current = YearMonth.now(clock.withZone(ZoneId.of(profile.timeZone())));
            long length = ChronoUnit.MONTHS.between(from, to) + 1;
            var prior = from.minusMonths(length);
            if (length < 1 || length > 12 || prior.getYear() < 1 || to.isAfter(current)) {
                throw new MovementFailure(MovementFailure.Reason.INVALID_FILTER);
            }
            return gateway.read(owner, prior.atDay(1), from.atDay(1), to.plusMonths(1).atDay(1))
                    .map(ledger -> Report.summarize(from, to, prior, ledger));
        });
    }
}
