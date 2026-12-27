package com.capitalunknown.model.report.gateways;

import com.capitalunknown.model.report.Report;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

public interface ReportGateway {
    Mono<Report.Ledger> read(UUID owner, LocalDate previousStart, LocalDate start, LocalDate endExclusive);
}
