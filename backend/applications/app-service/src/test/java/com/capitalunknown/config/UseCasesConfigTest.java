package com.capitalunknown.config;

import com.capitalunknown.usecase.ProbeUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UseCasesConfigTest {

    @Test
    void discoversPlainUseCasesWithoutSpringAnnotations() {
        try (var context = new AnnotationConfigApplicationContext(UseCasesConfig.class)) {
            assertEquals(1, context.getBeansOfType(ProbeUseCase.class).size());
        }
    }
}
