package com.capitalunknown.postgres;

import com.capitalunknown.model.account.Account;
import com.capitalunknown.model.dashboard.Dashboard;
import com.capitalunknown.model.dashboard.gateways.DashboardGateway;
import com.capitalunknown.model.movement.Movement;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public class PostgresDashboard implements DashboardGateway {
    private final DatabaseClient db;

    public PostgresDashboard(DatabaseClient db) {
        this.db = db;
    }

    // One statement keeps account balances, monthly totals and recent entries on the same snapshot.
    private static final String SQL = """
            WITH posted AS (
                SELECT m.id,m.kind,m.account_id,m.destination_id,r.amount,r.description,r.effective_date,m.created_at
                FROM finance.movement m JOIN finance.movement_revision r
                  ON r.owner_id=m.owner_id AND r.movement_id=m.id AND r.version=m.current_version
                WHERE m.owner_id=:owner AND r.status='POSTED'
            ), totals AS (
                SELECT COALESCE(sum(amount) FILTER (WHERE kind='INCOME'),0) AS income,
                       COALESCE(sum(amount) FILTER (WHERE kind='EXPENSE'),0) AS expenses
                FROM posted WHERE effective_date>=:start AND effective_date<:endDate
            ), latest AS (
                SELECT * FROM posted ORDER BY effective_date DESC,created_at DESC,id DESC LIMIT 5
            ), lines AS (
                SELECT 'account' AS section,id,kind,name AS label,balance AS amount,archived,
                       NULL::date AS effective_date,NULL::timestamptz AS created_at,NULL AS source,NULL AS destination
                FROM finance.account_balance WHERE owner_id=:owner
                UNION ALL
                SELECT 'recent',l.id,l.kind,l.description,l.amount,NULL,l.effective_date,l.created_at,a.name,d.name
                FROM latest l JOIN finance.account a ON a.owner_id=:owner AND a.id=l.account_id
                LEFT JOIN finance.account d ON d.owner_id=:owner AND d.id=l.destination_id
            )
            SELECT totals.*,lines.*,
                   (SELECT COALESCE(sum(delta),0) FROM finance.goal_entry WHERE owner_id=:owner) AS reserved
            FROM totals LEFT JOIN lines ON TRUE
            ORDER BY section,archived,effective_date DESC,created_at DESC,label,id DESC
            """;

    @Override
    public Mono<Dashboard> read(UUID owner, LocalDate monthStart) {
        return db.sql(SQL).bind("owner", owner).bind("start", monthStart).bind("endDate", monthStart.plusMonths(1))
                .map(this::readLine).all().collectList().map(lines -> summarize(monthStart, lines));
    }

    private record Line(BigDecimal income, BigDecimal expenses, Dashboard.Position account, Dashboard.Recent recent,
                        BigDecimal reserved) {}

    private Line readLine(Readable row) {
        var id = row.get("id", UUID.class);
        var kind = row.get("kind", String.class);
        var label = row.get("label", String.class);
        var amount = row.get("amount", BigDecimal.class);
        var section = row.get("section", String.class);
        var account = "account".equals(section) ? new Dashboard.Position(id, label, Account.Kind.valueOf(kind),
                row.get("archived", Boolean.class), amount) : null;
        var recent = "recent".equals(section) ? new Dashboard.Recent(id, Movement.Kind.valueOf(kind), label,
                row.get("effective_date", LocalDate.class), row.get("source", String.class),
                row.get("destination", String.class), amount) : null;
        return new Line(row.get("income", BigDecimal.class), row.get("expenses", BigDecimal.class), account, recent,
                row.get("reserved", BigDecimal.class));
    }

    private Dashboard summarize(LocalDate month, List<Line> lines) {
        var totals = lines.getFirst();
        return new Dashboard(month, totals.income(), totals.expenses(),
                lines.stream().filter(l -> l.account() != null).map(Line::account).toList(),
                lines.stream().filter(l -> l.recent() != null).map(Line::recent).toList(), totals.reserved());
    }
}
