
package ua.edu.nupp.kpp.server.servlet;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import ua.edu.nupp.kpp.server.model.Courier;
import ua.edu.nupp.kpp.server.service.CourierService;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CourierServlet extends HttpServlet {

    private static final Logger LOG =
            Logger.getLogger(CourierServlet.class.getName());

    private final CourierService service = new CourierService();

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        prepareResponse(response);

        try {
            String idParameter = request.getParameter("id");

            if (idParameter == null || idParameter.isBlank()) {
                writeJson(response, HttpServletResponse.SC_OK,
                        service.getAll());
                return;
            }

            long id = parseId(idParameter);
            Courier courier = service.getById(id);

            if (courier == null) {
                sendError(response,
                        HttpServletResponse.SC_NOT_FOUND,
                        "Кур'єра не знайдено");
                return;
            }

            writeJson(response, HttpServletResponse.SC_OK, courier);

        } catch (IllegalArgumentException e) {
            sendError(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (SQLException e) {
            handleDatabaseError(response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws IOException {

        prepareResponse(response);

        String action = request.getParameter("action");

        if (action == null || action.isBlank()) {
            sendError(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Не вказано дію");
            return;
        }

        try {
            switch (action) {

                case "add" -> {
                    Courier courier = readCourier(request);
                    service.add(courier);

                    writeJson(response,
                            HttpServletResponse.SC_CREATED,
                            Map.of(
                                    "status", "OK",
                                    "message", "Кур'єра успішно додано"
                            ));
                }

                case "update" -> {
                    Courier courier = readCourier(request);
                    service.update(courier);

                    writeJson(response,
                            HttpServletResponse.SC_OK,
                            Map.of(
                                    "status", "OK",
                                    "message", "Дані кур'єра оновлено"
                            ));
                }

                case "delete" -> {
                    long id = parseId(request.getParameter("id"));

                    if (service.getById(id) == null) {
                        sendError(response,
                                HttpServletResponse.SC_NOT_FOUND,
                                "Кур'єра не знайдено");
                        return;
                    }

                    service.delete(id);

                    writeJson(response,
                            HttpServletResponse.SC_OK,
                            Map.of(
                                    "status", "OK",
                                    "message", "Кур'єра успішно видалено"
                            ));
                }

                default -> sendError(response,
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Невідома дія: " + action);
            }

        } catch (JsonProcessingException e) {
            sendError(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Некоректний формат JSON");

        } catch (IllegalArgumentException e) {
            sendError(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (SQLException e) {
            handleDatabaseError(response, e);
        }
    }

    private Courier readCourier(HttpServletRequest request)
            throws IOException {

        return mapper.readValue(
                request.getInputStream(),
                Courier.class
        );
    }

    private long parseId(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Не вказано ідентифікатор кур'єра"
            );
        }

        try {
            long id = Long.parseLong(value);

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Ідентифікатор кур'єра має бути додатним числом"
            );
        }
    }

    private void prepareResponse(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private void writeJson(HttpServletResponse response,
                           int status,
                           Object data)
            throws IOException {

        response.setStatus(status);
        mapper.writeValue(response.getWriter(), data);
    }

    private void sendError(HttpServletResponse response,
                           int status,
                           String message)
            throws IOException {

        writeJson(response, status,
                Map.of(
                        "status", "ERROR",
                        "message", message
                ));
    }

    private void handleDatabaseError(
            HttpServletResponse response,
            SQLException exception) throws IOException {

        LOG.log(Level.SEVERE,
                "Помилка роботи з базою даних кур'єрів",
                exception);

        sendError(response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "Помилка роботи з базою даних");
    }
}
