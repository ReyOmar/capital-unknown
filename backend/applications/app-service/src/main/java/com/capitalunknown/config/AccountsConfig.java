package com.capitalunknown.config;

import com.capitalunknown.api.AccountController;
import com.capitalunknown.api.PreferencesController;
import com.capitalunknown.usecase.owner.PreferenceService;
import com.capitalunknown.api.CsvController;
import com.capitalunknown.model.movement.gateways.ExchangeGateway;
import com.capitalunknown.usecase.movement.ExchangeService;
import com.capitalunknown.api.RecurringController;
import com.capitalunknown.model.recurring.gateways.SeriesGateway;
import com.capitalunknown.usecase.movement.RecurringService;
import com.capitalunknown.api.GoalController;
import com.capitalunknown.model.goal.gateways.GoalGateway;
import com.capitalunknown.usecase.goal.GoalService;
import com.capitalunknown.api.BudgetController;
import com.capitalunknown.model.budget.gateways.BudgetGateway;
import com.capitalunknown.usecase.budget.BudgetService;
import com.capitalunknown.model.report.gateways.ReportGateway;
import com.capitalunknown.usecase.report.ReportQuery;
import com.capitalunknown.model.dashboard.gateways.DashboardGateway;
import com.capitalunknown.usecase.dashboard.DashboardQuery;
import com.capitalunknown.api.MovementController;
import com.capitalunknown.model.movement.gateways.MovementGateway;
import com.capitalunknown.model.owner.gateways.OwnerDirectory;
import com.capitalunknown.usecase.movement.MovementUseCases;
import com.capitalunknown.api.CatalogController;
import com.capitalunknown.model.catalog.gateways.CatalogGateway;
import com.capitalunknown.usecase.catalog.CatalogUseCases;
import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.security.SessionController;
import org.springframework.beans.factory.SmartInitializingSingleton;
import tools.jackson.databind.json.JsonMapper;
import com.capitalunknown.usecase.account.AccountUseCases;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AccountsConfig {
    // Resolve codecs before concurrent first requests can contend on Jackson's cache on an event loop.
    @Bean
    SmartInitializingSingleton prepareRequestReaders(JsonMapper mapper) {
        return () -> {
            mapper.readerFor(SessionController.Login.class);
            mapper.readerFor(PreferencesController.Input.class);
            mapper.readerFor(CsvController.FileInput.class);
            mapper.readerFor(CsvController.Confirmation.class);
            mapper.readerFor(RecurringController.Input.class);
            mapper.readerFor(RecurringController.Status.class);
            mapper.readerFor(RecurringController.Confirmation.class);
            mapper.readerFor(BudgetController.Input.class);
            mapper.readerFor(GoalController.Plan.class);
            mapper.readerFor(GoalController.Entry.class);
            mapper.readerFor(MovementController.Entry.class);
            mapper.readerFor(MovementController.Transfer.class);
            mapper.readerFor(MovementController.Correction.class);
            mapper.readerFor(MovementController.Cancellation.class);
            mapper.readerFor(CatalogController.Category.class);
            mapper.readerFor(CatalogController.Tag.class);
            mapper.readerFor(CatalogController.Edit.class);
            mapper.readerFor(AccountController.NewAccount.class);
            mapper.readerFor(AccountController.EditAccount.class);
        };
    }

    @Bean
    PreferenceService preferenceService(OwnerDirectory owners, CatalogGateway catalog) {
        return new PreferenceService(owners, catalog);
    }

    @Bean
    ExchangeService exchangeService(ExchangeGateway exchange, AccountGateway accounts, CatalogGateway catalog,
                                    OwnerDirectory owners, MovementUseCases movements) {
        return new ExchangeService(exchange, accounts, catalog, owners, movements, Clock.systemUTC());
    }

    @Bean
    RecurringService recurringService(SeriesGateway series, AccountGateway accounts, CatalogGateway catalog,
                                      MovementUseCases movements, OwnerDirectory owners) {
        return new RecurringService(series, accounts, catalog, movements, owners, Clock.systemUTC());
    }

    @Bean
    GoalService goalService(GoalGateway goals, CatalogGateway catalog, DashboardGateway dashboard, OwnerDirectory owners) {
        return new GoalService(goals, catalog, dashboard, owners, Clock.systemUTC());
    }

    @Bean
    BudgetService budgetService(BudgetGateway budgets, CatalogGateway catalog) {
        return new BudgetService(budgets, catalog);
    }

    @Bean
    ReportQuery reportQuery(ReportGateway gateway, OwnerDirectory owners) {
        return new ReportQuery(gateway, owners, Clock.systemUTC());
    }

    @Bean
    DashboardQuery dashboardQuery(DashboardGateway gateway, OwnerDirectory owners) {
        return new DashboardQuery(gateway, owners, Clock.systemUTC());
    }

    @Bean
    MovementUseCases movementUseCases(MovementGateway movements, AccountGateway accounts, CatalogGateway catalog,
                                      OwnerDirectory owners) {
        return new MovementUseCases(movements, accounts, catalog, owners, Clock.systemUTC());
    }

    @Bean
    CatalogUseCases catalogUseCases(CatalogGateway gateway) {
        return new CatalogUseCases(gateway);
    }

    @Bean
    AccountUseCases accountUseCases(AccountGateway accounts) {
        return new AccountUseCases(accounts);
    }
}
