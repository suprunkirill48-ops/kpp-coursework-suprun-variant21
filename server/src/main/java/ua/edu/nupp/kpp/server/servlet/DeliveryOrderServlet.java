
package ua.edu.nupp.kpp.server.servlet;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import ua.edu.nupp.kpp.server.model.DeliveryOrder;
import ua.edu.nupp.kpp.server.model.OrderStatus;
import ua.edu.nupp.kpp.server.service.DeliveryOrderService;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DeliveryOrderServlet extends HttpServlet {

    private static final Logger LOG =
            Logger.getLogger(DeliveryOrderServlet.class.getName());

    private final DeliveryOrderService service =
            new DeliveryOrderService();

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        prepareResponse(response);

        try {
            String action = request.getParameter("action");

            if ("assess".equals(action)) {

                long id = parseId(request.getParameter("id"));

                writeJson(response,
                        HttpServletResponse.SC_OK,
                        service.assess(id));
                return;
            }

            if (action != null && !action.isBlank()) {
                sendError(response,
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Невідома дія: " + action);
                return;
            }

            String idParameter = request.getParameter("id");

            if (idParameter == null || idParameter.isBlank()) {

                writeJson(response,
                        HttpServletResponse.SC_OK,
                        service.getAll());
                return;
            }

            long id = parseId(idParameter);
            DeliveryOrder order = service.getById(id);

            if (order == null) {
                sendError(response,
                        HttpServletResponse.SC_NOT_FOUND,
                        "Замовлення не знайдено");
                return;
            }

            writeJson(response,
                    HttpServletResponse.SC_OK,
                    order);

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
                    DeliveryOrder order = readOrder(request);

                    service.add(order);

                    writeJson(response,
                            HttpServletResponse.SC_CREATED,
                            success("Замовлення успішно створено"));
                }

                case "update" -> {
                    DeliveryOrder order = readOrder(request);

                    service.update(order);

                    writeJson(response,
                            HttpServletResponse.SC_OK,
                            success("Дані замовлення оновлено"));
                }

                case "delete" -> {
                    long id = parseId(request.getParameter("id"));

                    if (service.getById(id) == null) {
                        sendError(response,
                                HttpServletResponse.SC_NOT_FOUND,
                                "Замовлення не знайдено");
                        return;
                    }

                    service.delete(id);

                    writeJson(response,
                            HttpServletResponse.SC_OK,
                            success("Замовлення успішно видалено"));
                }

                case "assign" -> {
                    long orderId =
                            parseId(request.getParameter("id"));

                    long courierId =
                            parseId(request.getParameter("courierId"));

                    service.assignCourier(orderId, courierId);

                    writeJson(response,
                            HttpServletResponse.SC_OK,
                            success("Кур'єра успішно призначено"));
                }

                case "changeState" -> {
                    long id = parseId(request.getParameter("id"));

                    String statusParameter =
                            request.getParameter("status");

                    OrderStatus status = parseStatus(statusParameter);

                    service.changeState(id, status);

                    writeJson(response,
                            HttpServletResponse.SC_OK,
                            success("Стан замовлення успішно змінено"));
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

    private DeliveryOrder readOrder(
            HttpServletRequest request) throws IOException {

        return mapper.readValue(
                request.getInputStream(),
                DeliveryOrder.class
        );
    }

    private OrderStatus parseStatus(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Не вказано стан замовлення");
        }

        try {
            return OrderStatus.valueOf(value);

        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Невідомий стан замовлення: " + value);
        }
    }

    private long parseId(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Не вказано ідентифікатор");
        }

        try {
            long id = Long.parseLong(value);

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Ідентифікатор має бути додатним числом");
        }
    }

    private Map<String, String> success(String message) {
        return Map.of(
                "status", "OK",
                "message", message
        );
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
                "Помилка роботи з базою даних замовлень",
                exception);

        sendError(response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "Помилка роботи з базою даних");
    }
}
