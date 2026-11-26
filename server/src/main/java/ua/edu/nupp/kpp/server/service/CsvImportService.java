
package ua.edu.nupp.kpp.server.service;

import ua.edu.nupp.kpp.server.model.Client;
import ua.edu.nupp.kpp.server.model.Courier;
import ua.edu.nupp.kpp.server.model.Shipment;
import ua.edu.nupp.kpp.server.util.CsvReader;

import java.io.IOException;
import java.io.Reader;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CsvImportService {

    private static final Logger LOGGER =
            Logger.getLogger(CsvImportService.class.getName());

    private final ClientService clientService =
            new ClientService();

    private final CourierService courierService =
            new CourierService();

    private final ShipmentService shipmentService =
            new ShipmentService();

    // ================= КЛІЄНТИ =================

    public int importClients(Reader source)
            throws IOException, SQLException {

        String type = "клієнтів";
        int imported = 0;
        int skipped = 0;

        LOGGER.info("Початок CSV-імпорту клієнтів");

        try {
            List<List<String>> rows = CsvReader.read(source);

            checkHeader(
                    rows,
                    "fullName",
                    "phone",
                    "email",
                    "address",
                    "registrationDate"
            );

            for (int i = 1; i < rows.size(); i++) {

                int lineNumber = i + 1;
                List<String> row = rows.get(i);

                if (isEmpty(row)) {
                    skipped++;
                    logSkipped(type, lineNumber);
                    continue;
                }

                try {
                    checkColumns(row, 5, lineNumber);

                    String fullName = row.get(0).trim();
                    String phone = row.get(1).trim();
                    String email = row.get(2).trim();
                    String address = row.get(3).trim();

                    String dateText = row.get(4).trim();

                    LocalDate registrationDate =
                            dateText.isEmpty()
                                    ? LocalDate.now()
                                    : LocalDate.parse(dateText);

                    Client client = new Client(
                            null,
                            fullName,
                            phone,
                            email,
                            address,
                            registrationDate
                    );

                    clientService.add(client);
                    imported++;

                } catch (IllegalArgumentException ex) {
                    throw rowError(lineNumber, ex);
                }
            }

            logCompleted(type, imported, skipped);
            return imported;

        } catch (IOException | SQLException | RuntimeException ex) {
            logFailure(type, imported, skipped, ex);
            throw ex;
        }
    }

    // ================= КУР'ЄРИ =================

    public int importCouriers(Reader source)
            throws IOException, SQLException {

        String type = "кур'єрів";
        int imported = 0;
        int skipped = 0;

        LOGGER.info("Початок CSV-імпорту кур'єрів");

        try {
            List<List<String>> rows = CsvReader.read(source);

            checkHeader(
                    rows,
                    "fullName",
                    "phone",
                    "transportType",
                    "available",
                    "rating"
            );

            for (int i = 1; i < rows.size(); i++) {

                int lineNumber = i + 1;
                List<String> row = rows.get(i);

                if (isEmpty(row)) {
                    skipped++;
                    logSkipped(type, lineNumber);
                    continue;
                }

                try {
                    checkColumns(row, 5, lineNumber);

                    String fullName = row.get(0).trim();
                    String phone = row.get(1).trim();
                    String transportType = row.get(2).trim();

                    boolean available = parseBoolean(
                            row.get(3),
                            "available"
                    );

                    Double rating = optionalDouble(
                            row.get(4),
                            "rating"
                    );

                    Courier courier = new Courier(
                            null,
                            fullName,
                            phone,
                            transportType,
                            available,
                            rating
                    );

                    courierService.add(courier);
                    imported++;

                } catch (IllegalArgumentException ex) {
                    throw rowError(lineNumber, ex);
                }
            }

            logCompleted(type, imported, skipped);
            return imported;

        } catch (IOException | SQLException | RuntimeException ex) {
            logFailure(type, imported, skipped, ex);
            throw ex;
        }
    }

    // ================= ВІДПРАВЛЕННЯ =================

    public int importShipments(Reader source)
            throws IOException, SQLException {

        String type = "відправлень";
        int imported = 0;
        int skipped = 0;

        LOGGER.info("Початок CSV-імпорту відправлень");

        try {
            List<List<String>> rows = CsvReader.read(source);

            checkHeader(
                    rows,
                    "clientId",
                    "description",
                    "weight",
                    "declaredValue",
                    "fragile"
            );

            for (int i = 1; i < rows.size(); i++) {

                int lineNumber = i + 1;
                List<String> row = rows.get(i);

                if (isEmpty(row)) {
                    skipped++;
                    logSkipped(type, lineNumber);
                    continue;
                }

                try {
                    long clientId = Long.parseLong(
                            row.get(0).trim()
                    );

                    if (clientId <= 0) {
                        throw new IllegalArgumentException(
                                "clientId має бути додатним"
                        );
                    }

                    String description =
                            row.get(1).trim();

                    double weight = parseDouble(
                            row.get(2),
                            "weight"
                    );

                    Double declaredValue = optionalDouble(
                            row.get(3),
                            "declaredValue"
                    );

                    boolean fragile = parseBoolean(
                            row.get(4),
                            "fragile"
                    );

                    Shipment shipment = new Shipment(
                            null,
                            clientId,
                            description,
                            weight,
                            declaredValue,
                            fragile
                    );

                    shipmentService.add(shipment);
                    imported++;

                } catch (IllegalArgumentException ex) {
                    throw rowError(lineNumber, ex);
                }
            }

            logCompleted(type, imported, skipped);
            return imported;

        } catch (IOException | SQLException | RuntimeException ex) {
            logFailure(type, imported, skipped, ex);
            throw ex;
        }
    }

    // ================= ЖУРНАЛЮВАННЯ =================

    private static void logSkipped(
            String type,
            int lineNumber) {

        LOGGER.info(
                "CSV-імпорт " + type
                        + ": пропущено порожній рядок "
                        + lineNumber
        );
    }

    private static void logCompleted(
            String type,
            int imported,
            int skipped) {

        LOGGER.info(
                "CSV-імпорт " + type
                        + " успішно завершено."
                        + " Імпортовано: " + imported
                        + ", пропущено: " + skipped
        );
    }

    private static void logFailure(
            String type,
            int imported,
            int skipped,
            Exception ex) {

        LOGGER.log(
                Level.SEVERE,
                "Помилка CSV-імпорту " + type
                        + ". Успішно імпортовано до помилки: "
                        + imported
                        + ", пропущено: " + skipped
                        + ". Причина: " + safeReason(ex),
                ex
        );
    }

    private static String safeReason(Exception ex) {

        if (ex instanceof SQLException) {
            return "Помилка роботи з базою даних"
                    + " (SQLState: "
                    + ((SQLException) ex).getSQLState()
                    + ")";
        }

        if (ex instanceof IOException) {
            return "Помилка читання CSV";
        }

        String message = ex.getMessage();

        if (message == null || message.isBlank()) {
            return ex.getClass().getSimpleName();
        }

        // Не записуємо в журнал значення полів CSV.
        // Для типових помилок зберігаємо лише їхню категорію.
        if (message.contains("Рядок")
                || message.contains("рядку")
                || message.contains("заголовок")
                || message.contains("полів")) {

            return "Некоректна структура або дані CSV";
        }

        return ex.getClass().getSimpleName();
    }

    // ================= ПЕРЕВІРКА CSV =================

    private static void checkHeader(
            List<List<String>> rows,
            String... expected) {

        if (rows.isEmpty()) {
            throw new IllegalArgumentException(
                    "CSV-файл порожній"
            );
        }

        List<String> header = rows.get(0);

        if (header.size() != expected.length) {
            throw new IllegalArgumentException(
                    "Неправильна кількість заголовків CSV"
            );
        }

        for (int i = 0; i < expected.length; i++) {

            String actual = header.get(i).trim();

            if (i == 0) {
                actual = actual.replace("\uFEFF", "");
            }

            if (!actual.equalsIgnoreCase(expected[i])) {
                throw new IllegalArgumentException(
                        "Неправильний заголовок: "
                                + actual
                                + ". Очікується: "
                                + expected[i]
                );
            }
        }
    }

    private static void checkColumns(
            List<String> row,
            int expected,
            int lineNumber) {

        if (row.size() != expected) {
            throw new IllegalArgumentException(
                    "Рядок " + lineNumber
                            + ": очікується "
                            + expected
                            + " полів, отримано "
                            + row.size()
            );
        }
    }

    private static boolean isEmpty(List<String> row) {

        for (String value : row) {
            if (!value.isBlank()) {
                return false;
            }
        }

        return true;
    }

    private static double parseDouble(
            String value,
            String fieldName) {

        try {
            double result = Double.parseDouble(
                    value.trim().replace(',', '.')
            );

            if (!Double.isFinite(result)) {
                throw new NumberFormatException();
            }

            return result;

        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Некоректне число у полі " + fieldName
            );
        }
    }

    private static Double optionalDouble(
            String value,
            String fieldName) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return parseDouble(value, fieldName);
    }

    private static boolean parseBoolean(
            String value,
            String fieldName) {

        String normalized =
                value.trim().toLowerCase();

        return switch (normalized) {
            case "true", "1", "yes", "так" -> true;
            case "false", "0", "no", "ні" -> false;

            default -> throw new IllegalArgumentException(
                    "Некоректне логічне значення у полі "
                            + fieldName
            );
        };
    }

    private static IllegalArgumentException rowError(
            int lineNumber,
            Exception cause) {

        return new IllegalArgumentException(
                "Помилка у рядку "
                        + lineNumber
                        + ": "
                        + cause.getMessage(),
                cause
        );
    }
}
