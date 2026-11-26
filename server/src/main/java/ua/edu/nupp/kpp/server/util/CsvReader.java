
package ua.edu.nupp.kpp.server.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

public final class CsvReader {

    private CsvReader() {
    }

    public static List<List<String>> read(Reader source)
            throws IOException {

        List<List<String>> rows = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(source)) {

            List<String> row = new ArrayList<>();
            StringBuilder value = new StringBuilder();

            boolean quoted = false;
            boolean atFieldStart = true;

            int current;

            while ((current = reader.read()) != -1) {

                char c = (char) current;

                if (c == '"') {
                    if (quoted) {
                        reader.mark(1);
                        int next = reader.read();

                        if (next == '"') {
                            value.append('"');
                        } else {
                            quoted = false;
                            if (next != -1) {
                                reader.reset();
                            }
                        }
                    } else if (atFieldStart) {
                        quoted = true;
                        atFieldStart = false;
                    } else {
                        throw new IOException(
                                "Некоректні лапки у CSV"
                        );
                    }

                } else if (!quoted && (c == ',' || c == ';')) {

                    row.add(value.toString());
                    value.setLength(0);
                    atFieldStart = true;

                } else if (!quoted && (c == '\n' || c == '\r')) {

                    if (c == '\r') {
                        reader.mark(1);
                        int next = reader.read();

                        if (next != '\n' && next != -1) {
                            reader.reset();
                        }
                    }

                    row.add(value.toString());
                    rows.add(row);

                    row = new ArrayList<>();
                    value.setLength(0);
                    atFieldStart = true;

                } else {
                    value.append(c);
                    atFieldStart = false;
                }
            }

            if (quoted) {
                throw new IOException(
                        "Незакриті лапки у CSV"
                );
            }

            if (!row.isEmpty() || value.length() > 0) {
                row.add(value.toString());
                rows.add(row);
            }
        }

        return rows;
    }
}
