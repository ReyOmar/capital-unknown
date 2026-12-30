package com.capitalunknown.api;

import com.capitalunknown.model.movement.Movement;
import com.capitalunknown.model.movement.gateways.ExchangeGateway.ExportRow;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvFileTest {
    @Test
    void roundTripsEscapedQuotesSemicolonsAndNewlinesAndNeutralizesFormulas() {
        for (String value : List.of("=1+2", " +1", "\t-1", "\n@a", "@a", "＝1", "\ufeff-2", "\rtest")) {
            var row = new ExportRow(LocalDate.of(2025, 1, 1), Movement.Kind.EXPENSE, value, value,
                    null, new BigDecimal("0.01"), "Pan; \"café\"", value);
            var parsed = CsvFile.parse(CsvFile.TEMPLATE + CsvFile.line(row)).rows().getFirst();
            assertEquals(List.of("2025-01-01", "gasto", "'" + value, "'" + value, "", "0.01", "Pan; \"café\"",
                    "'" + value), parsed);
        }
    }

    @Test
    void rejectsAmbiguousOrOversizedFiles() {
        for (String input : List.of("bad\nrow", CsvFile.TEMPLATE, CsvFile.TEMPLATE + "\"unclosed",
                CsvFile.TEMPLATE + "\"a\"b", CsvFile.TEMPLATE + "x\n".repeat(101),
                CsvFile.TEMPLATE + "á".repeat(16400))) {
            assertThrows(ResponseStatusException.class, () -> CsvFile.parse(input));
        }
        assertEquals("a\nb", CsvFile.parse(CsvFile.TEMPLATE + "\"a\nb\";").rows().getFirst().getFirst());
    }
}
