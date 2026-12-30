package com.capitalunknown.model.recurring;

import com.capitalunknown.model.catalog.Item;
import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.MovementFailure;
import com.capitalunknown.model.movement.MovementFailure.Reason;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record Series(UUID id, Plan plan, boolean paused, long version, long confirmed) {
    public enum Frequency { WEEKLY, EVERY_15_DAYS, MONTHLY, YEARLY }

    public record Plan(UUID accountId, Item.Kind kind, Frequency frequency, Movement.Details template) {
        public Plan {
            if ((kind != Item.Kind.EXPENSE && kind != Item.Kind.INCOME) || template.categoryId() == null
                    || template.notes() != null || !template.tagIds().isEmpty() || frequency == null || accountId == null) {
                throw new MovementFailure(Reason.INVALID_DETAILS);
            }
        }
    }

    public record Change(UUID seriesId, long version, boolean paused) {}
    public record Receipt(UUID seriesId, LocalDate dueDate, UUID movementId) {}

    public LocalDate nextDate() {
        var first = plan.template().effectiveDate();
        return switch (plan.frequency()) {
            case WEEKLY -> first.plusWeeks(confirmed);
            case EVERY_15_DAYS -> first.plusDays(15 * confirmed);
            case MONTHLY -> first.plusMonths(confirmed);
            case YEARLY -> first.plusYears(confirmed);
        };
    }

    public Movement.Details occurrence(LocalDate dueDate) {
        if (paused || !nextDate().equals(dueDate)) {
            throw new MovementFailure(Reason.STALE_VERSION);
        }
        var template = plan.template();
        return new Movement.Details(template.amount(), dueDate, template.description(), null, template.categoryId(), List.of());
    }
}
