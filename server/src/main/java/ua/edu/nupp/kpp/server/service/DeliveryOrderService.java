package ua.edu.nupp.kpp.server.service;

import ua.edu.nupp.kpp.server.dao.CourierDAO;
import ua.edu.nupp.kpp.server.dao.DeliveryOrderDAO;
import ua.edu.nupp.kpp.server.dao.ShipmentDAO;
import ua.edu.nupp.kpp.server.model.Courier;
import ua.edu.nupp.kpp.server.model.DeliveryOrder;
import ua.edu.nupp.kpp.server.model.Shipment;
import ua.edu.nupp.kpp.server.model.OrderStatus;
import ua.edu.nupp.kpp.server.RiskCalculator;
import ua.edu.nupp.kpp.server.RiskResult;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

public class DeliveryOrderService {

    private static final Logger LOG = Logger.getLogger(DeliveryOrderService.class.getName());

    private final DeliveryOrderDAO dao = new DeliveryOrderDAO();
    private final ShipmentDAO shipmentDAO = new ShipmentDAO();
    private final CourierDAO courierDAO = new CourierDAO();

    public List<DeliveryOrder> getAll() throws SQLException {
        return dao.getAll();
    }

    public DeliveryOrder getById(long id) throws SQLException {
        return dao.getById(id);
    }

    /**
     * Створює нове замовлення. Початковий стан (СТВОРЕНО) і порожні
     * кур'єр та часові мітки призначення/доставки задає сервер.
     */
    public void add(DeliveryOrder o) throws SQLException {
        validate(o);
        requireShipment(o.getShipmentId());
        if (dao.getByShipmentId(o.getShipmentId()) != null) {
            throw new IllegalArgumentException("Для цього відправлення вже існує замовлення");
        }
        o.setId(null);
        o.setCourierId(null);
        o.setAssignedAt(null);
        o.setDeliveredAt(null);
        o.setStatus(OrderStatus.CREATED);
        if (o.getCreatedAt() == null) {
            o.setCreatedAt(LocalDateTime.now());
        }
        dao.add(o);
        LOG.info("Створено замовлення доставки");
    }

    /**
     * Звичайне редагування даних замовлення (адреси, кур'єр).
     * Стан, відправлення і часові мітки зберігаються; стан змінює лише changeState(...).
     */
    public void update(DeliveryOrder o) throws SQLException {
        if (o == null || o.getId() == null) {
            throw new IllegalArgumentException("Замовлення не знайдено");
        }
        DeliveryOrder old = dao.getById(o.getId());
        if (old == null) {
            throw new IllegalArgumentException("Замовлення не знайдено");
        }
        if (old.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Доставлене замовлення не можна редагувати");
        }
        o.setShipmentId(old.getShipmentId());
        o.setCreatedAt(old.getCreatedAt());
        o.setAssignedAt(old.getAssignedAt());
        o.setDeliveredAt(old.getDeliveredAt());
        o.setStatus(old.getStatus());
        validate(o);
        if (o.getCourierId() != null) {
            requireCourier(o.getCourierId());
        } else if (old.getStatus() != OrderStatus.CREATED) {
            throw new IllegalArgumentException("Для призначеного замовлення потрібен кур'єр");
        }
        dao.update(o);
        LOG.info("Оновлено замовлення доставки");
    }

    public void delete(long id) throws SQLException {
        dao.delete(id);
        LOG.info("Видалено замовлення доставки");
    }

    /** Призначає кур'єра новому замовленню і переводить його в стан ПРИЗНАЧЕНО. */
    public void assignCourier(long orderId, long courierId) throws SQLException {
        DeliveryOrder order = dao.getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Замовлення не знайдено");
        }
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new IllegalArgumentException(
                    "Кур'єра можна призначити лише для нового замовлення");
        }
        requireCourier(courierId);
        order.setCourierId(courierId);
        dao.update(order);
        changeState(orderId, OrderStatus.ASSIGNED);
    }

    /** Допустимі переходи: СТВОРЕНО -> ПРИЗНАЧЕНО -> В_ДОРОЗІ -> ДОСТАВЛЕНО. */
    public static boolean isAllowedTransition(OrderStatus from, OrderStatus to) {
        return (from == OrderStatus.CREATED && to == OrderStatus.ASSIGNED)
                || (from == OrderStatus.ASSIGNED && to == OrderStatus.IN_TRANSIT)
                || (from == OrderStatus.IN_TRANSIT && to == OrderStatus.DELIVERED);
    }

    public void changeState(long id, OrderStatus next) throws SQLException {
        DeliveryOrder current = dao.getById(id);
        if (current == null) {
            throw new IllegalArgumentException("Замовлення не знайдено");
        }
        if (next == null || !isAllowedTransition(current.getStatus(), next)) {
            LOG.warning("Недопустимий перехід стану: " + current.getStatus() + " -> " + next);
            throw new IllegalArgumentException("Недопустимий перехід стану");
        }
        if (next == OrderStatus.ASSIGNED && current.getCourierId() == null) {
            throw new IllegalArgumentException("Спочатку потрібно призначити кур'єра");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime assignedAt = next == OrderStatus.ASSIGNED ? now : null;
        LocalDateTime deliveredAt = next == OrderStatus.DELIVERED ? now : null;
        dao.updateState(id, next, assignedAt, deliveredAt);
        LOG.info("Змінено стан замовлення: " + current.getStatus() + " -> " + next);
    }

    /**
     * Розраховує F1, F2, F3 та інтегральний показник I для замовлення.
     * Значення обчислює сервер на основі відправлення й часу доставки,
     * користувач їх не вводить.
     */
    public RiskResult assess(long orderId) throws SQLException {
        DeliveryOrder order = dao.getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Замовлення не знайдено");
        }
        Shipment shipment = shipmentDAO.getById(order.getShipmentId());
        if (shipment == null) {
            throw new IllegalArgumentException("Відправлення не знайдено");
        }
        double f1 = RiskCalculator.factor1(shipment.getDeclaredValue());
        long delay = RiskCalculator.delayMinutes(
                order.getCreatedAt(), order.getDeliveredAt(), LocalDateTime.now());
        double f2 = RiskCalculator.factor2(delay);
        double f3 = RiskCalculator.factor3(shipment.isFragile(), shipment.getWeight());
        double index = RiskCalculator.calculate(f1, f2, f3);
        return new RiskResult(orderId, f1, f2, f3, index);
    }

    static void validate(DeliveryOrder o) {
        if (o == null || o.getShipmentId() <= 0) {
            throw new IllegalArgumentException("Некоректні дані замовлення");
        }
        if (o.getOriginAddress() == null || o.getOriginAddress().isBlank()
                || o.getDestinationAddress() == null || o.getDestinationAddress().isBlank()) {
            throw new IllegalArgumentException("Адреси відправлення та доставки є обов'язковими");
        }
        if (o.getOriginAddress().length() > 255 || o.getDestinationAddress().length() > 255) {
            throw new IllegalArgumentException("Занадто довга адреса");
        }
    }

    private void requireShipment(long shipmentId) throws SQLException {
        if (shipmentDAO.getById(shipmentId) == null) {
            throw new IllegalArgumentException("Відправлення не знайдено");
        }
    }

    private void requireCourier(long courierId) throws SQLException {
        Courier courier = courierDAO.getById(courierId);
        if (courier == null) {
            throw new IllegalArgumentException("Кур'єра не знайдено");
        }
        if (!courier.isAvailable()) {
            throw new IllegalArgumentException("Кур'єр зараз недоступний");
        }
    }
}
