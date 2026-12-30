package com.capitalunknown.api;

import com.capitalunknown.model.movement.gateways.ExchangeGateway.ExportRow;
import com.capitalunknown.usecase.movement.ExchangeService.Source;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.capitalunknown.api.RequestFields.badRequest;

final class CsvFile {
    static final String HEADER = "fecha;tipo;cuenta;categoria;destino;importe_cop;descripcion;notas";
    static final String TEMPLATE = "\ufeff" + HEADER + "\r\n";
    private static final Pattern UNSAFE = Pattern.compile("^[\\p{Z}\\p{C}]*[=+@\\-＝＋＠－]|^[\\p{Z}\\p{C}]*[\\t\\r\\n]");

    private CsvFile() {}

    static Source parse(String text) {
        if (text.getBytes(StandardCharsets.UTF_8).length > 32768 || text.indexOf('\0') >= 0) {
            throw badRequest();
        }
        var records = new ArrayList<List<String>>();
        var record = new ArrayList<String>();
        var cell = new StringBuilder();
        boolean quoted = false;
        boolean closed = false;
        for (int i = text.startsWith("\ufeff") ? 1 : 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c != '"') {
                    cell.append(c);
                } else if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    quoted = false;
                    closed = true;
                }
            } else if (c == ';' || c == '\r' || c == '\n') {
                record.add(cell.toString());
                cell.setLength(0);
                closed = false;
                if (c != ';') {
                    records.add(List.copyOf(record));
                    record.clear();
                    if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                        i++;
                    }
                }
            } else if (closed || (c == '"' && !cell.isEmpty())) {
                throw badRequest();
            } else if (c == '"') {
                quoted = true;
            } else {
                cell.append(c);
            }
        }
        if (quoted) {
            throw badRequest();
        }
        if (closed || !record.isEmpty() || !cell.isEmpty()) {
            record.add(cell.toString());
            records.add(List.copyOf(record));
        }
        if (records.size() < 2 || records.size() > 101 || !records.removeFirst().equals(List.of(HEADER.split(";")))) {
            throw badRequest();
        }
        return new Source(text, List.copyOf(records));
    }

    static String line(ExportRow row) {
        String kind = switch (row.kind()) {
            case EXPENSE -> "gasto";
            case INCOME -> "ingreso";
            case TRANSFER -> "transferencia";
        };
        return Arrays.stream(new String[]{row.date().toString(), kind, row.account(), row.category(), row.destination(),
                row.amount().toPlainString(), row.description(), row.notes()})
                .map(CsvFile::literal).collect(Collectors.joining(";", "", "\r\n"));
    }

    private static String literal(String value) {
        if (value == null) {
            return "\"\"";
        }
        String prefix = UNSAFE.matcher(value).find() ? "'" : "";
        return "\"" + prefix + value.replace("\"", "\"\"") + "\"";
    }
}
