package com.capitalunknown.config;

import com.capitalunknown.api.AccountController;
import com.capitalunknown.model.account.gateways.AccountGateway;
import com.capitalunknown.security.SessionController;
import org.springframework.beans.factory.SmartInitializingSingleton;
import tools.jackson.databind.json.JsonMapper;
import com.capitalunknown.usecase.account.AccountUseCases;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AccountsConfig {
    // Resolve codecs before concurrent first requests can contend on Jackson's cache on an event loop.
    @Bean
    SmartInitializingSingleton prepareRequestReaders(JsonMapper mapper) {
        return () -> {
            mapper.readerFor(SessionController.Login.class);
            mapper.readerFor(AccountController.NewAccount.class);
            mapper.readerFor(AccountController.EditAccount.class);
        };
    }

    @Bean
    AccountUseCases accountUseCases(AccountGateway accounts) {
        return new AccountUseCases(accounts);
    }
}
