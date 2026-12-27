package com.capitalunknown.postgres;

import com.capitalunknown.model.report.Report;
import com.capitalunknown.model.report.gateways.ReportGateway;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

@Repository
public class PostgresReports implements ReportGateway {
    private final DatabaseClient db;

    public PostgresReports(DatabaseClient db) {
        this.db = db;
    }

    // Expand tags only in their own branch. Monthly and category totals count each revision once.
    private static final String SQL = """
            WITH posted AS (
                SELECT effective_date,kind,amount,category_id,tag_ids
                FROM finance.movement_detail
                WHERE owner_id=:owner AND version=current_version AND status='POSTED'
                  AND kind IN ('INCOME','EXPENSE') AND effective_date>=:prior AND effective_date<:endDate
            ), spending AS (
                SELECT * FROM posted WHERE kind='EXPENSE' AND effective_date>=:start
            ), groups_by_id AS (
                SELECT 'category' AS section,category_id AS id,sum(amount) AS amount
                FROM spending GROUP BY category_id
                UNION ALL
                SELECT 'tag',t.id,sum(s.amount)
                FROM spending s LEFT JOIN LATERAL unnest(s.tag_ids) t(id) ON TRUE GROUP BY t.id
            )
            SELECT 'month' AS section,date_trunc('month',effective_date::timestamp)::date AS period,
                   NULL AS label,COALESCE(sum(amount) FILTER (WHERE kind='INCOME'),0) AS income,
                   COALESCE(sum(amount) FILTER (WHERE kind='EXPENSE'),0) AS expenses
            FROM posted GROUP BY 2
            UNION ALL
            SELECT g.section,NULL,COALESCE(c.name,'Sin etiqueta'),NULL,g.amount
            FROM groups_by_id g LEFT JOIN finance.catalog_current c ON c.owner_id=:owner AND c.id=g.id
            ORDER BY section,expenses DESC,label
            """;

    @Override
    public Mono<Report.Ledger> read(UUID owner, LocalDate previousStart, LocalDate start, LocalDate endExclusive) {
        return db.sql(SQL).bind("owner", owner).bind("prior", previousStart).bind("start", start)
                .bind("endDate", endExclusive).map(this::line).all()
                .collect(() -> new Report.Ledger(new HashMap<>(), new ArrayList<>(), new ArrayList<>()),
                        (ledger, line) -> {
                            if (line.period() != null) {
                                ledger.totals().put(YearMonth.from(line.period()),
                                        new Report.Totals(line.income(), line.expenses()));
                            } else {
                                var groups = "tag".equals(line.section()) ? ledger.tags() : ledger.categories();
                                groups.add(new Report.Group(line.label(), line.expenses()));
                            }
                        });
    }

    private record Line(String section, LocalDate period, String label, BigDecimal income, BigDecimal expenses) {}

    private Line line(Readable row) {
        return new Line(row.get("section", String.class), row.get("period", LocalDate.class),
                row.get("label", String.class), row.get("income", BigDecimal.class), row.get("expenses", BigDecimal.class));
    }
}
