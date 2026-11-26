
package ua.edu.nupp.kpp.server.servlet;

import ua.edu.nupp.kpp.server.service.CsvImportService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

@WebServlet(urlPatterns = {
        "/api/import/clients",
        "/api/import/couriers",
        "/api/import/shipments"
})
public class CsvImportServlet extends HttpServlet {

    private final CsvImportService importService =
            new CsvImportService();

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        String path = request.getServletPath();

        try {
            String contentType = request.getContentType();

            if (contentType == null ||
                    !contentType.toLowerCase()
                            .startsWith("text/csv")) {

                response.setStatus(
                        HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE
                );

                writeJson(
                        response,
                        "ERROR",
                        "Очікується Content-Type: text/csv",
                        0
                );

                return;
            }

            int imported;
            String message;

            try (InputStreamReader reader =
                         new InputStreamReader(
                                 request.getInputStream(),
                                 StandardCharsets.UTF_8
                         )) {

                switch (path) {

                    case "/api/import/clients":
                        imported = importService.importClients(reader);
                        message = "Імпорт клієнтів завершено";
                        break;

                    case "/api/import/couriers":
                        imported = importService.importCouriers(reader);
                        message = "Імпорт кур'єрів завершено";
                        break;

                    case "/api/import/shipments":
                        imported = importService.importShipments(reader);
                        message = "Імпорт відправлень завершено";
                        break;

                    default:
                        response.setStatus(
                                HttpServletResponse.SC_NOT_FOUND
                        );

                        writeJson(
                                response,
                                "ERROR",
                                "Невідомий тип імпорту",
                                0
                        );

                        return;
                }
            }

            response.setStatus(HttpServletResponse.SC_OK);

            writeJson(
                    response,
                    "OK",
                    message,
                    imported
            );

        } catch (IllegalArgumentException ex) {

            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            writeJson(
                    response,
                    "ERROR",
                    ex.getMessage(),
                    0
            );

        } catch (SQLException ex) {

            getServletContext().log(
                    "Помилка бази даних під час імпорту CSV",
                    ex
            );

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            writeJson(
                    response,
                    "ERROR",
                    "Помилка бази даних під час імпорту",
                    0
            );

        } catch (IOException ex) {

            getServletContext().log(
                    "Помилка читання CSV",
                    ex
            );

            response.setStatus(
                    HttpServletResponse.SC_BAD_REQUEST
            );

            writeJson(
                    response,
                    "ERROR",
                    "Помилка читання CSV-файлу",
                    0
            );
        }
    }

    private void writeJson(
            HttpServletResponse response,
            String status,
            String message,
            int imported
    ) throws IOException {

        try (PrintWriter out = response.getWriter()) {

            out.print("{");

            out.print(
                    "\"status\":\"" + escape(status) + "\","
            );

            out.print(
                    "\"message\":\"" + escape(message) + "\","
            );

            out.print("\"imported\":" + imported);

            out.print("}");
        }
    }

    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
